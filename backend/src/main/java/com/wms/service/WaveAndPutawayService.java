package com.wms.service;

import com.wms.analytics.WarehouseSlottingOptimizer;
import com.wms.dto.EnterpriseDtos.*;
import com.wms.entity.CatalogInventoryEntities.InventoryEntity;
import com.wms.entity.CatalogInventoryEntities.ProductEntity;
import com.wms.entity.IdentityEntities.WarehouseBinEntity;
import com.wms.entity.OrderProcurementEntities.SalesOrderEntity;
import com.wms.entity.OrderProcurementEntities.SalesOrderItemEntity;
import com.wms.entity.WaveFulfillmentEntities.*;
import com.wms.enums.PutawayStatus;
import com.wms.enums.SalesOrderStatus;
import com.wms.enums.WaveStatus;
import com.wms.exception.WmsExceptions.BadRequestException;
import com.wms.exception.WmsExceptions.ConflictException;
import com.wms.exception.WmsExceptions.ResourceNotFoundException;
import com.wms.repository.EnterpriseWmsRepositories.*;
import com.wms.repository.WmsRepositories.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Orchestrates batch wave picking across sales orders and directed bin putaway tasks.
 */
@Service
public class WaveAndPutawayService {

    private static final AtomicLong WAVE_SEQ = new AtomicLong(2000);
    private static final AtomicLong PUTAWAY_SEQ = new AtomicLong(3000);

    private final PickWaveRepo waveRepo;
    private final PickWaveLineRepo waveLineRepo;
    private final PutawayTaskRepo putawayRepo;
    private final SalesOrderRepo salesOrderRepo;
    private final SalesOrderItemRepo salesItemRepo;
    private final InventoryRepo inventoryRepo;
    private final ProductRepo productRepo;
    private final WarehouseRepo warehouseRepo;
    private final BinRepo binRepo;
    private final WarehouseSlottingOptimizer slottingOptimizer;
    private final WmsCoreService coreService;

    public WaveAndPutawayService(
            PickWaveRepo waveRepo,
            PickWaveLineRepo waveLineRepo,
            PutawayTaskRepo putawayRepo,
            SalesOrderRepo salesOrderRepo,
            SalesOrderItemRepo salesItemRepo,
            InventoryRepo inventoryRepo,
            ProductRepo productRepo,
            WarehouseRepo warehouseRepo,
            BinRepo binRepo,
            WarehouseSlottingOptimizer slottingOptimizer,
            WmsCoreService coreService) {
        this.waveRepo = waveRepo;
        this.waveLineRepo = waveLineRepo;
        this.putawayRepo = putawayRepo;
        this.salesOrderRepo = salesOrderRepo;
        this.salesItemRepo = salesItemRepo;
        this.inventoryRepo = inventoryRepo;
        this.productRepo = productRepo;
        this.warehouseRepo = warehouseRepo;
        this.binRepo = binRepo;
        this.slottingOptimizer = slottingOptimizer;
        this.coreService = coreService;
    }

    public List<PickWaveEntity> listWaves() {
        return waveRepo.findAllByOrderByCreatedAtDesc();
    }

    public Map<String, Object> getWaveDetails(Long waveId) {
        PickWaveEntity wave = requireWave(waveId);
        return Map.of("wave", wave, "lines", waveLineRepo.findByWaveId(waveId));
    }

