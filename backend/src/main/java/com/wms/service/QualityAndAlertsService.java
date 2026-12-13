package com.wms.service;

import com.wms.analytics.SupplyChainKpiCalculator;
import com.wms.dto.EnterpriseDtos.*;
import com.wms.entity.CatalogInventoryEntities.InventoryEntity;
import com.wms.entity.CatalogInventoryEntities.SupplierEntity;
import com.wms.entity.OrderProcurementEntities.GoodsReceiptItemEntity;
import com.wms.entity.OrderProcurementEntities.PurchaseOrderEntity;
import com.wms.entity.PlanningAndQualityEntities.*;
import com.wms.enums.*;
import com.wms.exception.WmsExceptions.BadRequestException;
import com.wms.exception.WmsExceptions.ConflictException;
import com.wms.exception.WmsExceptions.ResourceNotFoundException;
import com.wms.repository.EnterpriseWmsRepositories.*;
import com.wms.repository.WmsRepositories.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Manages QA quarantine holds, reorder policies, automated operational alert scans,
 * and supplier performance scorecards.
 */
@Service
public class QualityAndAlertsService {

    private static final AtomicLong HOLD_SEQ = new AtomicLong(6000);
    private static final AtomicLong ALERT_SEQ = new AtomicLong(7000);

    private final QualityHoldRepo holdRepo;
    private final ReorderPolicyRepo policyRepo;
    private final OperationalAlertRepo alertRepo;
    private final SupplierScorecardRepo scorecardRepo;
    private final InventoryRepo inventoryRepo;
    private final WarehouseRepo warehouseRepo;
    private final ProductRepo productRepo;
    private final SupplierRepo supplierRepo;
    private final PoRepo poRepo;
    private final GrnItemRepo grnItemRepo;
    private final SupplyChainKpiCalculator kpiCalculator;
    private final WmsCoreService coreService;

    public QualityAndAlertsService(
            QualityHoldRepo holdRepo,
            ReorderPolicyRepo policyRepo,
            OperationalAlertRepo alertRepo,
            SupplierScorecardRepo scorecardRepo,
            InventoryRepo inventoryRepo,
            WarehouseRepo warehouseRepo,
            ProductRepo productRepo,
            SupplierRepo supplierRepo,
            PoRepo poRepo,
            GrnItemRepo grnItemRepo,
            SupplyChainKpiCalculator kpiCalculator,
            WmsCoreService coreService) {
        this.holdRepo = holdRepo;
        this.policyRepo = policyRepo;
        this.alertRepo = alertRepo;
        this.scorecardRepo = scorecardRepo;
        this.inventoryRepo = inventoryRepo;
        this.warehouseRepo = warehouseRepo;
        this.productRepo = productRepo;
        this.supplierRepo = supplierRepo;
        this.poRepo = poRepo;
        this.grnItemRepo = grnItemRepo;
        this.kpiCalculator = kpiCalculator;
        this.coreService = coreService;
    }

    public List<QualityHoldEntity> listQualityHolds() {
        return holdRepo.findAllByOrderByCreatedAtDesc();
    }

    @Transactional
    public QualityHoldEntity createQualityHold(CreateQualityHoldRequest req, String actor) {
        InventoryEntity inv = inventoryRepo.findByWarehouseIdAndProductId(req.warehouseId(), req.productId())
                .orElseThrow(() -> new ResourceNotFoundException("Inventory record not found for warehouse/product"));

        if (inv.getAvailableToPromise() < req.quantity()) {
            throw new ConflictException("Insufficient available stock to quarantine (ATP=" + inv.getAvailableToPromise() + ")");
        }

        // Reserve quarantined stock so it cannot be allocated to sales orders during QA inspection
        inv.setQuantityReserved(inv.getQuantityReserved() + req.quantity());
        inventoryRepo.save(inv);

        QualityHoldEntity hold = new QualityHoldEntity();
        hold.setHoldCode("QA-" + HOLD_SEQ.incrementAndGet());
        hold.setWarehouseId(req.warehouseId());
        hold.setProductId(req.productId());
        hold.setBatchNumber(req.batchNumber());
        hold.setQuantity(req.quantity());
        hold.setReason(req.reason());
        hold.setStatus(QualityHoldStatus.QUARANTINED);
        hold.setCreatedBy(actor);
        holdRepo.save(hold);

        coreService.recordAudit(actor, "QUALITY_HOLD_CREATED", "QualityHold",
                String.valueOf(hold.getId()), hold.getHoldCode() + " qty=" + req.quantity());
        return hold;
    }

