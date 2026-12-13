package com.wms.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Entities supporting batch/lot genealogy, serialized inventory units,
 * and product recall impact traceability across warehouses.
 */
public class BatchLotAndSerialEntities {

    @Entity(name = "LotTraceabilityRecord")
    @Table(name = "lot_traceability_records")
    public static class LotTraceabilityEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "lot_number", nullable = false, unique = true, length = 80)
        private String lotNumber;

        @Column(name = "warehouse_id", nullable = false)
        private Long warehouseId;

        @Column(name = "product_id", nullable = false)
        private Long productId;

        @Column(name = "supplier_id")
        private Long supplierId;

        @Column(name = "manufactured_date")
        private LocalDate manufacturedDate;

        @Column(name = "expiry_date")
        private LocalDate expiryDate;

        @Column(name = "received_qty", nullable = false)
        private Integer receivedQty;

        @Column(name = "remaining_qty", nullable = false)
        private Integer remainingQty;

        @Column(name = "status", nullable = false, length = 30)
        private String status = "ACTIVE";

        @Column(name = "created_at", nullable = false)
        private LocalDateTime createdAt = LocalDateTime.now();

        public Long getId() { return id; }
        public String getLotNumber() { return lotNumber; }
        public void setLotNumber(String lotNumber) { this.lotNumber = lotNumber; }
        public Long getWarehouseId() { return warehouseId; }
        public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }
        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        public Long getSupplierId() { return supplierId; }
        public void setSupplierId(Long supplierId) { this.supplierId = supplierId; }
        public LocalDate getManufacturedDate() { return manufacturedDate; }
        public void setManufacturedDate(LocalDate manufacturedDate) { this.manufacturedDate = manufacturedDate; }
        public LocalDate getExpiryDate() { return expiryDate; }
        public void setExpiryDate(LocalDate expiryDate) { this.expiryDate = expiryDate; }
        public Integer getReceivedQty() { return receivedQty; }
        public void setReceivedQty(Integer receivedQty) { this.receivedQty = receivedQty; }
        public Integer getRemainingQty() { return remainingQty; }
        public void setRemainingQty(Integer remainingQty) { this.remainingQty = remainingQty; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }

    @Entity(name = "SerialNumberUnit")
    @Table(name = "serial_number_units")
    public static class SerialNumberUnitEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "serial_number", nullable = false, unique = true, length = 100)
        private String serialNumber;

        @Column(name = "lot_number", nullable = false, length = 80)
        private String lotNumber;

        @Column(name = "warehouse_id", nullable = false)
        private Long warehouseId;

        @Column(name = "product_id", nullable = false)
        private Long productId;

        @Column(name = "state", nullable = false, length = 30)
        private String state = "IN_STOCK";

        @Column(name = "assigned_order_id")
        private Long assignedOrderId;

        @Column(name = "updated_at", nullable = false)
        private LocalDateTime updatedAt = LocalDateTime.now();

        public Long getId() { return id; }
        public String getSerialNumber() { return serialNumber; }
        public void setSerialNumber(String serialNumber) { this.serialNumber = serialNumber; }
        public String getLotNumber() { return lotNumber; }
        public void setLotNumber(String lotNumber) { this.lotNumber = lotNumber; }
        public Long getWarehouseId() { return warehouseId; }
        public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }
        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        public String getState() { return state; }
        public void setState(String state) { this.state = state; }
        public Long getAssignedOrderId() { return assignedOrderId; }
        public void setAssignedOrderId(Long assignedOrderId) { this.assignedOrderId = assignedOrderId; }
        public LocalDateTime getUpdatedAt() { return updatedAt; }
        public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    }

    @Entity(name = "RecallNotice")
    @Table(name = "recall_notices")
    public static class RecallNoticeEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "recall_code", nullable = false, unique = true, length = 60)
        private String recallCode;

        @Column(name = "lot_number", nullable = false, length = 80)
        private String lotNumber;

        @Column(name = "product_id", nullable = false)
        private Long productId;

        @Column(name = "severity", nullable = false, length = 30)
        private String severity = "HIGH";

        @Column(name = "reason", nullable = false, length = 300)
        private String reason;

        @Column(name = "affected_units", nullable = false)
        private Integer affectedUnits = 0;

        @Column(name = "status", nullable = false, length = 30)
        private String status = "OPEN";

        @Column(name = "issued_by", length = 150)
        private String issuedBy;

        @Column(name = "issued_at", nullable = false)
        private LocalDateTime issuedAt = LocalDateTime.now();

        public Long getId() { return id; }
        public String getRecallCode() { return recallCode; }
        public void setRecallCode(String recallCode) { this.recallCode = recallCode; }
        public String getLotNumber() { return lotNumber; }
        public void setLotNumber(String lotNumber) { this.lotNumber = lotNumber; }
        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        public String getSeverity() { return severity; }
        public void setSeverity(String severity) { this.severity = severity; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
        public Integer getAffectedUnits() { return affectedUnits; }
        public void setAffectedUnits(Integer affectedUnits) { this.affectedUnits = affectedUnits; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getIssuedBy() { return issuedBy; }
        public void setIssuedBy(String issuedBy) { this.issuedBy = issuedBy; }
        public LocalDateTime getIssuedAt() { return issuedAt; }
        public void setIssuedAt(LocalDateTime issuedAt) { this.issuedAt = issuedAt; }
    }
}
