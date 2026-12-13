package com.wms.entity;

import com.wms.enums.CrossDockEnums.*;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * JPA entities for cross-dock staging lanes, flow-through orders, allocation lines,
 * and floor transfer tasks between inbound receiving doors and outbound shipping doors.
 */
public class CrossDockEntities {

    @Entity(name = "CrossDockStagingLane")
    @Table(name = "cd_staging_lanes")
    public static class StagingLaneEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "warehouse_id", nullable = false)
        private Long warehouseId;

        @Column(name = "lane_code", nullable = false, unique = true, length = 40)
        private String laneCode;

        @Column(name = "zone_code", nullable = false, length = 30)
        private String zoneCode;

        @Enumerated(EnumType.STRING)
        @Column(name = "lane_type", nullable = false, length = 40)
        private StagingLaneType laneType = StagingLaneType.FLOW_THROUGH_DIRECT;

        @Enumerated(EnumType.STRING)
        @Column(nullable = false, length = 30)
        private StagingLaneStatus status = StagingLaneStatus.AVAILABLE;

        @Column(name = "max_pallet_capacity", nullable = false)
        private Integer maxPalletCapacity = 20;

        @Column(name = "occupied_pallets", nullable = false)
        private Integer occupiedPallets = 0;

        @Column(name = "max_weight_kg", precision = 12, scale = 2, nullable = false)
        private BigDecimal maxWeightKg = BigDecimal.valueOf(24000);

        @Column(name = "current_weight_kg", precision = 12, scale = 2, nullable = false)
        private BigDecimal currentWeightKg = BigDecimal.ZERO;

        @Column(name = "supports_cold_chain", nullable = false)
        private Boolean supportsColdChain = false;

        @Column(name = "linked_inbound_door", length = 40)
        private String linkedInboundDoor;

        @Column(name = "linked_outbound_door", length = 40)
        private String linkedOutboundDoor;

        @Column(name = "updated_at", nullable = false)
        private LocalDateTime updatedAt = LocalDateTime.now();

        public Long getId() { return id; }
        public Long getWarehouseId() { return warehouseId; }
        public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }
        public String getLaneCode() { return laneCode; }
        public void setLaneCode(String laneCode) { this.laneCode = laneCode; }
        public String getZoneCode() { return zoneCode; }
        public void setZoneCode(String zoneCode) { this.zoneCode = zoneCode; }
        public StagingLaneType getLaneType() { return laneType; }
        public void setLaneType(StagingLaneType laneType) { this.laneType = laneType; }
        public StagingLaneStatus getStatus() { return status; }
        public void setStatus(StagingLaneStatus status) { this.status = status; }
        public Integer getMaxPalletCapacity() { return maxPalletCapacity; }
        public void setMaxPalletCapacity(Integer maxPalletCapacity) { this.maxPalletCapacity = maxPalletCapacity; }
        public Integer getOccupiedPallets() { return occupiedPallets; }
        public void setOccupiedPallets(Integer occupiedPallets) { this.occupiedPallets = occupiedPallets; }
        public BigDecimal getMaxWeightKg() { return maxWeightKg; }
        public void setMaxWeightKg(BigDecimal maxWeightKg) { this.maxWeightKg = maxWeightKg; }
        public BigDecimal getCurrentWeightKg() { return currentWeightKg; }
        public void setCurrentWeightKg(BigDecimal currentWeightKg) { this.currentWeightKg = currentWeightKg; }
        public Boolean getSupportsColdChain() { return supportsColdChain; }
        public void setSupportsColdChain(Boolean supportsColdChain) { this.supportsColdChain = supportsColdChain; }
        public String getLinkedInboundDoor() { return linkedInboundDoor; }
        public void setLinkedInboundDoor(String linkedInboundDoor) { this.linkedInboundDoor = linkedInboundDoor; }
        public String getLinkedOutboundDoor() { return linkedOutboundDoor; }
        public void setLinkedOutboundDoor(String linkedOutboundDoor) { this.linkedOutboundDoor = linkedOutboundDoor; }
        public LocalDateTime getUpdatedAt() { return updatedAt; }
        public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    }

    @Entity(name = "CrossDockOrder")
    @Table(name = "cd_orders")
    public static class CrossDockOrderEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "order_code", nullable = false, unique = true, length = 60)
        private String orderCode;

        @Column(name = "warehouse_id", nullable = false)
        private Long warehouseId;

        @Column(name = "inbound_reference", nullable = false, length = 80)
        private String inboundReference;

        @Column(name = "outbound_reference", nullable = false, length = 80)
        private String outboundReference;

        @Column(name = "inbound_door_code", length = 40)
        private String inboundDoorCode;

        @Column(name = "outbound_door_code", length = 40)
        private String outboundDoorCode;

        @Column(name = "staging_lane_id")
        private Long stagingLaneId;

        @Column(name = "carrier_name", length = 120)
        private String carrierName;

        @Enumerated(EnumType.STRING)
        @Column(nullable = false, length = 30)
        private CrossDockPriority priority = CrossDockPriority.STANDARD;

        @Enumerated(EnumType.STRING)
        @Column(nullable = false, length = 30)
        private CrossDockOrderStatus status = CrossDockOrderStatus.PLANNED;

        @Enumerated(EnumType.STRING)
        @Column(name = "exception_code", nullable = false, length = 40)
        private CrossDockExceptionCode exceptionCode = CrossDockExceptionCode.NONE;

        @Column(name = "expected_arrival_at", nullable = false)
        private LocalDateTime expectedArrivalAt;

        @Column(name = "target_dispatch_at", nullable = false)
        private LocalDateTime targetDispatchAt;

        @Column(name = "actual_arrival_at")
        private LocalDateTime actualArrivalAt;

        @Column(name = "dispatched_at")
        private LocalDateTime dispatchedAt;

        @Column(name = "total_pallets", nullable = false)
        private Integer totalPallets = 0;

        @Column(name = "total_weight_kg", precision = 12, scale = 2, nullable = false)
        private BigDecimal totalWeightKg = BigDecimal.ZERO;

        @Column(name = "notes", length = 500)
        private String notes;

        @Column(name = "created_by", length = 150)
        private String createdBy;

        @Column(name = "created_at", nullable = false)
        private LocalDateTime createdAt = LocalDateTime.now();

        public Long getId() { return id; }
        public String getOrderCode() { return orderCode; }
        public void setOrderCode(String orderCode) { this.orderCode = orderCode; }
        public Long getWarehouseId() { return warehouseId; }
        public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }
        public String getInboundReference() { return inboundReference; }
        public void setInboundReference(String inboundReference) { this.inboundReference = inboundReference; }
        public String getOutboundReference() { return outboundReference; }
        public void setOutboundReference(String outboundReference) { this.outboundReference = outboundReference; }
        public String getInboundDoorCode() { return inboundDoorCode; }
        public void setInboundDoorCode(String inboundDoorCode) { this.inboundDoorCode = inboundDoorCode; }
        public String getOutboundDoorCode() { return outboundDoorCode; }
        public void setOutboundDoorCode(String outboundDoorCode) { this.outboundDoorCode = outboundDoorCode; }
        public Long getStagingLaneId() { return stagingLaneId; }
        public void setStagingLaneId(Long stagingLaneId) { this.stagingLaneId = stagingLaneId; }
        public String getCarrierName() { return carrierName; }
        public void setCarrierName(String carrierName) { this.carrierName = carrierName; }
        public CrossDockPriority getPriority() { return priority; }
        public void setPriority(CrossDockPriority priority) { this.priority = priority; }
        public CrossDockOrderStatus getStatus() { return status; }
        public void setStatus(CrossDockOrderStatus status) { this.status = status; }
        public CrossDockExceptionCode getExceptionCode() { return exceptionCode; }
        public void setExceptionCode(CrossDockExceptionCode exceptionCode) { this.exceptionCode = exceptionCode; }
        public LocalDateTime getExpectedArrivalAt() { return expectedArrivalAt; }
        public void setExpectedArrivalAt(LocalDateTime expectedArrivalAt) { this.expectedArrivalAt = expectedArrivalAt; }
        public LocalDateTime getTargetDispatchAt() { return targetDispatchAt; }
        public void setTargetDispatchAt(LocalDateTime targetDispatchAt) { this.targetDispatchAt = targetDispatchAt; }
        public LocalDateTime getActualArrivalAt() { return actualArrivalAt; }
        public void setActualArrivalAt(LocalDateTime actualArrivalAt) { this.actualArrivalAt = actualArrivalAt; }
        public LocalDateTime getDispatchedAt() { return dispatchedAt; }
        public void setDispatchedAt(LocalDateTime dispatchedAt) { this.dispatchedAt = dispatchedAt; }
        public Integer getTotalPallets() { return totalPallets; }
        public void setTotalPallets(Integer totalPallets) { this.totalPallets = totalPallets; }
        public BigDecimal getTotalWeightKg() { return totalWeightKg; }
        public void setTotalWeightKg(BigDecimal totalWeightKg) { this.totalWeightKg = totalWeightKg; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
        public String getCreatedBy() { return createdBy; }
        public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }

    @Entity(name = "CrossDockLine")
    @Table(name = "cd_order_lines")
    public static class CrossDockLineEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "cross_dock_order_id", nullable = false)
        private Long crossDockOrderId;

        @Column(name = "product_id", nullable = false)
        private Long productId;

        @Column(name = "sku", nullable = false, length = 80)
        private String sku;

        @Column(name = "expected_qty", nullable = false)
        private Integer expectedQty;

        @Column(name = "received_qty", nullable = false)
        private Integer receivedQty = 0;

        @Column(name = "allocated_qty", nullable = false)
        private Integer allocatedQty = 0;

        @Column(name = "loaded_qty", nullable = false)
        private Integer loadedQty = 0;

        @Column(name = "damaged_qty", nullable = false)
        private Integer damagedQty = 0;

        @Column(name = "pallet_count", nullable = false)
        private Integer palletCount = 1;

        @Column(name = "unit_weight_kg", precision = 10, scale = 3, nullable = false)
        private BigDecimal unitWeightKg = BigDecimal.ONE;

        @Column(name = "destination_customer_code", length = 80)
        private String destinationCustomerCode;

        @Column(name = "lot_code", length = 80)
        private String lotCode;

        public Long getId() { return id; }
        public Long getCrossDockOrderId() { return crossDockOrderId; }
        public void setCrossDockOrderId(Long crossDockOrderId) { this.crossDockOrderId = crossDockOrderId; }
        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        public String getSku() { return sku; }
        public void setSku(String sku) { this.sku = sku; }
        public Integer getExpectedQty() { return expectedQty; }
        public void setExpectedQty(Integer expectedQty) { this.expectedQty = expectedQty; }
        public Integer getReceivedQty() { return receivedQty; }
        public void setReceivedQty(Integer receivedQty) { this.receivedQty = receivedQty; }
        public Integer getAllocatedQty() { return allocatedQty; }
        public void setAllocatedQty(Integer allocatedQty) { this.allocatedQty = allocatedQty; }
        public Integer getLoadedQty() { return loadedQty; }
        public void setLoadedQty(Integer loadedQty) { this.loadedQty = loadedQty; }
        public Integer getDamagedQty() { return damagedQty; }
        public void setDamagedQty(Integer damagedQty) { this.damagedQty = damagedQty; }
        public Integer getPalletCount() { return palletCount; }
        public void setPalletCount(Integer palletCount) { this.palletCount = palletCount; }
        public BigDecimal getUnitWeightKg() { return unitWeightKg; }
        public void setUnitWeightKg(BigDecimal unitWeightKg) { this.unitWeightKg = unitWeightKg; }
        public String getDestinationCustomerCode() { return destinationCustomerCode; }
        public void setDestinationCustomerCode(String destinationCustomerCode) { this.destinationCustomerCode = destinationCustomerCode; }
        public String getLotCode() { return lotCode; }
        public void setLotCode(String lotCode) { this.lotCode = lotCode; }
    }

    @Entity(name = "CrossDockTransferTask")
    @Table(name = "cd_transfer_tasks")
    public static class CrossDockTransferTaskEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "task_code", nullable = false, unique = true, length = 60)
        private String taskCode;

        @Column(name = "cross_dock_order_id", nullable = false)
        private Long crossDockOrderId;

        @Column(name = "line_id", nullable = false)
        private Long lineId;

        @Column(name = "from_door_code", length = 40)
        private String fromDoorCode;

        @Column(name = "staging_lane_code", length = 40)
        private String stagingLaneCode;

        @Column(name = "to_door_code", length = 40)
        private String toDoorCode;

        @Column(name = "handling_unit_lpn", nullable = false, length = 80)
        private String handlingUnitLpn;

        @Column(name = "quantity", nullable = false)
        private Integer quantity;

        @Enumerated(EnumType.STRING)
        @Column(nullable = false, length = 30)
        private CrossDockTaskStatus status = CrossDockTaskStatus.QUEUED;

        @Column(name = "assigned_operator", length = 120)
        private String assignedOperator;

        @Column(name = "started_at")
        private LocalDateTime startedAt;

        @Column(name = "completed_at")
        private LocalDateTime completedAt;

        @Column(name = "created_at", nullable = false)
        private LocalDateTime createdAt = LocalDateTime.now();

        public Long getId() { return id; }
        public String getTaskCode() { return taskCode; }
        public void setTaskCode(String taskCode) { this.taskCode = taskCode; }
        public Long getCrossDockOrderId() { return crossDockOrderId; }
        public void setCrossDockOrderId(Long crossDockOrderId) { this.crossDockOrderId = crossDockOrderId; }
        public Long getLineId() { return lineId; }
        public void setLineId(Long lineId) { this.lineId = lineId; }
        public String getFromDoorCode() { return fromDoorCode; }
        public void setFromDoorCode(String fromDoorCode) { this.fromDoorCode = fromDoorCode; }
        public String getStagingLaneCode() { return stagingLaneCode; }
        public void setStagingLaneCode(String stagingLaneCode) { this.stagingLaneCode = stagingLaneCode; }
        public String getToDoorCode() { return toDoorCode; }
        public void setToDoorCode(String toDoorCode) { this.toDoorCode = toDoorCode; }
        public String getHandlingUnitLpn() { return handlingUnitLpn; }
        public void setHandlingUnitLpn(String handlingUnitLpn) { this.handlingUnitLpn = handlingUnitLpn; }
        public Integer getQuantity() { return quantity; }
        public void setQuantity(Integer quantity) { this.quantity = quantity; }
        public CrossDockTaskStatus getStatus() { return status; }
        public void setStatus(CrossDockTaskStatus status) { this.status = status; }
        public String getAssignedOperator() { return assignedOperator; }
        public void setAssignedOperator(String assignedOperator) { this.assignedOperator = assignedOperator; }
        public LocalDateTime getStartedAt() { return startedAt; }
        public void setStartedAt(LocalDateTime startedAt) { this.startedAt = startedAt; }
        public LocalDateTime getCompletedAt() { return completedAt; }
        public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }
}