    @Transactional
    public QualityHoldEntity resolveQualityHold(Long holdId, ResolveQualityHoldRequest req, String actor) {
        QualityHoldEntity hold = holdRepo.findById(holdId)
                .orElseThrow(() -> new ResourceNotFoundException("Quality hold not found: " + holdId));
        if (hold.getStatus() == QualityHoldStatus.RELEASED || hold.getStatus() == QualityHoldStatus.SCRAPPED) {
            throw new ConflictException("Quality hold already resolved: " + hold.getStatus());
        }

        QualityHoldStatus target = req.targetStatus();
        if (target == QualityHoldStatus.QUARANTINED) {
            throw new BadRequestException("Cannot transition hold back to QUARANTINED");
        }

        if (target == QualityHoldStatus.UNDER_INSPECTION) {
            hold.setStatus(QualityHoldStatus.UNDER_INSPECTION);
            hold.setInspectorNotes(req.inspectorNotes());
            holdRepo.save(hold);
            return hold;
        }

        InventoryEntity inv = inventoryRepo.findByWarehouseIdAndProductId(hold.getWarehouseId(), hold.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Inventory record missing for quality hold"));
        inv.setQuantityReserved(Math.max(0, inv.getQuantityReserved() - hold.getQuantity()));
        inventoryRepo.save(inv);

        if (target == QualityHoldStatus.SCRAPPED) {
            coreService.adjustStock(
                    hold.getWarehouseId(),
                    hold.getProductId(),
                    -hold.getQuantity(),
                    MovementType.RETURN_DAMAGED,
                    hold.getHoldCode(),
                    null,
                    hold.getBatchNumber(),
                    "QA scrapped units: " + (req.inspectorNotes() != null ? req.inspectorNotes() : hold.getReason()),
                    actor
            );
        }

        hold.setStatus(target);
        hold.setInspectorNotes(req.inspectorNotes());
        hold.setResolvedBy(actor);
        hold.setResolvedAt(LocalDateTime.now());
        holdRepo.save(hold);

        coreService.recordAudit(actor, "QUALITY_HOLD_RESOLVED", "QualityHold",
                String.valueOf(holdId), hold.getHoldCode() + " -> " + target);
        return hold;
    }

    public List<ReorderPolicyEntity> listReorderPolicies() {
        return policyRepo.findAll();
    }

    @Transactional
    public ReorderPolicyEntity upsertReorderPolicy(UpsertReorderPolicyRequest req, String actor) {
        warehouseRepo.findById(req.warehouseId())
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found: " + req.warehouseId()));
        productRepo.findById(req.productId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + req.productId()));
        if (req.maxStockLevel() < req.reorderPoint()) {
            throw new BadRequestException("maxStockLevel must be >= reorderPoint");
        }

        ReorderPolicyEntity policy = policyRepo.findByWarehouseIdAndProductId(req.warehouseId(), req.productId())
                .orElseGet(ReorderPolicyEntity::new);
        policy.setWarehouseId(req.warehouseId());
        policy.setProductId(req.productId());
        policy.setSafetyStock(req.safetyStock());
        policy.setReorderPoint(req.reorderPoint());
        policy.setMaxStockLevel(req.maxStockLevel());
        policy.setLeadTimeDays(req.leadTimeDays());
        policy.setAvgDailyDemand(req.avgDailyDemand());
        policy.setPreferredSupplierId(req.preferredSupplierId());
        policy.setAutoReplenish(Boolean.TRUE.equals(req.autoReplenish()));
        policy.setUpdatedAt(LocalDateTime.now());
        policyRepo.save(policy);

        coreService.recordAudit(actor, "REORDER_POLICY_UPDATED", "ReorderPolicy",
                String.valueOf(policy.getId()), "WH=" + req.warehouseId() + " PROD=" + req.productId());
        return policy;
    }

