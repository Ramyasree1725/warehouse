package com.wms.service;

import com.wms.dto.EnterpriseDtos.*;
import com.wms.entity.CatalogInventoryEntities.InventoryEntity;
import com.wms.entity.CycleCountEntities.CycleCountLineEntity;
import com.wms.entity.CycleCountEntities.CycleCountPlanEntity;
import com.wms.enums.CycleCountStatus;
import com.wms.enums.MovementType;
import com.wms.exception.WmsExceptions.BadRequestException;
import com.wms.exception.WmsExceptions.ConflictException;
import com.wms.exception.WmsExceptions.ResourceNotFoundException;
import com.wms.repository.EnterpriseWmsRepositories.CycleCountLineRepo;
import com.wms.repository.EnterpriseWmsRepositories.CycleCountPlanRepo;
import com.wms.repository.WmsRepositories.InventoryRepo;
import com.wms.repository.WmsRepositories.WarehouseRepo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Manages warehouse cycle counting lifecycle: planning, count capture,
 * variance analysis, and atomic inventory ledger reconciliation.
 */
@Service
public class CycleCountService {

    private static final AtomicLong SEQ = new AtomicLong(1000);

    private final CycleCountPlanRepo planRepo;
    private final CycleCountLineRepo lineRepo;
    private final WarehouseRepo warehouseRepo;
    private final InventoryRepo inventoryRepo;
    private final WmsCoreService coreService;

    public CycleCountService(
            CycleCountPlanRepo planRepo,
            CycleCountLineRepo lineRepo,
            WarehouseRepo warehouseRepo,
            InventoryRepo inventoryRepo,
            WmsCoreService coreService) {
        this.planRepo = planRepo;
        this.lineRepo = lineRepo;
        this.warehouseRepo = warehouseRepo;
        this.inventoryRepo = inventoryRepo;
        this.coreService = coreService;
    }

