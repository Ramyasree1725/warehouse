package com.wms.service;

import com.wms.dto.KittingDtos.*;
import com.wms.entity.CatalogInventoryEntities.InventoryEntity;
import com.wms.entity.CatalogInventoryEntities.InventoryMovementEntity;
import com.wms.entity.CatalogInventoryEntities.ProductEntity;
import com.wms.entity.IdentityEntities.WarehouseEntity;
import com.wms.entity.KittingEntities.*;
import com.wms.enums.KittingEnums.*;
import com.wms.enums.MovementType;
import com.wms.exception.WmsExceptions.BadRequestException;
import com.wms.exception.WmsExceptions.ConflictException;
import com.wms.exception.WmsExceptions.ResourceNotFoundException;
import com.wms.repository.KittingRepositories.*;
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
 * Manages Light-Manufacturing Kit Bills of Materials (BOM), component inventory
 * reservation/consumption during kit assembly or de-kitting, and Value-Added Services (VAS).
 */
@Service
public class KittingAssemblyService {

    private static final AtomicLong KIT_WO_SEQ = new AtomicLong(5000);
    private static final AtomicLong VAS_SEQ = new AtomicLong(3000);

    private final KitBomDefinitionRepo bomRepo;
    private final KitBomComponentRepo componentRepo;
    private final KittingWorkOrderRepo workOrderRepo;
    private final VasServiceTaskRepo vasRepo;
    private final WarehouseRepo warehouseRepo;
    private final ProductRepo productRepo;
    private final InventoryRepo inventoryRepo;
    private final MovementRepo movementRepo;
    private final WmsCoreService coreService;

    public KittingAssemblyService(
            KitBomDefinitionRepo bomRepo,
            KitBomComponentRepo componentRepo,
            KittingWorkOrderRepo workOrderRepo,
            VasServiceTaskRepo vasRepo,
            WarehouseRepo warehouseRepo,
            ProductRepo productRepo,
            InventoryRepo inventoryRepo,
            MovementRepo movementRepo,
            WmsCoreService coreService) {
        this.bomRepo = bomRepo;
        this.componentRepo = componentRepo;
        this.workOrderRepo = workOrderRepo;
        this.vasRepo = vasRepo;
        this.warehouseRepo = warehouseRepo;
        this.productRepo = productRepo;
        this.inventoryRepo = inventoryRepo;
        this.movementRepo = movementRepo;
        this.coreService = coreService;
    }

    public KittingOverviewMetrics getOverview() {
        long activeBoms = bomRepo.findByStatus(BomStatus.ACTIVE).size();
        long openWos = workOrderRepo.findByStatusIn(List.of(
                KittingWorkOrderStatus.PLANNED,
                KittingWorkOrderStatus.COMPONENTS_ALLOCATED,
                KittingWorkOrderStatus.IN_ASSEMBLY)).size();
        long completedWos = workOrderRepo.findByStatusIn(List.of(KittingWorkOrderStatus.QA_COMPLETED)).size();
        long pendingVas = vasRepo.findByStatus(VasTaskStatus.QUEUED).size()
                + vasRepo.findByStatus(VasTaskStatus.IN_PROGRESS).size();

        BigDecimal vasRevenue = vasRepo.findAll().stream()
                .filter(t -> t.getStatus() == VasTaskStatus.COMPLETED)
                .map(VasServiceTaskEntity::getTotalFeeInr)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new KittingOverviewMetrics(
                activeBoms,
                openWos,
                completedWos,
                pendingVas,
                vasRevenue.setScale(2, RoundingMode.HALF_UP)
        );
    }

    public List<KitBomDefinitionEntity> listBoms() {
        return bomRepo.findAllByOrderByCreatedAtDesc();
    }

    public KitBomDetailResponse getBomDetail(Long bomId) {
        KitBomDefinitionEntity bom = requireBom(bomId);
        return new KitBomDetailResponse(bom, componentRepo.findByBomId(bomId));
    }

