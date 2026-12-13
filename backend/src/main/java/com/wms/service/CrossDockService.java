package com.wms.service;

import com.wms.dto.CrossDockDtos.*;
import com.wms.entity.CatalogInventoryEntities.ProductEntity;
import com.wms.entity.CrossDockEntities.*;
import com.wms.enums.CrossDockEnums.*;
import com.wms.exception.WmsExceptions.BadRequestException;
import com.wms.exception.WmsExceptions.ConflictException;
import com.wms.exception.WmsExceptions.ResourceNotFoundException;
import com.wms.repository.CrossDockRepositories.*;
import com.wms.repository.WmsRepositories.ProductRepo;
import com.wms.repository.WmsRepositories.WarehouseRepo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Coordinates cross-dock staging lane allocation, direct inbound-to-outbound matching,
 * floor transfer task orchestration, outbound trailer loading, and SLA compliance tracking.
 */
@Service
public class CrossDockService {

    private static final AtomicLong ORDER_SEQ = new AtomicLong(7000);
    private static final AtomicLong TASK_SEQ = new AtomicLong(9000);

    private final StagingLaneRepo laneRepo;
    private final CrossDockOrderRepo orderRepo;
    private final CrossDockLineRepo lineRepo;
    private final CrossDockTransferTaskRepo taskRepo;
    private final WarehouseRepo warehouseRepo;
    private final ProductRepo productRepo;
    private final WmsCoreService coreService;

    public CrossDockService(
            StagingLaneRepo laneRepo,
            CrossDockOrderRepo orderRepo,
            CrossDockLineRepo lineRepo,
            CrossDockTransferTaskRepo taskRepo,
            WarehouseRepo warehouseRepo,
            ProductRepo productRepo,
            WmsCoreService coreService) {
        this.laneRepo = laneRepo;
        this.orderRepo = orderRepo;
        this.lineRepo = lineRepo;
        this.taskRepo = taskRepo;
        this.warehouseRepo = warehouseRepo;
        this.productRepo = productRepo;
        this.coreService = coreService;
    }

    public List<StagingLaneEntity> listLanes(Long warehouseId) {
        if (warehouseId != null) {
            return laneRepo.findByWarehouseIdOrderByLaneCodeAsc(warehouseId);
        }
        return laneRepo.findAll();
    }

    @Transactional
    public StagingLaneEntity createStagingLane(CreateStagingLaneRequest req, String actor) {
        warehouseRepo.findById(req.warehouseId())
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found: " + req.warehouseId()));

        String normalizedCode = req.laneCode().trim().toUpperCase();
        if (laneRepo.existsByLaneCode(normalizedCode)) {
            throw new ConflictException("Staging lane already exists: " + normalizedCode);
        }

        StagingLaneEntity lane = new StagingLaneEntity();
        lane.setWarehouseId(req.warehouseId());
        lane.setLaneCode(normalizedCode);
        lane.setZoneCode(req.zoneCode().trim().toUpperCase());
        lane.setLaneType(req.laneType());
        lane.setStatus(StagingLaneStatus.AVAILABLE);
        lane.setMaxPalletCapacity(req.maxPalletCapacity());
        lane.setOccupiedPallets(0);
        lane.setMaxWeightKg(req.maxWeightKg());
        lane.setCurrentWeightKg(BigDecimal.ZERO);
        lane.setSupportsColdChain(Boolean.TRUE.equals(req.supportsColdChain()));
        lane.setLinkedInboundDoor(normalizeOptionalDoor(req.linkedInboundDoor()));
        lane.setLinkedOutboundDoor(normalizeOptionalDoor(req.linkedOutboundDoor()));
        lane.setUpdatedAt(LocalDateTime.now());
        laneRepo.save(lane);

        coreService.recordAudit(actor, "CD_LANE_CREATED", "StagingLane", String.valueOf(lane.getId()), normalizedCode);
        return lane;
    }