    public List<CycleCountPlanSummary> listPlans() {
        return planRepo.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toSummary)
                .toList();
    }

    public Map<String, Object> getPlanDetails(Long planId) {
        CycleCountPlanEntity plan = requirePlan(planId);
        List<CycleCountLineEntity> lines = lineRepo.findByPlanId(planId);
        return Map.of("plan", toSummary(plan), "lines", lines);
    }

    @Transactional
    public CycleCountPlanSummary createPlan(CreateCycleCountRequest req, String actor) {
        warehouseRepo.findById(req.warehouseId())
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found: " + req.warehouseId()));

        List<InventoryEntity> whInv = inventoryRepo.findByWarehouseId(req.warehouseId());
        if (req.productIds() != null && !req.productIds().isEmpty()) {
            Set<Long> targetSet = new HashSet<>(req.productIds());
            whInv = whInv.stream()
                    .filter(i -> i.getProduct() != null && targetSet.contains(i.getProduct().getId()))
                    .toList();
        }
        if (whInv.isEmpty()) {
            throw new BadRequestException("No matching inventory rows found in warehouse for cycle count");
        }

        CycleCountPlanEntity plan = new CycleCountPlanEntity();
        plan.setPlanCode("CC-" + SEQ.incrementAndGet());
        plan.setWarehouseId(req.warehouseId());
        plan.setZoneCode(req.zoneCode());
        plan.setScheduledDate(req.scheduledDate() != null ? req.scheduledDate() : LocalDate.now());
        plan.setAssignedCounter(req.assignedCounter());
        plan.setBlindCount(req.blindCount() == null || req.blindCount());
        plan.setStatus(CycleCountStatus.PLANNED);
        plan.setNotes(req.notes());
        plan.setCreatedBy(actor);
        planRepo.save(plan);

        for (InventoryEntity inv : whInv) {
            CycleCountLineEntity line = new CycleCountLineEntity();
            line.setPlanId(plan.getId());
            line.setProductId(inv.getProduct().getId());
            line.setSku(inv.getProduct().getSku());
            line.setBinCode(inv.getBin() != null ? inv.getBin().getLocationCode() : "UNASSIGNED");
            line.setExpectedQty(inv.getQuantityOnHand());
            line.setUnitCost(inv.getProduct().getPurchasePrice());
            lineRepo.save(line);
        }

        coreService.recordAudit(actor, "CYCLE_COUNT_CREATED", "CycleCountPlan",
                String.valueOf(plan.getId()), plan.getPlanCode() + " (" + whInv.size() + " lines)");
        return toSummary(plan);
    }

    @Transactional
    public CycleCountPlanSummary submitCounts(Long planId, SubmitCycleCountRequest req, String actor) {
        CycleCountPlanEntity plan = requirePlan(planId);
        if (plan.getStatus() == CycleCountStatus.RECONCILED || plan.getStatus() == CycleCountStatus.CANCELLED) {
            throw new ConflictException("Cycle count plan is already finalized: " + plan.getStatus());
        }

        List<CycleCountLineEntity> existingLines = lineRepo.findByPlanId(planId);
        Map<Long, CycleCountLineEntity> byId = new HashMap<>();
        for (CycleCountLineEntity line : existingLines) {
            byId.put(line.getId(), line);
        }

        for (CycleCountLineInput input : req.lines()) {
            CycleCountLineEntity line = byId.get(input.lineId());
            if (line == null) {
                throw new ResourceNotFoundException("Cycle count line not found: " + input.lineId());
            }
            int variance = input.countedQty() - line.getExpectedQty();
            BigDecimal varianceVal = line.getUnitCost()
                    .multiply(BigDecimal.valueOf(variance))
                    .setScale(2, RoundingMode.HALF_UP);

            line.setCountedQty(input.countedQty());
            line.setVarianceQty(variance);
            line.setVarianceValue(varianceVal);
            line.setRecountRequired(Math.abs(variance) >= 10);
            line.setDiscrepancyReason(input.discrepancyReason());
            line.setCountedBy(actor);
            line.setCountedAt(LocalDateTime.now());
            lineRepo.save(line);
        }

        int totalVarUnits = 0;
        BigDecimal totalVarValue = BigDecimal.ZERO;
        boolean allCounted = true;
        for (CycleCountLineEntity line : existingLines) {
            if (line.getCountedQty() == null) {
                allCounted = false;
            } else {
                totalVarUnits += line.getVarianceQty();
                totalVarValue = totalVarValue.add(line.getVarianceValue());
            }
        }

        plan.setTotalVarianceUnits(totalVarUnits);
        plan.setTotalVarianceValue(totalVarValue.setScale(2, RoundingMode.HALF_UP));
        plan.setStatus(allCounted ? CycleCountStatus.PENDING_APPROVAL : CycleCountStatus.IN_PROGRESS);
        planRepo.save(plan);

        coreService.recordAudit(actor, "CYCLE_COUNT_SUBMITTED", "CycleCountPlan",
                String.valueOf(planId), plan.getPlanCode() + " variance=" + totalVarUnits);
        return toSummary(plan);
    }

    @Transactional
    public CycleCountPlanSummary approveAndReconcile(Long planId, String actor) {
        CycleCountPlanEntity plan = requirePlan(planId);
        if (plan.getStatus() == CycleCountStatus.RECONCILED) {
            throw new ConflictException("Cycle count plan already reconciled");
        }
        if (plan.getStatus() == CycleCountStatus.CANCELLED) {
            throw new ConflictException("Cancelled cycle count plan cannot be reconciled");
        }

        List<CycleCountLineEntity> lines = lineRepo.findByPlanId(planId);
        boolean hasUncounted = lines.stream().anyMatch(l -> l.getCountedQty() == null);
        if (hasUncounted) {
            throw new BadRequestException("All lines must be counted before reconciliation");
        }

        for (CycleCountLineEntity line : lines) {
            if (line.getVarianceQty() != 0) {
                coreService.adjustStock(
                        plan.getWarehouseId(),
                        line.getProductId(),
                        line.getVarianceQty(),
                        MovementType.ADJUSTMENT,
                        plan.getPlanCode(),
                        null,
                        null,
                        "Cycle count reconciliation (" + line.getSku() + ")",
                        actor
                );
            }
        }

        plan.setStatus(CycleCountStatus.RECONCILED);
        plan.setApprovedBy(actor);
        plan.setReconciledAt(LocalDateTime.now());
        planRepo.save(plan);

        coreService.recordAudit(actor, "CYCLE_COUNT_RECONCILED", "CycleCountPlan",
                String.valueOf(planId), plan.getPlanCode() + " reconciled");
        return toSummary(plan);
    }

    @Transactional
    public CycleCountPlanSummary cancelPlan(Long planId, String actor) {
        CycleCountPlanEntity plan = requirePlan(planId);
        if (plan.getStatus() == CycleCountStatus.RECONCILED) {
            throw new ConflictException("Reconciled plans cannot be cancelled");
        }
        plan.setStatus(CycleCountStatus.CANCELLED);
        planRepo.save(plan);
        coreService.recordAudit(actor, "CYCLE_COUNT_CANCELLED", "CycleCountPlan",
                String.valueOf(planId), plan.getPlanCode());
        return toSummary(plan);
    }

    private CycleCountPlanEntity requirePlan(Long planId) {
        return planRepo.findById(planId)
                .orElseThrow(() -> new ResourceNotFoundException("Cycle count plan not found: " + planId));
    }

    private CycleCountPlanSummary toSummary(CycleCountPlanEntity plan) {
        List<CycleCountLineEntity> lines = lineRepo.findByPlanId(plan.getId());
        int counted = (int) lines.stream().filter(l -> l.getCountedQty() != null).count();
        return new CycleCountPlanSummary(
                plan.getId(),
                plan.getPlanCode(),
                plan.getWarehouseId(),
                plan.getZoneCode(),
                plan.getScheduledDate(),
                plan.getStatus(),
                plan.getAssignedCounter(),
                plan.getBlindCount(),
                lines.size(),
                counted,
                plan.getTotalVarianceUnits(),
                plan.getTotalVarianceValue(),
                plan.getCreatedAt(),
                plan.getReconciledAt()
        );
    }
}
