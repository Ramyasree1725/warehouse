package com.wms.entity;

import com.wms.enums.PutawayStatus;
import com.wms.enums.WaveStatus;
import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Entities supporting batch wave picking across sales orders and directed bin putaway.
 */
public class WaveFulfillmentEntities {

    @Entity(name = "PickWave")
    @Table(name = "pick_waves")
    public static class PickWaveEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "wave_code", nullable = false, unique = true, length = 60)
        private String waveCode;

        @Column(name = "warehouse_id", nullable = false)
        private Long warehouseId;

        @Enumerated(EnumType.STRING)
        @Column(nullable = false, length = 30)
        private WaveStatus status = WaveStatus.DRAFT;

        @Column(name = "priority_level", nullable = false, length = 20)
        private String priorityLevel = "NORMAL";

        @Column(name = "assigned_picker", length = 150)
        private String assignedPicker;

        @Column(name = "total_orders", nullable = false)
        private Integer totalOrders = 0;

        @Column(name = "total_units", nullable = false)
        private Integer totalUnits = 0;

        @Column(name = "picked_units", nullable = false)
        private Integer pickedUnits = 0;

        @Column(name = "created_by", length = 150)
        private String createdBy;

        @Column(name = "created_at", nullable = false)
        private LocalDateTime createdAt = LocalDateTime.now();

        @Column(name = "released_at")
        private LocalDateTime releasedAt;

        @Column(name = "completed_at")
        private LocalDateTime completedAt;

        public Long getId() { return id; }
        public String getWaveCode() { return waveCode; }
        public void setWaveCode(String waveCode) { this.waveCode = waveCode; }
        public Long getWarehouseId() { return warehouseId; }
        public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }
        public WaveStatus getStatus() { return status; }
        public void setStatus(WaveStatus status) { this.status = status; }
        public String getPriorityLevel() { return priorityLevel; }
        public void setPriorityLevel(String priorityLevel) { this.priorityLevel = priorityLevel; }
        public String getAssignedPicker() { return assignedPicker; }
        public void setAssignedPicker(String assignedPicker) { this.assignedPicker = assignedPicker; }
        public Integer getTotalOrders() { return totalOrders; }
        public void setTotalOrders(Integer totalOrders) { this.totalOrders = totalOrders; }
        public Integer getTotalUnits() { return totalUnits; }
        public void setTotalUnits(Integer totalUnits) { this.totalUnits = totalUnits; }
        public Integer getPickedUnits() { return pickedUnits; }
        public void setPickedUnits(Integer pickedUnits) { this.pickedUnits = pickedUnits; }
        public String getCreatedBy() { return createdBy; }
        public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
        public LocalDateTime getReleasedAt() { return releasedAt; }
        public void setReleasedAt(LocalDateTime releasedAt) { this.releasedAt = releasedAt; }
        public LocalDateTime getCompletedAt() { return completedAt; }
        public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
    }

    @Entity(name = "PickWaveLine")
    @Table(name = "pick_wave_lines")
    public static class PickWaveLineEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "wave_id", nullable = false)
        private Long waveId;

        @Column(name = "sales_order_id", nullable = false)
        private Long salesOrderId;

        @Column(name = "product_id", nullable = false)
        private Long productId;

        @Column(name = "sku", nullable = false, length = 60)
        private String sku;

        @Column(name = "bin_code", length = 80)
        private String binCode;

        @Column(name = "requested_qty", nullable = false)
        private Integer requestedQty;

        @Column(name = "picked_qty", nullable = false)
        private Integer pickedQty = 0;

        @Column(name = "completed", nullable = false)
        private Boolean completed = false;

        public Long getId() { return id; }
        public Long getWaveId() { return waveId; }
        public void setWaveId(Long waveId) { this.waveId = waveId; }
        public Long getSalesOrderId() { return salesOrderId; }
        public void setSalesOrderId(Long salesOrderId) { this.salesOrderId = salesOrderId; }
        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        public String getSku() { return sku; }
        public void setSku(String sku) { this.sku = sku; }
        public String getBinCode() { return binCode; }
        public void setBinCode(String binCode) { this.binCode = binCode; }
        public Integer getRequestedQty() { return requestedQty; }
        public void setRequestedQty(Integer requestedQty) { this.requestedQty = requestedQty; }
        public Integer getPickedQty() { return pickedQty; }
        public void setPickedQty(Integer pickedQty) { this.pickedQty = pickedQty; }
        public Boolean getCompleted() { return completed; }
        public void setCompleted(Boolean completed) { this.completed = completed; }
    }

    @Entity(name = "PutawayTask")
    @Table(name = "putaway_tasks")
    public static class PutawayTaskEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "task_code", nullable = false, unique = true, length = 60)
        private String taskCode;

        @Column(name = "warehouse_id", nullable = false)
        private Long warehouseId;

        @Column(name = "product_id", nullable = false)
        private Long productId;

        @Column(name = "target_bin_id")
        private Long targetBinId;

        @Column(name = "target_bin_code", length = 80)
        private String targetBinCode;

        @Column(name = "quantity", nullable = false)
        private Integer quantity;

        @Column(name = "source_reference", length = 80)
        private String sourceReference;

        @Enumerated(EnumType.STRING)
        @Column(nullable = false, length = 30)
        private PutawayStatus status = PutawayStatus.PENDING;

        @Column(name = "assigned_to", length = 150)
        private String assignedTo;

        @Column(name = "created_at", nullable = false)
        private LocalDateTime createdAt = LocalDateTime.now();

        @Column(name = "completed_at")
        private LocalDateTime completedAt;

        public Long getId() { return id; }
        public String getTaskCode() { return taskCode; }
        public void setTaskCode(String taskCode) { this.taskCode = taskCode; }
        public Long getWarehouseId() { return warehouseId; }
        public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }
        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        public Long getTargetBinId() { return targetBinId; }
        public void setTargetBinId(Long targetBinId) { this.targetBinId = targetBinId; }
        public String getTargetBinCode() { return targetBinCode; }
        public void setTargetBinCode(String targetBinCode) { this.targetBinCode = targetBinCode; }
        public Integer getQuantity() { return quantity; }
        public void setQuantity(Integer quantity) { this.quantity = quantity; }
        public String getSourceReference() { return sourceReference; }
        public void setSourceReference(String sourceReference) { this.sourceReference = sourceReference; }
        public PutawayStatus getStatus() { return status; }
        public void setStatus(PutawayStatus status) { this.status = status; }
        public String getAssignedTo() { return assignedTo; }
        public void setAssignedTo(String assignedTo) { this.assignedTo = assignedTo; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
        public LocalDateTime getCompletedAt() { return completedAt; }
        public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
    }
}
