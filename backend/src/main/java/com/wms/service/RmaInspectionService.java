package com.wms.service;

import com.wms.dto.RmaInspectionDtos.*;
import com.wms.entity.CatalogInventoryEntities.InventoryEntity;
import com.wms.entity.CatalogInventoryEntities.InventoryMovementEntity;
import com.wms.entity.CatalogInventoryEntities.ProductEntity;
import com.wms.entity.IdentityEntities.WarehouseEntity;
import com.wms.entity.RmaInspectionEntities.*;
import com.wms.enums.MovementType;
import com.wms.enums.RmaInspectionEnums.*;
import com.wms.exception.WmsExceptions.BadRequestException;
import com.wms.exception.WmsExceptions.ConflictException;
import com.wms.exception.WmsExceptions.ResourceNotFoundException;
import com.wms.repository.RmaInspectionRepositories.*;
import com.wms.repository.WmsRepositories.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Orchestrates reverse-logistics RMA inspection grading, automated disposition routing,
 * refurbishment repair workflows, prime inventory restocking, and vendor credit recovery claims.
 */
@Service
public class RmaInspectionService {

    private static final AtomicLong RMA_SEQ = new AtomicLong(4000);
    private static final AtomicLong REFURB_SEQ = new AtomicLong(6000);
    private static final AtomicLong CLAIM_SEQ = new AtomicLong(8000);

    private final RmaInspectionOrderRepo rmaOrderRepo;
    private final RmaInspectionItemRepo rmaItemRepo;
    private final RefurbishmentWorkOrderRepo refurbRepo;
    private final VendorRecoveryClaimRepo claimRepo;
    private final WarehouseRepo warehouseRepo;
    private final ProductRepo productRepo;
    private final SupplierRepo supplierRepo;
    private final InventoryRepo inventoryRepo;
    private final MovementRepo movementRepo;
    private final WmsCoreService coreService;

    public RmaInspectionService(
            RmaInspectionOrderRepo rmaOrderRepo,
            RmaInspectionItemRepo rmaItemRepo,
            RefurbishmentWorkOrderRepo refurbRepo,
            VendorRecoveryClaimRepo claimRepo,
            WarehouseRepo warehouseRepo,
            ProductRepo productRepo,
            SupplierRepo supplierRepo,
            InventoryRepo inventoryRepo,
            MovementRepo movementRepo,
            WmsCoreService coreService) {
        this.rmaOrderRepo = rmaOrderRepo;
        this.rmaItemRepo = rmaItemRepo;
        this.refurbRepo = refurbRepo;
        this.claimRepo = claimRepo;
        this.warehouseRepo = warehouseRepo;
        this.productRepo = productRepo;
        this.supplierRepo = supplierRepo;
        this.inventoryRepo = inventoryRepo;
        this.movementRepo = movementRepo;
        this.coreService = coreService;
    }

    public RmaOverviewMetrics getOverviewMetrics() {
        List<RmaInspectionOrderEntity> orders = rmaOrderRepo.findAll();
        long awaiting = orders.stream()
                .filter(o -> o.getStatus() == RmaOrderStatus.RECEIVED_AT_DOCK || o.getStatus() == RmaOrderStatus.IN_INSPECTION)
                .count();
        long openRefurbs = refurbRepo.findByStatusIn(List.of(
                RefurbishmentStatus.OPEN, RefurbishmentStatus.PARTS_ALLOCATED, RefurbishmentStatus.IN_REPAIR)).size();
        long pendingClaims = claimRepo.findByStatusIn(List.of(
                VendorClaimStatus.DRAFT, VendorClaimStatus.SUBMITTED_TO_VENDOR)).size();

        BigDecimal recoveryTotal = orders.stream()
                .map(RmaInspectionOrderEntity::getTotalRecoveryValueInr)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal approvedCredits = claimRepo.findAll().stream()
                .filter(c -> c.getStatus() == VendorClaimStatus.APPROVED_CREDIT_NOTE
                        || c.getStatus() == VendorClaimStatus.PARTIAL_SETTLEMENT)
                .map(VendorRecoveryClaimEntity::getApprovedAmountInr)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new RmaOverviewMetrics(
                orders.size(),
                awaiting,
                openRefurbs,
                pendingClaims,
                recoveryTotal.setScale(2, RoundingMode.HALF_UP),
                approvedCredits.setScale(2, RoundingMode.HALF_UP)
        );
    }