    @Transactional
    public StagingLaneEntity updateLaneStatus(Long laneId, UpdateLaneStatusRequest req, String actor) {
        StagingLaneEntity lane = laneRepo.findById(laneId)
                .orElseThrow(() -> new ResourceNotFoundException("Staging lane not found: " + laneId));

        if (req.status() == StagingLaneStatus.AVAILABLE && lane.getOccupiedPallets() > 0) {
            throw new ConflictException("Cannot mark lane AVAILABLE while pallets remain staged: " + lane.getOccupiedPallets());
        }
        lane.setStatus(req.status());
        lane.setUpdatedAt(LocalDateTime.now());
        laneRepo.save(lane);

        coreService.recordAudit(actor, "CD_LANE_STATUS", "StagingLane", String.valueOf(lane.getId()), req.status().name());
        return lane;
    }

    public List<CrossDockOrderEntity> listOrders(Long warehouseId) {
        if (warehouseId != null) {
            return orderRepo.findByWarehouseIdOrderByCreatedAtDesc(warehouseId);
        }
        return orderRepo.findAllByOrderByCreatedAtDesc();
    }

    public CrossDockOrderDetailResponse getOrderDetail(Long orderId) {
        CrossDockOrderEntity order = requireOrder(orderId);
        List<CrossDockLineEntity> lines = lineRepo.findByCrossDockOrderId(orderId);
        List<CrossDockTransferTaskEntity> tasks = taskRepo.findByCrossDockOrderIdOrderByCreatedAtAsc(orderId);
        return toDetailResponse(order, lines, tasks);
    }

    @Transactional
    public CrossDockOrderDetailResponse createOrder(CreateCrossDockOrderRequest req, String actor) {
        warehouseRepo.findById(req.warehouseId())
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found: " + req.warehouseId()));

        if (!req.targetDispatchAt().isAfter(req.expectedArrivalAt())) {
            throw new BadRequestException("Target dispatch time must be after expected arrival time");
        }

        CrossDockOrderEntity order = new CrossDockOrderEntity();
        order.setOrderCode("CD-" + ORDER_SEQ.incrementAndGet());
        order.setWarehouseId(req.warehouseId());
        order.setInboundReference(req.inboundReference().trim().toUpperCase());
        order.setOutboundReference(req.outboundReference().trim().toUpperCase());
        order.setInboundDoorCode(normalizeOptionalDoor(req.inboundDoorCode()));
        order.setOutboundDoorCode(normalizeOptionalDoor(req.outboundDoorCode()));
        order.setCarrierName(req.carrierName() != null ? req.carrierName().trim() : "Assigned 3PL Carrier");
        order.setPriority(req.priority() != null ? req.priority() : CrossDockPriority.STANDARD);
        order.setStatus(CrossDockOrderStatus.PLANNED);
        order.setExceptionCode(CrossDockExceptionCode.NONE);
        order.setExpectedArrivalAt(req.expectedArrivalAt());
        order.setTargetDispatchAt(req.targetDispatchAt());
        order.setNotes(req.notes());
        order.setCreatedBy(actor);
        order.setCreatedAt(LocalDateTime.now());
        orderRepo.save(order);

        int totalPallets = 0;
        BigDecimal totalWeight = BigDecimal.ZERO;
        List<CrossDockLineEntity> savedLines = new ArrayList<>();

        for (CrossDockLineInput input : req.lines()) {
            ProductEntity product = productRepo.findById(input.productId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + input.productId()));

            int pallets = input.palletCount() != null ? input.palletCount() : Math.max(1, (int) Math.ceil(input.expectedQty() / 24.0));
            BigDecimal unitWt = input.unitWeightKg() != null ? input.unitWeightKg() : BigDecimal.valueOf(2.5);

            CrossDockLineEntity line = new CrossDockLineEntity();
            line.setCrossDockOrderId(order.getId());
            line.setProductId(product.getId());
            line.setSku(product.getSku());
            line.setExpectedQty(input.expectedQty());
            line.setPalletCount(pallets);
            line.setUnitWeightKg(unitWt);
            line.setDestinationCustomerCode(input.destinationCustomerCode());
            line.setLotCode(input.lotCode());
            lineRepo.save(line);
            savedLines.add(line);

            totalPallets += pallets;
            totalWeight = totalWeight.add(unitWt.multiply(BigDecimal.valueOf(input.expectedQty())));
        }