    @Transactional
    public PickWaveEntity createWave(CreateWaveRequest req, String actor) {
        warehouseRepo.findById(req.warehouseId())
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found: " + req.warehouseId()));

        List<PickWaveLineEntity> stagedLines = new ArrayList<>();
        int totalUnits = 0;

        for (Long soId : req.salesOrderIds()) {
            SalesOrderEntity so = salesOrderRepo.findById(soId)
                    .orElseThrow(() -> new ResourceNotFoundException("Sales order not found: " + soId));
            if (!Objects.equals(so.getWarehouseId(), req.warehouseId())) {
                throw new BadRequestException("Sales order " + so.getOrderNumber() + " belongs to a different warehouse");
            }
            if (so.getStatus() == SalesOrderStatus.CANCELLED || so.getStatus() == SalesOrderStatus.SHIPPED) {
                throw new ConflictException("Sales order " + so.getOrderNumber() + " cannot join wave in status " + so.getStatus());
            }

            List<SalesOrderItemEntity> items = salesItemRepo.findBySalesOrderId(soId);
            for (SalesOrderItemEntity item : items) {
                ProductEntity prod = productRepo.findById(item.getProductId())
                        .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + item.getProductId()));
                String binCode = inventoryRepo.findByWarehouseIdAndProductId(req.warehouseId(), item.getProductId())
                        .map(inv -> inv.getBin() != null ? inv.getBin().getLocationCode() : "UNASSIGNED")
                        .orElse("UNASSIGNED");

                PickWaveLineEntity line = new PickWaveLineEntity();
                line.setSalesOrderId(soId);
                line.setProductId(prod.getId());
                line.setSku(prod.getSku());
                line.setBinCode(binCode);
                line.setRequestedQty(item.getQuantity());
                stagedLines.add(line);
                totalUnits += item.getQuantity();
            }
        }

        if (stagedLines.isEmpty()) {
            throw new BadRequestException("Selected sales orders contain no pickable line items");
        }

        PickWaveEntity wave = new PickWaveEntity();
        wave.setWaveCode("WAVE-" + WAVE_SEQ.incrementAndGet());
        wave.setWarehouseId(req.warehouseId());
        wave.setPriorityLevel(req.priorityLevel() != null ? req.priorityLevel().toUpperCase() : "NORMAL");
        wave.setAssignedPicker(req.assignedPicker() != null ? req.assignedPicker() : "staff@wms.demo");
        wave.setStatus(WaveStatus.DRAFT);
        wave.setTotalOrders(req.salesOrderIds().size());
        wave.setTotalUnits(totalUnits);
        wave.setCreatedBy(actor);
        waveRepo.save(wave);

        for (PickWaveLineEntity line : stagedLines) {
            line.setWaveId(wave.getId());
            waveLineRepo.save(line);
        }

        coreService.recordAudit(actor, "PICK_WAVE_CREATED", "PickWave",
                String.valueOf(wave.getId()), wave.getWaveCode() + " orders=" + req.salesOrderIds().size());
        return wave;
    }

    @Transactional
    public PickWaveEntity releaseWave(Long waveId, String actor) {
        PickWaveEntity wave = requireWave(waveId);
        if (wave.getStatus() != WaveStatus.DRAFT) {
            throw new ConflictException("Only DRAFT waves can be released");
        }
        wave.setStatus(WaveStatus.RELEASED);
        wave.setReleasedAt(LocalDateTime.now());
        waveRepo.save(wave);
        coreService.recordAudit(actor, "PICK_WAVE_RELEASED", "PickWave", String.valueOf(waveId), wave.getWaveCode());
        return wave;
    }

    @Transactional
    public PickWaveEntity confirmPickLine(Long waveId, PickLineConfirmRequest req, String actor) {
        PickWaveEntity wave = requireWave(waveId);
        if (wave.getStatus() == WaveStatus.DRAFT || wave.getStatus() == WaveStatus.CANCELLED || wave.getStatus() == WaveStatus.COMPLETED) {
            throw new ConflictException("Wave is not active for picking: " + wave.getStatus());
        }

        PickWaveLineEntity line = waveLineRepo.findById(req.lineId())
                .orElseThrow(() -> new ResourceNotFoundException("Pick wave line not found: " + req.lineId()));
        if (!Objects.equals(line.getWaveId(), waveId)) {
            throw new BadRequestException("Pick line does not belong to wave " + waveId);
        }
        if (req.pickedQty() > line.getRequestedQty()) {
            throw new BadRequestException("Picked quantity exceeds requested quantity");
        }

        line.setPickedQty(req.pickedQty());
        line.setCompleted(Objects.equals(req.pickedQty(), line.getRequestedQty()));
        waveLineRepo.save(line);

        List<PickWaveLineEntity> allLines = waveLineRepo.findByWaveId(waveId);
        int pickedSum = allLines.stream().mapToInt(PickWaveLineEntity::getPickedQty).sum();
        boolean allDone = allLines.stream().allMatch(PickWaveLineEntity::getCompleted);

        wave.setPickedUnits(pickedSum);
        wave.setStatus(allDone ? WaveStatus.COMPLETED : WaveStatus.PICKING);
        if (allDone) {
            wave.setCompletedAt(LocalDateTime.now());
        }
        waveRepo.save(wave);

        coreService.recordAudit(actor, "PICK_LINE_CONFIRMED", "PickWave",
                String.valueOf(waveId), line.getSku() + " picked=" + req.pickedQty());
        return wave;
    }

    public List<PutawayTaskEntity> listPutawayTasks() {
        return putawayRepo.findAllByOrderByCreatedAtDesc();
    }

    @Transactional
    public PutawayTaskEntity createPutawayTask(CreatePutawayRequest req, String actor) {
        warehouseRepo.findById(req.warehouseId())
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found: " + req.warehouseId()));
        productRepo.findById(req.productId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + req.productId()));

        WarehouseBinEntity targetBin;
        if (req.targetBinId() != null) {
            targetBin = binRepo.findById(req.targetBinId())
                    .orElseThrow(() -> new ResourceNotFoundException("Bin not found: " + req.targetBinId()));
        } else {
            List<WarehouseBinEntity> whBins = binRepo.findByWarehouseId(req.warehouseId());
            List<InventoryEntity> whInv = inventoryRepo.findByWarehouseId(req.warehouseId());
            targetBin = slottingOptimizer.suggestOptimalTargetBin(req.warehouseId(), req.quantity(), whBins, whInv)
                    .orElseThrow(() -> new BadRequestException("No suitable warehouse bin has remaining capacity"));
        }

        PutawayTaskEntity task = new PutawayTaskEntity();
        task.setTaskCode("PUT-" + PUTAWAY_SEQ.incrementAndGet());
        task.setWarehouseId(req.warehouseId());
        task.setProductId(req.productId());
        task.setTargetBinId(targetBin.getId());
        task.setTargetBinCode(targetBin.getLocationCode());
        task.setQuantity(req.quantity());
        task.setSourceReference(req.sourceReference());
        task.setAssignedTo(req.assignedTo() != null ? req.assignedTo() : "staff@wms.demo");
        task.setStatus(req.assignedTo() != null ? PutawayStatus.ASSIGNED : PutawayStatus.PENDING);
        putawayRepo.save(task);

        coreService.recordAudit(actor, "PUTAWAY_TASK_CREATED", "PutawayTask",
                String.valueOf(task.getId()), task.getTaskCode() + " -> " + targetBin.getLocationCode());
        return task;
    }

    @Transactional
    public PutawayTaskEntity completePutawayTask(Long taskId, String actor) {
        PutawayTaskEntity task = putawayRepo.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Putaway task not found: " + taskId));
        if (task.getStatus() == PutawayStatus.COMPLETED) {
            throw new ConflictException("Putaway task already completed");
        }
        task.setStatus(PutawayStatus.COMPLETED);
        task.setCompletedAt(LocalDateTime.now());
        putawayRepo.save(task);

        inventoryRepo.findByWarehouseIdAndProductId(task.getWarehouseId(), task.getProductId()).ifPresent(inv -> {
            if (task.getTargetBinId() != null) {
                binRepo.findById(task.getTargetBinId()).ifPresent(inv::setBin);
                inventoryRepo.save(inv);
            }
        });

        coreService.recordAudit(actor, "PUTAWAY_COMPLETED", "PutawayTask",
                String.valueOf(taskId), task.getTaskCode() + " -> " + task.getTargetBinCode());
        return task;
    }

    private PickWaveEntity requireWave(Long waveId) {
        return waveRepo.findById(waveId)
                .orElseThrow(() -> new ResourceNotFoundException("Pick wave not found: " + waveId));
    }
}