    public List<RmaInspectionOrderEntity> listRmaOrders() {
        return rmaOrderRepo.findAllByOrderByCreatedAtDesc();
    }

    public RmaOrderDetailResponse getRmaOrderDetail(Long rmaOrderId) {
        RmaInspectionOrderEntity order = requireRmaOrder(rmaOrderId);
        return new RmaOrderDetailResponse(
                order,
                rmaItemRepo.findByRmaOrderId(rmaOrderId),
                refurbRepo.findByRmaOrderIdOrderByCreatedAtDesc(rmaOrderId),
                claimRepo.findByRmaOrderIdOrderByCreatedAtDesc(rmaOrderId)
        );
    }

    @Transactional
    public RmaOrderDetailResponse createRmaOrder(CreateRmaOrderRequest req, String actor) {
        warehouseRepo.findById(req.warehouseId())
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found: " + req.warehouseId()));

        RmaInspectionOrderEntity order = new RmaInspectionOrderEntity();
        order.setRmaCode("RMA-" + RMA_SEQ.incrementAndGet());
        order.setWarehouseId(req.warehouseId());
        order.setCustomerReference(req.customerReference().trim());
        order.setSalesOrderReference(req.salesOrderReference() != null ? req.salesOrderReference().trim().toUpperCase() : null);
        order.setReturnReason(req.returnReason().trim());
        order.setStatus(RmaOrderStatus.RECEIVED_AT_DOCK);
        order.setCreatedBy(actor);
        order.setCreatedAt(LocalDateTime.now());
        rmaOrderRepo.save(order);

        int expectedUnits = 0;
        List<RmaInspectionItemEntity> savedItems = new ArrayList<>();
        for (RmaItemInput itemInput : req.items()) {
            ProductEntity product = productRepo.findById(itemInput.productId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + itemInput.productId()));

            RmaInspectionItemEntity item = new RmaInspectionItemEntity();
            item.setRmaOrderId(order.getId());
            item.setProductId(product.getId());
            item.setSku(product.getSku());
            item.setQuantity(itemInput.quantity());
            item.setSerialNumber(itemInput.serialNumber());
            item.setDisposition(DispositionAction.PENDING);
            rmaItemRepo.save(item);
            savedItems.add(item);

            expectedUnits += itemInput.quantity();
        }

        order.setTotalUnitsExpected(expectedUnits);
        rmaOrderRepo.save(order);