        order.setTotalPallets(totalPallets);
        order.setTotalWeightKg(totalWeight);
        orderRepo.save(order);

        coreService.recordAudit(actor, "CD_ORDER_CREATED", "CrossDockOrder", String.valueOf(order.getId()), order.getOrderCode());
        return toDetailResponse(order, savedLines, List.of());
    }

    @Transactional
    public CrossDockOrderDetailResponse assignStagingLane(Long orderId, AssignStagingLaneRequest req, String actor) {
        CrossDockOrderEntity order = requireOrder(orderId);
        if (order.getStatus() == CrossDockOrderStatus.DISPATCHED || order.getStatus() == CrossDockOrderStatus.CANCELLED) {
            throw new ConflictException("Cannot assign staging lane for terminal cross-dock order: " + order.getStatus());
        }

        StagingLaneEntity lane = laneRepo.findById(req.stagingLaneId())
                .orElseThrow(() -> new ResourceNotFoundException("Staging lane not found: " + req.stagingLaneId()));

        if (!lane.getWarehouseId().equals(order.getWarehouseId())) {
            throw new BadRequestException("Staging lane belongs to a different warehouse");
        }
        if (lane.getStatus() == StagingLaneStatus.MAINTENANCE_LOCKED) {
            throw new ConflictException("Staging lane is locked for maintenance: " + lane.getLaneCode());
        }

        int projectedPallets = lane.getOccupiedPallets() + order.getTotalPallets();
        if (projectedPallets > lane.getMaxPalletCapacity()) {
            throw new ConflictException("Lane pallet capacity exceeded: " + projectedPallets + " > " + lane.getMaxPalletCapacity());
        }
        BigDecimal projectedWeight = lane.getCurrentWeightKg().add(order.getTotalWeightKg());
        if (projectedWeight.compareTo(lane.getMaxWeightKg()) > 0) {
            throw new ConflictException("Lane weight capacity exceeded: " + projectedWeight + " kg > " + lane.getMaxWeightKg() + " kg");
        }

        if (order.getPriority() == CrossDockPriority.PERISHABLE_PRIORITY && !Boolean.TRUE.equals(lane.getSupportsColdChain())) {
            throw new ConflictException("Perishable cross-dock order requires a cold-chain capable staging lane");
        }

        if (order.getStagingLaneId() != null && !order.getStagingLaneId().equals(lane.getId())) {
            releaseLaneAllocation(order);
        }

        lane.setOccupiedPallets(projectedPallets);
        lane.setCurrentWeightKg(projectedWeight);
        lane.setStatus(StagingLaneStatus.RESERVED);
        lane.setUpdatedAt(LocalDateTime.now());
        laneRepo.save(lane);

        order.setStagingLaneId(lane.getId());
        if (order.getStatus() == CrossDockOrderStatus.PLANNED) {
            order.setStatus(CrossDockOrderStatus.STAGING_ASSIGNED);
        }
        orderRepo.save(order);

        coreService.recordAudit(actor, "CD_LANE_ASSIGNED", "CrossDockOrder", String.valueOf(order.getId()), lane.getLaneCode());
        return getOrderDetail(orderId);
    }

    @Transactional
    public CrossDockOrderDetailResponse recordInboundScan(Long orderId, ReceiveLineScanRequest req, String actor) {
        CrossDockOrderEntity order = requireOrder(orderId);
        if (order.getStatus() == CrossDockOrderStatus.CANCELLED || order.getStatus() == CrossDockOrderStatus.DISPATCHED) {
            throw new ConflictException("Order is not open for inbound scanning: " + order.getStatus());
        }
        if (order.getStagingLaneId() == null) {
            throw new BadRequestException("Assign a staging lane before recording inbound cross-dock scans");
        }

        CrossDockLineEntity line = lineRepo.findById(req.lineId())
                .orElseThrow(() -> new ResourceNotFoundException("Cross-dock line not found: " + req.lineId()));
        if (!line.getCrossDockOrderId().equals(orderId)) {
            throw new BadRequestException("Line does not belong to cross-dock order: " + order.getOrderCode());
        }

        int damaged = req.damagedQty() != null ? req.damagedQty() : 0;
        int usableReceived = req.receivedQty() - damaged;
        if (usableReceived < 0) {
            throw new BadRequestException("Damaged quantity cannot exceed received quantity");
        }

        line.setReceivedQty(line.getReceivedQty() + req.receivedQty());
        line.setDamagedQty(line.getDamagedQty() + damaged);
        line.setAllocatedQty(line.getAllocatedQty() + usableReceived);
        lineRepo.save(line);

        StagingLaneEntity lane = laneRepo.findById(order.getStagingLaneId()).orElse(null);
        if (lane != null && lane.getStatus() == StagingLaneStatus.RESERVED) {
            lane.setStatus(StagingLaneStatus.OCCUPIED);
            lane.setUpdatedAt(LocalDateTime.now());
            laneRepo.save(lane);
        }

        CrossDockTransferTaskEntity task = new CrossDockTransferTaskEntity();
        task.setTaskCode("CDT-" + TASK_SEQ.incrementAndGet());
        task.setCrossDockOrderId(orderId);
        task.setLineId(line.getId());
        task.setFromDoorCode(order.getInboundDoorCode());
        task.setStagingLaneCode(lane != null ? lane.getLaneCode() : "STAGE-DIRECT");
        task.setToDoorCode(order.getOutboundDoorCode());
        task.setHandlingUnitLpn(req.handlingUnitLpn().trim().toUpperCase());
        task.setQuantity(usableReceived);
        task.setStatus(usableReceived > 0 ? CrossDockTaskStatus.STAGED : CrossDockTaskStatus.EXCEPTION_FLAGGED);
        task.setAssignedOperator(req.assignedOperator() != null ? req.assignedOperator() : actor);
        task.setStartedAt(LocalDateTime.now());
        task.setCompletedAt(LocalDateTime.now());
        taskRepo.save(task);

        if (order.getActualArrivalAt() == null) {
            order.setActualArrivalAt(LocalDateTime.now());
        }
        if (damaged > 0) {
            order.setExceptionCode(CrossDockExceptionCode.DAMAGED_ON_ARRIVAL);
        }

        List<CrossDockLineEntity> allLines = lineRepo.findByCrossDockOrderId(orderId);
        boolean allAllocated = allLines.stream().allMatch(l -> l.getAllocatedQty() >= l.getExpectedQty());
        order.setStatus(allAllocated ? CrossDockOrderStatus.ALLOCATED : CrossDockOrderStatus.RECEIVING_INBOUND);
        orderRepo.save(order);

        coreService.recordAudit(actor, "CD_INBOUND_SCANNED", "CrossDockOrder", String.valueOf(orderId),
                line.getSku() + " +" + req.receivedQty());
        return getOrderDetail(orderId);
    }

    @Transactional
    public CrossDockOrderDetailResponse loadOutboundLine(Long orderId, LoadOutboundLineRequest req, String actor) {
        CrossDockOrderEntity order = requireOrder(orderId);
        if (order.getStatus() == CrossDockOrderStatus.ON_HOLD || order.getStatus() == CrossDockOrderStatus.CANCELLED) {
            throw new ConflictException("Cannot load outbound freight while order is " + order.getStatus());
        }

        CrossDockLineEntity line = lineRepo.findById(req.lineId())
                .orElseThrow(() -> new ResourceNotFoundException("Cross-dock line not found: " + req.lineId()));
        if (!line.getCrossDockOrderId().equals(orderId)) {
            throw new BadRequestException("Line does not belong to order: " + order.getOrderCode());
        }

        int newLoaded = line.getLoadedQty() + req.loadedQty();
        if (newLoaded > line.getAllocatedQty()) {
            throw new ConflictException("Cannot load more units (" + newLoaded + ") than allocated (" + line.getAllocatedQty() + ")");
        }

        line.setLoadedQty(newLoaded);
        lineRepo.save(line);

        List<CrossDockTransferTaskEntity> tasks = taskRepo.findByCrossDockOrderIdOrderByCreatedAtAsc(orderId);
        for (CrossDockTransferTaskEntity task : tasks) {
            if (task.getLineId().equals(line.getId()) && task.getStatus() == CrossDockTaskStatus.STAGED) {
                task.setStatus(CrossDockTaskStatus.VERIFIED);
                task.setCompletedAt(LocalDateTime.now());
                taskRepo.save(task);
            }
        }

        order.setStatus(CrossDockOrderStatus.LOADING_OUTBOUND);
        orderRepo.save(order);

        coreService.recordAudit(actor, "CD_OUTBOUND_LOADED", "CrossDockOrder", String.valueOf(orderId),
                line.getSku() + " loaded=" + newLoaded);
        return getOrderDetail(orderId);
    }

    @Transactional
    public CrossDockOrderDetailResponse dispatchOrder(Long orderId, String actor) {
        CrossDockOrderEntity order = requireOrder(orderId);
        if (order.getStatus() == CrossDockOrderStatus.DISPATCHED) {
            throw new ConflictException("Cross-dock order already dispatched");
        }
        if (order.getStatus() == CrossDockOrderStatus.CANCELLED || order.getStatus() == CrossDockOrderStatus.ON_HOLD) {
            throw new ConflictException("Cannot dispatch order in status: " + order.getStatus());
        }

        List<CrossDockLineEntity> lines = lineRepo.findByCrossDockOrderId(orderId);
        int totalLoaded = lines.stream().mapToInt(CrossDockLineEntity::getLoadedQty).sum();
        if (totalLoaded <= 0) {
            throw new BadRequestException("At least one unit must be loaded outbound before dispatch");
        }

        boolean fullyLoaded = lines.stream().allMatch(l -> l.getLoadedQty() >= l.getExpectedQty());
        order.setStatus(fullyLoaded ? CrossDockOrderStatus.DISPATCHED : CrossDockOrderStatus.PARTIALLY_COMPLETED);
        order.setDispatchedAt(LocalDateTime.now());
        orderRepo.save(order);

        releaseLaneAllocation(order);

        coreService.recordAudit(actor, "CD_ORDER_DISPATCHED", "CrossDockOrder", String.valueOf(orderId), order.getOrderCode());
        return getOrderDetail(orderId);
    }

    @Transactional
    public CrossDockOrderDetailResponse flagException(Long orderId, FlagCrossDockExceptionRequest req, String actor) {
        CrossDockOrderEntity order = requireOrder(orderId);
        order.setExceptionCode(req.exceptionCode());
        order.setStatus(CrossDockOrderStatus.ON_HOLD);
        order.setNotes(req.reason());
        orderRepo.save(order);

        coreService.recordAudit(actor, "CD_EXCEPTION_FLAGGED", "CrossDockOrder", String.valueOf(orderId), req.exceptionCode().name());
        return getOrderDetail(orderId);
    }

    public CrossDockSummaryMetrics getSummaryMetrics() {
        List<CrossDockOrderEntity> orders = orderRepo.findAll();
        List<StagingLaneEntity> lanes = laneRepo.findAll();
        List<CrossDockTransferTaskEntity> pendingTasks = taskRepo.findByStatus(CrossDockTaskStatus.QUEUED);

        long total = orders.size();
        long dispatched = orders.stream()
                .filter(o -> o.getStatus() == CrossDockOrderStatus.DISPATCHED || o.getStatus() == CrossDockOrderStatus.PARTIALLY_COMPLETED)
                .count();
        long onHold = orders.stream().filter(o -> o.getStatus() == CrossDockOrderStatus.ON_HOLD).count();
        long active = orders.stream()
                .filter(o -> o.getStatus() != CrossDockOrderStatus.DISPATCHED && o.getStatus() != CrossDockOrderStatus.CANCELLED)
                .count();

        long availableLanes = lanes.stream().filter(l -> l.getStatus() == StagingLaneStatus.AVAILABLE).count();
        long occupiedLanes = lanes.stream()
                .filter(l -> l.getStatus() == StagingLaneStatus.OCCUPIED || l.getStatus() == StagingLaneStatus.RESERVED)
                .count();

        List<CrossDockOrderEntity> completedWithTimes = orders.stream()
                .filter(o -> o.getActualArrivalAt() != null && o.getDispatchedAt() != null)
                .toList();

        double avgMinutes = completedWithTimes.isEmpty() ? 0.0 : completedWithTimes.stream()
                .mapToLong(o -> Math.max(1L, Duration.between(o.getActualArrivalAt(), o.getDispatchedAt()).toMinutes()))
                .average()
                .orElse(0.0);

        long onTimeCount = completedWithTimes.stream()
                .filter(o -> !o.getDispatchedAt().isAfter(o.getTargetDispatchAt()))
                .count();
        double slaCompliance = completedWithTimes.isEmpty() ? 100.0 : (onTimeCount * 100.0) / completedWithTimes.size();

        return new CrossDockSummaryMetrics(
                total,
                active,
                dispatched,
                onHold,
                availableLanes,
                occupiedLanes,
                Math.round(avgMinutes * 10.0) / 10.0,
                Math.round(slaCompliance * 10.0) / 10.0,
                pendingTasks.size()
        );
    }

    private void releaseLaneAllocation(CrossDockOrderEntity order) {
        if (order.getStagingLaneId() == null) {
            return;
        }
        laneRepo.findById(order.getStagingLaneId()).ifPresent(lane -> {
            int remainingPallets = Math.max(0, lane.getOccupiedPallets() - order.getTotalPallets());
            BigDecimal remainingWeight = lane.getCurrentWeightKg().subtract(order.getTotalWeightKg());
            if (remainingWeight.compareTo(BigDecimal.ZERO) < 0) {
                remainingWeight = BigDecimal.ZERO;
            }
            lane.setOccupiedPallets(remainingPallets);
            lane.setCurrentWeightKg(remainingWeight);
            if (remainingPallets == 0 && lane.getStatus() != StagingLaneStatus.MAINTENANCE_LOCKED) {
                lane.setStatus(StagingLaneStatus.AVAILABLE);
            }
            lane.setUpdatedAt(LocalDateTime.now());
            laneRepo.save(lane);
        });
    }

    private CrossDockOrderEntity requireOrder(Long orderId) {
        return orderRepo.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Cross-dock order not found: " + orderId));
    }

    private String normalizeOptionalDoor(String door) {
        if (door == null || door.isBlank()) {
            return null;
        }
        return door.trim().toUpperCase();
    }

    private CrossDockOrderDetailResponse toDetailResponse(
            CrossDockOrderEntity order,
            List<CrossDockLineEntity> lines,
            List<CrossDockTransferTaskEntity> tasks) {
        int expected = lines.stream().mapToInt(CrossDockLineEntity::getExpectedQty).sum();
        int loaded = lines.stream().mapToInt(CrossDockLineEntity::getLoadedQty).sum();
        double pct = expected == 0 ? 0.0 : Math.min(100.0, Math.round((loaded * 1000.0) / expected) / 10.0);

        return new CrossDockOrderDetailResponse(
                order.getId(),
                order.getOrderCode(),
                order.getWarehouseId(),
                order.getInboundReference(),
                order.getOutboundReference(),
                order.getInboundDoorCode(),
                order.getOutboundDoorCode(),
                order.getStagingLaneId(),
                order.getCarrierName(),
                order.getPriority(),
                order.getStatus(),
                order.getExceptionCode(),
                order.getExpectedArrivalAt(),
                order.getTargetDispatchAt(),
                order.getActualArrivalAt(),
                order.getDispatchedAt(),
                order.getTotalPallets(),
                order.getTotalWeightKg(),
                pct,
                lines,
                tasks
        );
    }
}