    @Transactional
    public KitBomDetailResponse createBom(CreateKitBomRequest req, String actor) {
        ProductEntity kitProduct = productRepo.findById(req.kitProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Kit product not found: " + req.kitProductId()));

        String normalizedCode = req.bomCode().trim().toUpperCase();
        if (bomRepo.existsByBomCode(normalizedCode)) {
            throw new ConflictException("BOM code already exists: " + normalizedCode);
        }

        KitBomDefinitionEntity bom = new KitBomDefinitionEntity();
        bom.setBomCode(normalizedCode);
        bom.setKitProductId(kitProduct.getId());
        bom.setKitSku(kitProduct.getSku());
        bom.setKitName(kitProduct.getName());
        bom.setVersionTag(req.versionTag() != null ? req.versionTag().trim() : "v1.0");
        bom.setStandardLaborMinutes(req.standardLaborMinutes() != null ? req.standardLaborMinutes() : 12);
        bom.setAssemblyFeeInr(req.assemblyFeeInr() != null ? req.assemblyFeeInr() : BigDecimal.valueOf(45.0));
        bom.setStatus(BomStatus.ACTIVE);
        bom.setCreatedAt(LocalDateTime.now());
        bomRepo.save(bom);

        List<KitBomComponentEntity> savedComponents = new ArrayList<>();
        for (BomComponentInput compInput : req.components()) {
            if (compInput.componentProductId().equals(kitProduct.getId())) {
                throw new BadRequestException("A kit BOM cannot reference itself as a component");
            }
            ProductEntity compProd = productRepo.findById(compInput.componentProductId())
                    .orElseThrow(() -> new ResourceNotFoundException("Component product not found: " + compInput.componentProductId()));

            KitBomComponentEntity comp = new KitBomComponentEntity();
            comp.setBomId(bom.getId());
            comp.setComponentProductId(compProd.getId());
            comp.setComponentSku(compProd.getSku());
            comp.setQtyPerKit(compInput.qtyPerKit());
            comp.setIsOptional(Boolean.TRUE.equals(compInput.isOptional()));
            componentRepo.save(comp);
            savedComponents.add(comp);
        }

        coreService.recordAudit(actor, "KIT_BOM_CREATED", "KitBomDefinition", String.valueOf(bom.getId()), normalizedCode);
        return new KitBomDetailResponse(bom, savedComponents);
    }

    public List<KittingWorkOrderEntity> listWorkOrders() {
        return workOrderRepo.findAllByOrderByCreatedAtDesc();
    }

    @Transactional
    public KittingWorkOrderEntity createWorkOrder(CreateKittingWorkOrderRequest req, String actor) {
        warehouseRepo.findById(req.warehouseId())
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found: " + req.warehouseId()));
        KitBomDefinitionEntity bom = requireBom(req.bomId());
        if (bom.getStatus() != BomStatus.ACTIVE) {
            throw new ConflictException("BOM must be ACTIVE to create a kitting work order: " + bom.getBomCode());
        }

        List<KitBomComponentEntity> components = componentRepo.findByBomId(bom.getId());
        if (components.isEmpty()) {
            throw new BadRequestException("BOM has no components defined: " + bom.getBomCode());
        }

        if (req.orderType() != KittingWorkOrderType.DEKIT_DISASSEMBLY) {
            for (KitBomComponentEntity comp : components) {
                if (Boolean.TRUE.equals(comp.getIsOptional())) continue;
                int requiredQty = comp.getQtyPerKit() * req.targetKitQty();
                InventoryEntity inv = inventoryRepo.findByWarehouseIdAndProductId(req.warehouseId(), comp.getComponentProductId())
                        .orElse(null);
                int atp = inv != null ? inv.getAvailableToPromise() : 0;
                if (atp < requiredQty) {
                    throw new ConflictException("Insufficient available component stock for " + comp.getComponentSku()
                            + ": required " + requiredQty + ", available " + atp);
                }
            }
        }

        KittingWorkOrderEntity wo = new KittingWorkOrderEntity();
        wo.setWorkOrderCode("KIT-" + KIT_WO_SEQ.incrementAndGet());
        wo.setWarehouseId(req.warehouseId());
        wo.setBomId(bom.getId());
        wo.setKitSku(bom.getKitSku());
        wo.setOrderType(req.orderType());
        wo.setStatus(KittingWorkOrderStatus.COMPONENTS_ALLOCATED);
        wo.setTargetKitQty(req.targetKitQty());
        wo.setStationCode(req.stationCode() != null ? req.stationCode().trim().toUpperCase() : "KIT-BENCH-01");
        wo.setAssignedLead(req.assignedLead() != null ? req.assignedLead() : actor);
        wo.setTotalAssemblyCostInr(bom.getAssemblyFeeInr()
                .multiply(BigDecimal.valueOf(req.targetKitQty()))
                .setScale(2, RoundingMode.HALF_UP));
        wo.setCreatedAt(LocalDateTime.now());
        workOrderRepo.save(wo);

        coreService.recordAudit(actor, "KIT_WO_CREATED", "KittingWorkOrder", String.valueOf(wo.getId()), wo.getWorkOrderCode());
        return wo;
    }

    @Transactional
    public KittingWorkOrderEntity completeWorkOrder(Long workOrderId, CompleteKittingWorkOrderRequest req, String actor) {
        KittingWorkOrderEntity wo = workOrderRepo.findById(workOrderId)
                .orElseThrow(() -> new ResourceNotFoundException("Kitting work order not found: " + workOrderId));

        if (wo.getStatus() == KittingWorkOrderStatus.QA_COMPLETED || wo.getStatus() == KittingWorkOrderStatus.CANCELLED) {
            throw new ConflictException("Kitting work order already finalized: " + wo.getStatus());
        }
        if (req.completedKitQty() > wo.getTargetKitQty()) {
            throw new BadRequestException("Completed kit quantity cannot exceed target kit quantity");
        }

        KitBomDefinitionEntity bom = requireBom(wo.getBomId());
        WarehouseEntity warehouse = warehouseRepo.findById(wo.getWarehouseId())
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found: " + wo.getWarehouseId()));
        ProductEntity kitProduct = productRepo.findById(bom.getKitProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Kit product not found: " + bom.getKitProductId()));

        List<KitBomComponentEntity> components = componentRepo.findByBomId(bom.getId());

        if (wo.getOrderType() == KittingWorkOrderType.DEKIT_DISASSEMBLY) {
            adjustStock(warehouse, kitProduct, -req.completedKitQty(), MovementType.ADJUSTMENT, wo.getWorkOrderCode(),
                    "De-kitting parent kit consumption", actor);
            for (KitBomComponentEntity comp : components) {
                ProductEntity compProd = productRepo.findById(comp.getComponentProductId()).orElse(null);
                if (compProd != null) {
                    adjustStock(warehouse, compProd, comp.getQtyPerKit() * req.completedKitQty(),
                            MovementType.ADJUSTMENT, wo.getWorkOrderCode(), "De-kitting component recovery", actor);
                }
            }
        } else {
            for (KitBomComponentEntity comp : components) {
                if (Boolean.TRUE.equals(comp.getIsOptional())) continue;
                ProductEntity compProd = productRepo.findById(comp.getComponentProductId()).orElse(null);
                if (compProd != null) {
                    adjustStock(warehouse, compProd, -(comp.getQtyPerKit() * req.completedKitQty()),
                            MovementType.ADJUSTMENT, wo.getWorkOrderCode(), "Kit assembly component consumption", actor);
                }
            }
            adjustStock(warehouse, kitProduct, req.completedKitQty(), MovementType.GOODS_RECEIPT, wo.getWorkOrderCode(),
                    "Completed kitting finished-goods receipt", actor);
        }

        wo.setCompletedKitQty(req.completedKitQty());
        wo.setStatus(KittingWorkOrderStatus.QA_COMPLETED);
        wo.setCompletedAt(LocalDateTime.now());
        workOrderRepo.save(wo);

        coreService.recordAudit(actor, "KIT_WO_COMPLETED", "KittingWorkOrder",
                String.valueOf(wo.getId()), wo.getWorkOrderCode() + " qty=" + req.completedKitQty());
        return wo;
    }

    public List<VasServiceTaskEntity> listVasTasks() {
        return vasRepo.findAllByOrderByCreatedAtDesc();
    }

    @Transactional
    public VasServiceTaskEntity createVasTask(CreateVasTaskRequest req, String actor) {
        warehouseRepo.findById(req.warehouseId())
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found: " + req.warehouseId()));

        VasServiceTaskEntity task = new VasServiceTaskEntity();
        task.setVasCode("VAS-" + VAS_SEQ.incrementAndGet());
        task.setWarehouseId(req.warehouseId());
        task.setReferenceOrder(req.referenceOrder().trim().toUpperCase());
        task.setServiceType(req.serviceType());
        task.setUnitsToProcess(req.unitsToProcess());
        task.setUnitFeeInr(req.unitFeeInr());
        task.setTotalFeeInr(req.unitFeeInr()
                .multiply(BigDecimal.valueOf(req.unitsToProcess()))
                .setScale(2, RoundingMode.HALF_UP));
        task.setInstructions(req.instructions());
        task.setStatus(VasTaskStatus.QUEUED);
        task.setCreatedAt(LocalDateTime.now());
        vasRepo.save(task);

        coreService.recordAudit(actor, "VAS_TASK_CREATED", "VasServiceTask", String.valueOf(task.getId()), task.getVasCode());
        return task;
    }

    @Transactional
    public VasServiceTaskEntity completeVasTask(Long vasTaskId, String actor) {
        VasServiceTaskEntity task = vasRepo.findById(vasTaskId)
                .orElseThrow(() -> new ResourceNotFoundException("VAS task not found: " + vasTaskId));
        if (task.getStatus() == VasTaskStatus.COMPLETED || task.getStatus() == VasTaskStatus.CANCELLED) {
            throw new ConflictException("VAS task already closed: " + task.getStatus());
        }
        task.setStatus(VasTaskStatus.COMPLETED);
        task.setCompletedAt(LocalDateTime.now());
        vasRepo.save(task);

        coreService.recordAudit(actor, "VAS_TASK_COMPLETED", "VasServiceTask", String.valueOf(task.getId()), task.getVasCode());
        return task;
    }

    private void adjustStock(
            WarehouseEntity warehouse,
            ProductEntity product,
            int delta,
            MovementType movementType,
            String refCode,
            String notes,
            String actor) {
        InventoryEntity inv = inventoryRepo.findByWarehouseIdAndProductId(warehouse.getId(), product.getId())
                .orElseGet(() -> {
                    InventoryEntity created = new InventoryEntity();
                    created.setWarehouse(warehouse);
                    created.setProduct(product);
                    created.setQuantityOnHand(0);
                    created.setQuantityReserved(0);
                    return created;
                });

        int nextBalance = inv.getQuantityOnHand() + delta;
        if (nextBalance < 0) {
            throw new ConflictException("Stock cannot go negative for SKU " + product.getSku());
        }
        inv.setQuantityOnHand(nextBalance);
        inventoryRepo.save(inv);

        InventoryMovementEntity movement = new InventoryMovementEntity();
        movement.setWarehouseId(warehouse.getId());
        movement.setProductId(product.getId());
        movement.setMovementType(movementType);
        movement.setQtyDelta(delta);
        movement.setBalanceAfter(nextBalance);
        movement.setReferenceNumber(refCode);
        movement.setNotes(notes);
        movement.setActorEmail(actor);
        movementRepo.save(movement);
    }

    private KitBomDefinitionEntity requireBom(Long bomId) {
        return bomRepo.findById(bomId)
                .orElseThrow(() -> new ResourceNotFoundException("Kit BOM not found: " + bomId));
    }
}