        coreService.recordAudit(actor, "RMA_INSPECTION_CREATED", "RmaInspectionOrder",
                String.valueOf(order.getId()), order.getRmaCode());
        return new RmaOrderDetailResponse(order, savedItems, List.of(), List.of());
    }

    @Transactional
    public RmaOrderDetailResponse gradeRmaItem(Long rmaOrderId, GradeRmaItemRequest req, String actor) {
        RmaInspectionOrderEntity order = requireRmaOrder(rmaOrderId);
        if (order.getStatus() == RmaOrderStatus.CLOSED) {
            throw new ConflictException("Cannot grade items on a closed RMA order");
        }

        RmaInspectionItemEntity item = rmaItemRepo.findById(req.itemId())
                .orElseThrow(() -> new ResourceNotFoundException("RMA item not found: " + req.itemId()));
        if (!item.getRmaOrderId().equals(rmaOrderId)) {
            throw new BadRequestException("RMA item does not belong to order: " + order.getRmaCode());
        }
        if (item.getGrade() != null) {
            throw new ConflictException("RMA item already inspected and graded as " + item.getGrade());
        }

        ProductEntity product = productRepo.findById(item.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + item.getProductId()));

        DispositionAction disposition = req.overrideDisposition() != null && req.overrideDisposition() != DispositionAction.PENDING
                ? req.overrideDisposition()
                : defaultDispositionForGrade(req.grade());

        BigDecimal unitSelling = product.getSellingPrice() != null ? product.getSellingPrice() : BigDecimal.valueOf(100);
        BigDecimal recoveryFactor = recoveryMultiplierForDisposition(disposition);
        BigDecimal recoveryValue = unitSelling
                .multiply(BigDecimal.valueOf(item.getQuantity()))
                .multiply(recoveryFactor)
                .setScale(2, RoundingMode.HALF_UP);

        item.setGrade(req.grade());
        item.setDisposition(disposition);
        item.setDefectNotes(req.defectNotes());
        item.setEstimatedRecoveryInr(recoveryValue);
        item.setInspectedBy(actor);
        item.setInspectedAt(LocalDateTime.now());
        rmaItemRepo.save(item);

        if (disposition == DispositionAction.RESTOCK_PRIME_BIN) {
            restockInventory(order, product, item.getQuantity(), actor);
        } else if (disposition == DispositionAction.ROUTE_TO_REFURBISHMENT) {
            createRefurbishmentOrder(order, item, req.estimatedRepairCostInr());
        }

        List<RmaInspectionItemEntity> allItems = rmaItemRepo.findByRmaOrderId(rmaOrderId);
        int inspectedSum = allItems.stream()
                .filter(i -> i.getGrade() != null)
                .mapToInt(RmaInspectionItemEntity::getQuantity)
                .sum();
        BigDecimal totalRecovery = allItems.stream()
                .map(RmaInspectionItemEntity::getEstimatedRecoveryInr)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        boolean allGraded = allItems.stream().allMatch(i -> i.getGrade() != null);
        order.setTotalUnitsInspected(inspectedSum);
        order.setTotalRecoveryValueInr(totalRecovery);
        order.setStatus(allGraded ? RmaOrderStatus.DISPOSITIONED : RmaOrderStatus.IN_INSPECTION);
        rmaOrderRepo.save(order);

        coreService.recordAudit(actor, "RMA_ITEM_GRADED", "RmaInspectionItem",
                String.valueOf(item.getId()), req.grade().name() + " -> " + disposition.name());
        return getRmaOrderDetail(rmaOrderId);
    }

    public List<RefurbishmentWorkOrderEntity> listRefurbishments() {
        return refurbRepo.findAllByOrderByCreatedAtDesc();
    }

    @Transactional
    public RefurbishmentWorkOrderEntity completeRefurbishment(
            Long workOrderId,
            CompleteRefurbishmentRequest req,
            String actor) {
        RefurbishmentWorkOrderEntity wo = refurbRepo.findById(workOrderId)
                .orElseThrow(() -> new ResourceNotFoundException("Refurbishment work order not found: " + workOrderId));

        if (wo.getStatus() == RefurbishmentStatus.QA_PASSED || wo.getStatus() == RefurbishmentStatus.FAILED_TO_SCRAP) {
            throw new ConflictException("Refurbishment work order already completed: " + wo.getStatus());
        }

        wo.setStatus(req.targetStatus());
        wo.setActualRepairCostInr(req.actualRepairCostInr());
        wo.setTechnicianEmail(actor);
        if (req.technicianNotes() != null && !req.technicianNotes().isBlank()) {
            wo.setRepairChecklist(wo.getRepairChecklist() + " | " + req.technicianNotes().trim());
        }
        if (req.targetStatus() == RefurbishmentStatus.QA_PASSED || req.targetStatus() == RefurbishmentStatus.FAILED_TO_SCRAP) {
            wo.setCompletedAt(LocalDateTime.now());
        }
        refurbRepo.save(wo);

        if (req.targetStatus() == RefurbishmentStatus.QA_PASSED) {
            RmaInspectionOrderEntity order = requireRmaOrder(wo.getRmaOrderId());
            ProductEntity product = productRepo.findById(wo.getProductId()).orElse(null);
            if (product != null) {
                restockInventory(order, product, wo.getQuantity(), actor);
            }
        }

        coreService.recordAudit(actor, "RMA_REFURB_UPDATED", "RefurbishmentWorkOrder",
                String.valueOf(wo.getId()), wo.getWorkOrderCode() + " -> " + req.targetStatus());
        return wo;
    }

    public List<VendorRecoveryClaimEntity> listVendorClaims() {
        return claimRepo.findAllByOrderByCreatedAtDesc();
    }

    @Transactional
    public VendorRecoveryClaimEntity createVendorClaim(CreateVendorClaimRequest req, String actor) {
        supplierRepo.findById(req.supplierId())
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found: " + req.supplierId()));
        requireRmaOrder(req.rmaOrderId());
        RmaInspectionItemEntity item = rmaItemRepo.findById(req.rmaItemId())
                .orElseThrow(() -> new ResourceNotFoundException("RMA item not found: " + req.rmaItemId()));
        if (!item.getRmaOrderId().equals(req.rmaOrderId())) {
            throw new BadRequestException("RMA item does not belong to specified RMA order");
        }

        VendorRecoveryClaimEntity claim = new VendorRecoveryClaimEntity();
        claim.setClaimCode("CLM-" + CLAIM_SEQ.incrementAndGet());
        claim.setSupplierId(req.supplierId());
        claim.setRmaOrderId(req.rmaOrderId());
        claim.setRmaItemId(req.rmaItemId());
        claim.setClaimedAmountInr(req.claimedAmountInr());
        claim.setStatus(VendorClaimStatus.SUBMITTED_TO_VENDOR);
        claim.setCreatedAt(LocalDateTime.now());
        claimRepo.save(claim);

        coreService.recordAudit(actor, "RMA_VENDOR_CLAIM_CREATED", "VendorRecoveryClaim",
                String.valueOf(claim.getId()), claim.getClaimCode());
        return claim;
    }

    @Transactional
    public VendorRecoveryClaimEntity settleVendorClaim(Long claimId, SettleVendorClaimRequest req, String actor) {
        VendorRecoveryClaimEntity claim = claimRepo.findById(claimId)
                .orElseThrow(() -> new ResourceNotFoundException("Vendor recovery claim not found: " + claimId));

        if (req.approvedAmountInr().compareTo(claim.getClaimedAmountInr()) > 0) {
            throw new BadRequestException("Approved credit amount cannot exceed claimed amount");
        }

        claim.setStatus(req.status());
        claim.setApprovedAmountInr(req.approvedAmountInr());
        claim.setCreditNoteReference(req.creditNoteReference());
        if (req.status() == VendorClaimStatus.APPROVED_CREDIT_NOTE
                || req.status() == VendorClaimStatus.PARTIAL_SETTLEMENT
                || req.status() == VendorClaimStatus.REJECTED) {
            claim.setSettledAt(LocalDateTime.now());
        }
        claimRepo.save(claim);

        coreService.recordAudit(actor, "RMA_VENDOR_CLAIM_SETTLED", "VendorRecoveryClaim",
                String.valueOf(claim.getId()), req.status().name() + " INR " + req.approvedAmountInr());
        return claim;
    }

    @Transactional
    public RmaInspectionOrderEntity closeRmaOrder(Long rmaOrderId, String actor) {
        RmaInspectionOrderEntity order = requireRmaOrder(rmaOrderId);
        List<RmaInspectionItemEntity> items = rmaItemRepo.findByRmaOrderId(rmaOrderId);
        boolean anyPending = items.stream().anyMatch(i -> i.getDisposition() == DispositionAction.PENDING);
        if (anyPending) {
            throw new ConflictException("All RMA items must be graded and dispositioned before closing the RMA order");
        }
        order.setStatus(RmaOrderStatus.CLOSED);
        order.setClosedAt(LocalDateTime.now());
        rmaOrderRepo.save(order);

        coreService.recordAudit(actor, "RMA_ORDER_CLOSED", "RmaInspectionOrder",
                String.valueOf(order.getId()), order.getRmaCode());
        return order;
    }

    private void createRefurbishmentOrder(
            RmaInspectionOrderEntity order,
            RmaInspectionItemEntity item,
            BigDecimal estimatedCost) {
        RefurbishmentWorkOrderEntity wo = new RefurbishmentWorkOrderEntity();
        wo.setWorkOrderCode("RFB-" + REFURB_SEQ.incrementAndGet());
        wo.setRmaOrderId(order.getId());
        wo.setRmaItemId(item.getId());
        wo.setProductId(item.getProductId());
        wo.setSku(item.getSku());
        wo.setQuantity(item.getQuantity());
        wo.setRepairChecklist("Diagnostics, Firmware/Component Check, Outer Carton Re-seal");
        wo.setEstimatedRepairCostInr(estimatedCost != null ? estimatedCost : BigDecimal.valueOf(150));
        wo.setStatus(RefurbishmentStatus.OPEN);
        wo.setCreatedAt(LocalDateTime.now());
        refurbRepo.save(wo);
    }

    private void restockInventory(RmaInspectionOrderEntity order, ProductEntity product, int qty, String actor) {
        WarehouseEntity warehouse = warehouseRepo.findById(order.getWarehouseId())
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found: " + order.getWarehouseId()));

        InventoryEntity inv = inventoryRepo.findByWarehouseIdAndProductId(warehouse.getId(), product.getId())
                .orElseGet(() -> {
                    InventoryEntity created = new InventoryEntity();
                    created.setWarehouse(warehouse);
                    created.setProduct(product);
                    created.setQuantityOnHand(0);
                    created.setQuantityReserved(0);
                    return created;
                });

        int updatedQty = inv.getQuantityOnHand() + qty;
        inv.setQuantityOnHand(updatedQty);
        inventoryRepo.save(inv);

        InventoryMovementEntity mov = new InventoryMovementEntity();
        mov.setWarehouseId(warehouse.getId());
        mov.setProductId(product.getId());
        mov.setMovementType(MovementType.RETURN_RESTOCK);
        mov.setQtyDelta(qty);
        mov.setBalanceAfter(updatedQty);
        mov.setReferenceNumber(order.getRmaCode());
        mov.setNotes("RMA inspection prime restock");
        mov.setActorEmail(actor);
        movementRepo.save(mov);
    }

    private DispositionAction defaultDispositionForGrade(InspectionGrade grade) {
        return switch (grade) {
            case GRADE_A_NEW_SEALED -> DispositionAction.RESTOCK_PRIME_BIN;
            case GRADE_B_MINOR_COSMETIC -> DispositionAction.REPACK_OUTLET_GRADE_B;
            case GRADE_C_REFURBISHABLE -> DispositionAction.ROUTE_TO_REFURBISHMENT;
            case GRADE_D_DEFECTIVE_SCRAP -> DispositionAction.VENDOR_RTV_CLAIM;
        };
    }

    private BigDecimal recoveryMultiplierForDisposition(DispositionAction action) {
        return switch (action) {
            case RESTOCK_PRIME_BIN -> BigDecimal.valueOf(1.00);
            case REPACK_OUTLET_GRADE_B -> BigDecimal.valueOf(0.75);
            case ROUTE_TO_REFURBISHMENT -> BigDecimal.valueOf(0.65);
            case VENDOR_RTV_CLAIM -> BigDecimal.valueOf(0.85);
            case LIQUIDATE_OR_SCRAP, PENDING -> BigDecimal.valueOf(0.10);
        };
    }

    private RmaInspectionOrderEntity requireRmaOrder(Long rmaOrderId) {
        return rmaOrderRepo.findById(rmaOrderId)
                .orElseThrow(() -> new ResourceNotFoundException("RMA inspection order not found: " + rmaOrderId));
    }
}