    public List<OperationalAlertEntity> listAlerts(boolean unresolvedOnly) {
        return unresolvedOnly
                ? alertRepo.findByResolvedFalseOrderByCreatedAtDesc()
                : alertRepo.findAllByOrderByCreatedAtDesc();
    }

    @Transactional
    public List<OperationalAlertEntity> scanAndGenerateAlerts(String actor) {
        List<OperationalAlertEntity> created = new ArrayList<>();
        List<InventoryEntity> allInv = inventoryRepo.findAll();
        LocalDate expiryHorizon = LocalDate.now().plusDays(30);

        for (InventoryEntity inv : allInv) {
            if (inv.getWarehouse() == null || inv.getProduct() == null) continue;
            int reorder = inv.getProduct().getReorderLevel() != null ? inv.getProduct().getReorderLevel() : 15;
            int atp = inv.getAvailableToPromise();

            if (atp <= reorder) {
                String code = "ALT-LOW-" + inv.getWarehouse().getId() + "-" + inv.getProduct().getId();
                if (alertRepo.findByAlertCode(code).isEmpty()) {
                    OperationalAlertEntity alert = new OperationalAlertEntity();
                    alert.setAlertCode(code);
                    alert.setCategory(AlertCategory.LOW_STOCK);
                    alert.setSeverity(atp <= 0 ? AlertSeverity.CRITICAL : AlertSeverity.WARNING);
                    alert.setWarehouseId(inv.getWarehouse().getId());
                    alert.setProductId(inv.getProduct().getId());
                    alert.setTitle("Low Stock: " + inv.getProduct().getSku() + " @ " + inv.getWarehouse().getCode());
                    alert.setMessage("Available-to-promise (" + atp + ") is at or below reorder threshold (" + reorder + ").");
                    created.add(alertRepo.save(alert));
                }
            }

            if (inv.getExpiryDate() != null && !inv.getExpiryDate().isAfter(expiryHorizon)) {
                String expCode = "ALT-EXP-" + inv.getWarehouse().getId() + "-" + inv.getProduct().getId();
                if (alertRepo.findByAlertCode(expCode).isEmpty()) {
                    OperationalAlertEntity alert = new OperationalAlertEntity();
                    alert.setAlertCode(expCode);
                    alert.setCategory(AlertCategory.EXPIRY_RISK);
                    alert.setSeverity(inv.getExpiryDate().isBefore(LocalDate.now()) ? AlertSeverity.CRITICAL : AlertSeverity.WARNING);
                    alert.setWarehouseId(inv.getWarehouse().getId());
                    alert.setProductId(inv.getProduct().getId());
                    alert.setTitle("Expiry Risk: " + inv.getProduct().getSku());
                    alert.setMessage("Batch " + inv.getBatchNumber() + " expires on " + inv.getExpiryDate());
                    created.add(alertRepo.save(alert));
                }
            }
        }

        coreService.recordAudit(actor, "ALERTS_SCANNED", "OperationalAlert",
                String.valueOf(ALERT_SEQ.incrementAndGet()), "Generated " + created.size() + " alerts");
        return created;
    }

    @Transactional
    public OperationalAlertEntity acknowledgeAlert(Long alertId, String actor) {
        OperationalAlertEntity alert = alertRepo.findById(alertId)
                .orElseThrow(() -> new ResourceNotFoundException("Alert not found: " + alertId));
        alert.setAcknowledged(true);
        alert.setAcknowledgedBy(actor);
        return alertRepo.save(alert);
    }

