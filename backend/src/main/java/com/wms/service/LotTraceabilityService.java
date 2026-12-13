package com.wms.service;

import com.wms.dto.ExtendedEnterpriseDtos.*;
import com.wms.entity.BatchLotAndSerialEntities.*;
import com.wms.exception.WmsExceptions.ConflictException;
import com.wms.exception.WmsExceptions.ResourceNotFoundException;
import com.wms.repository.ExtendedWmsRepositories.*;
import com.wms.repository.WmsRepositories.ProductRepo;
import com.wms.repository.WmsRepositories.WarehouseRepo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Provides full batch/lot genealogy, serialized unit allocation,
 * and product recall impact analysis across warehouses and sales orders.
 */
@Service
public class LotTraceabilityService {

    private static final AtomicLong RECALL_SEQ = new AtomicLong(11000);

    private final LotTraceabilityRepo lotRepo;
    private final SerialNumberUnitRepo serialRepo;
    private final RecallNoticeRepo recallRepo;
    private final WarehouseRepo warehouseRepo;
    private final ProductRepo productRepo;
    private final WmsCoreService coreService;

    public LotTraceabilityService(
            LotTraceabilityRepo lotRepo,
            SerialNumberUnitRepo serialRepo,
            RecallNoticeRepo recallRepo,
            WarehouseRepo warehouseRepo,
            ProductRepo productRepo,
            WmsCoreService coreService) {
        this.lotRepo = lotRepo;
        this.serialRepo = serialRepo;
        this.recallRepo = recallRepo;
        this.warehouseRepo = warehouseRepo;
        this.productRepo = productRepo;
        this.coreService = coreService;
    }

    public List<LotTraceabilityEntity> listLots() {
        return lotRepo.findAllByOrderByCreatedAtDesc();
    }

    public Map<String, Object> traceLot(String lotNumber) {
        LotTraceabilityEntity lot = lotRepo.findByLotNumber(lotNumber.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Lot not found: " + lotNumber));
        List<SerialNumberUnitEntity> serials = serialRepo.findByLotNumber(lot.getLotNumber());
        return Map.of("lot", lot, "serialUnits", serials);
    }

    @Transactional
    public LotTraceabilityEntity registerLot(RegisterLotRequest req, String actor) {
        warehouseRepo.findById(req.warehouseId())
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found: " + req.warehouseId()));
        productRepo.findById(req.productId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + req.productId()));

        String lotNo = req.lotNumber().trim().toUpperCase();
        if (lotRepo.findByLotNumber(lotNo).isPresent()) {
            throw new ConflictException("Duplicate lot number: " + lotNo);
        }

        LotTraceabilityEntity lot = new LotTraceabilityEntity();
        lot.setLotNumber(lotNo);
        lot.setWarehouseId(req.warehouseId());
        lot.setProductId(req.productId());
        lot.setSupplierId(req.supplierId());
        lot.setManufacturedDate(req.manufacturedDate());
        lot.setExpiryDate(req.expiryDate());
        lot.setReceivedQty(req.receivedQty());
        lot.setRemainingQty(req.receivedQty());
        lot.setStatus("ACTIVE");
        lotRepo.save(lot);

        if (req.serialNumbers() != null) {
            for (String sn : req.serialNumbers()) {
                if (sn == null || sn.isBlank()) continue;
                String cleanSn = sn.trim().toUpperCase();
                if (serialRepo.findBySerialNumber(cleanSn).isPresent()) {
                    throw new ConflictException("Duplicate serial number: " + cleanSn);
                }
                SerialNumberUnitEntity unit = new SerialNumberUnitEntity();
                unit.setSerialNumber(cleanSn);
                unit.setLotNumber(lotNo);
                unit.setWarehouseId(req.warehouseId());
                unit.setProductId(req.productId());
                unit.setState("IN_STOCK");
                serialRepo.save(unit);
            }
        }

        coreService.recordAudit(actor, "LOT_REGISTERED", "LotTraceabilityRecord",
                String.valueOf(lot.getId()), lotNo + " qty=" + req.receivedQty());
        return lot;
    }

    @Transactional
    public SerialNumberUnitEntity allocateSerialToOrder(AllocateSerialRequest req, String actor) {
        SerialNumberUnitEntity unit = serialRepo.findBySerialNumber(req.serialNumber().trim().toUpperCase())
                .orElseThrow(() -> new ResourceNotFoundException("Serial unit not found: " + req.serialNumber()));
        if (!"IN_STOCK".equalsIgnoreCase(unit.getState())) {
            throw new ConflictException("Serial unit is not available for allocation (state=" + unit.getState() + ")");
        }
        unit.setState("ALLOCATED");
        unit.setAssignedOrderId(req.salesOrderId());
        unit.setUpdatedAt(LocalDateTime.now());
        serialRepo.save(unit);

        lotRepo.findByLotNumber(unit.getLotNumber()).ifPresent(lot -> {
            lot.setRemainingQty(Math.max(0, lot.getRemainingQty() - 1));
            lotRepo.save(lot);
        });

        coreService.recordAudit(actor, "SERIAL_ALLOCATED", "SerialNumberUnit",
                String.valueOf(unit.getId()), unit.getSerialNumber() + " -> SO-" + req.salesOrderId());
        return unit;
    }

    public List<RecallNoticeEntity> listRecalls() {
        return recallRepo.findAllByOrderByIssuedAtDesc();
    }

    @Transactional
    public RecallNoticeEntity issueRecall(IssueRecallRequest req, String actor) {
        String lotNo = req.lotNumber().trim().toUpperCase();
        LotTraceabilityEntity lot = lotRepo.findByLotNumber(lotNo)
                .orElseThrow(() -> new ResourceNotFoundException("Lot not found: " + lotNo));

        lot.setStatus("RECALLED");
        lotRepo.save(lot);

        List<SerialNumberUnitEntity> units = serialRepo.findByLotNumber(lotNo);
        for (SerialNumberUnitEntity u : units) {
            u.setState("RECALLED");
            u.setUpdatedAt(LocalDateTime.now());
            serialRepo.save(u);
        }

        RecallNoticeEntity recall = new RecallNoticeEntity();
        recall.setRecallCode("RCL-" + RECALL_SEQ.incrementAndGet());
        recall.setLotNumber(lotNo);
        recall.setProductId(lot.getProductId());
        recall.setSeverity(req.severity().trim().toUpperCase());
        recall.setReason(req.reason().trim());
        recall.setAffectedUnits(Math.max(lot.getReceivedQty(), units.size()));
        recall.setStatus("OPEN");
        recall.setIssuedBy(actor);
        recallRepo.save(recall);

        coreService.recordAudit(actor, "RECALL_ISSUED", "RecallNotice",
                String.valueOf(recall.getId()), recall.getRecallCode() + " lot=" + lotNo);
        return recall;
    }
}