    @Transactional
    public OperationalAlertEntity resolveAlert(Long alertId, String actor) {
        OperationalAlertEntity alert = alertRepo.findById(alertId)
                .orElseThrow(() -> new ResourceNotFoundException("Alert not found: " + alertId));
        alert.setAcknowledged(true);
        alert.setResolved(true);
        alert.setAcknowledgedBy(actor);
        alert.setResolvedAt(LocalDateTime.now());
        return alertRepo.save(alert);
    }

    @Transactional
    public List<SupplierScorecardEntity> refreshSupplierScorecards(String actor) {
        List<SupplierEntity> suppliers = supplierRepo.findAll();
        List<PurchaseOrderEntity> allPos = poRepo.findAll();
        List<GoodsReceiptItemEntity> allGrnItems = grnItemRepo.findAll();

        int totalAccepted = allGrnItems.stream().mapToInt(g -> g.getAcceptedQty() != null ? g.getAcceptedQty() : 0).sum();
        int totalDamagedOrRejected = allGrnItems.stream()
                .mapToInt(g -> (g.getDamagedQty() != null ? g.getDamagedQty() : 0) + (g.getRejectedQty() != null ? g.getRejectedQty() : 0))
                .sum();
        double globalQualityPct = (totalAccepted + totalDamagedOrRejected) == 0
                ? 98.0
                : (totalAccepted * 100.0) / (totalAccepted + totalDamagedOrRejected);

        List<SupplierScorecardEntity> cards = new ArrayList<>();
        for (SupplierEntity sup : suppliers) {
            List<PurchaseOrderEntity> supPos = allPos.stream()
                    .filter(p -> Objects.equals(p.getSupplierId(), sup.getId()))
                    .toList();

            long receivedCount = supPos.stream()
                    .filter(p -> p.getStatus() == PurchaseOrderStatus.RECEIVED || p.getStatus() == PurchaseOrderStatus.PARTIALLY_RECEIVED)
                    .count();
            double fillRateVal = supPos.isEmpty() ? 96.0 : Math.min(100.0, 82.0 + (receivedCount * 18.0 / supPos.size()));
            double onTimeVal = supPos.isEmpty() ? 94.0 : Math.min(100.0, 85.0 + (receivedCount * 15.0 / supPos.size()));

            BigDecimal onTimeRate = BigDecimal.valueOf(onTimeVal).setScale(2, RoundingMode.HALF_UP);
            BigDecimal qualityRate = BigDecimal.valueOf(globalQualityPct).setScale(2, RoundingMode.HALF_UP);
            BigDecimal fillRate = BigDecimal.valueOf(fillRateVal).setScale(2, RoundingMode.HALF_UP);
            BigDecimal composite = kpiCalculator.computeSupplierCompositeScore(onTimeRate, qualityRate, fillRate);

            SupplierScorecardEntity card = scorecardRepo.findBySupplierId(sup.getId())
                    .orElseGet(SupplierScorecardEntity::new);
            card.setSupplierId(sup.getId());
            card.setSupplierName(sup.getName());
            card.setTotalOrders(supPos.size());
            card.setOnTimeRate(onTimeRate);
            card.setQualityAcceptanceRate(qualityRate);
            card.setFillRate(fillRate);
            card.setCompositeScore(composite);
            card.setTier(kpiCalculator.resolveSupplierTier(composite));
            card.setEvaluatedAt(LocalDateTime.now());
            cards.add(scorecardRepo.save(card));
        }

        coreService.recordAudit(actor, "SUPPLIER_SCORECARDS_REFRESHED", "SupplierScorecard",
                "ALL", "Evaluated " + cards.size() + " suppliers");
        return scorecardRepo.findAllByOrderByCompositeScoreDesc();
    }

    public List<SupplierScorecardEntity> listScorecards() {
        List<SupplierScorecardEntity> existing = scorecardRepo.findAllByOrderByCompositeScoreDesc();
        if (existing.isEmpty()) {
            return refreshSupplierScorecards("system");
        }
        return existing;
    }
}
