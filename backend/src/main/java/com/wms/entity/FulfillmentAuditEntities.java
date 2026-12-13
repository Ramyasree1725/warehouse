package com.wms.entity;

import com.wms.enums.ReturnType;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class FulfillmentAuditEntities {

    @Entity(name = "StockReservation")
    @Table(name = "stock_reservations")
    public static class StockReservationEntity {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;
        private Long salesOrderId;
        private Long warehouseId;
        private Long productId;
        private Integer reservedQty;
        private Boolean released = false;

        public Long getId() { return id; }
        public Long getSalesOrderId() { return salesOrderId; }
        public void setSalesOrderId(Long salesOrderId) { this.salesOrderId = salesOrderId; }
        public Long getWarehouseId() { return warehouseId; }
        public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }
        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        public Integer getReservedQty() { return reservedQty; }
        public void setReservedQty(Integer reservedQty) { this.reservedQty = reservedQty; }
        public Boolean getReleased() { return released; }
        public void setReleased(Boolean released) { this.released = released; }
    }

    @Entity(name = "PickingTask")
    @Table(name = "picking_tasks")
    public static class PickingTaskEntity {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;
        private Long salesOrderId;
        private String assignedStaff;
        private String status = "PENDING";
        private String notes;

        public Long getId() { return id; }
        public Long getSalesOrderId() { return salesOrderId; }
        public void setSalesOrderId(Long salesOrderId) { this.salesOrderId = salesOrderId; }
        public String getAssignedStaff() { return assignedStaff; }
        public void setAssignedStaff(String assignedStaff) { this.assignedStaff = assignedStaff; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
    }

    @Entity(name = "PackingRecord")
    @Table(name = "packing_records")
    public static class PackingRecordEntity {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;
        private Long salesOrderId;
        private String packageCode;
        @Column(precision = 10, scale = 2)
        private BigDecimal weightKg;
        private String dimensionsCm;
        private LocalDateTime packedAt = LocalDateTime.now();

        public Long getId() { return id; }
        public Long getSalesOrderId() { return salesOrderId; }
        public void setSalesOrderId(Long salesOrderId) { this.salesOrderId = salesOrderId; }
        public String getPackageCode() { return packageCode; }
        public void setPackageCode(String packageCode) { this.packageCode = packageCode; }
        public BigDecimal getWeightKg() { return weightKg; }
        public void setWeightKg(BigDecimal weightKg) { this.weightKg = weightKg; }
        public String getDimensionsCm() { return dimensionsCm; }
        public void setDimensionsCm(String dimensionsCm) { this.dimensionsCm = dimensionsCm; }
        public LocalDateTime getPackedAt() { return packedAt; }
    }

    @Entity(name = "Shipment")
    @Table(name = "shipments")
    public static class ShipmentEntity {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;
        private Long salesOrderId;
        @Column(nullable = false, unique = true)
        private String trackingNumber;
        private String carrier;
        private String status = "IN_TRANSIT";
        private LocalDateTime dispatchedAt = LocalDateTime.now();

        public Long getId() { return id; }
        public Long getSalesOrderId() { return salesOrderId; }
        public void setSalesOrderId(Long salesOrderId) { this.salesOrderId = salesOrderId; }
        public String getTrackingNumber() { return trackingNumber; }
        public void setTrackingNumber(String trackingNumber) { this.trackingNumber = trackingNumber; }
        public String getCarrier() { return carrier; }
        public void setCarrier(String carrier) { this.carrier = carrier; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public LocalDateTime getDispatchedAt() { return dispatchedAt; }
    }

    @Entity(name = "ReturnOrder")
    @Table(name = "returns")
    public static class ReturnEntity {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;
        @Column(nullable = false, unique = true)
        private String returnNumber;
        @Enumerated(EnumType.STRING)
        private ReturnType returnType;
        private Long warehouseId;
        private String referenceNumber;
        private String reason;
        private String status = "PROCESSED";
        private LocalDateTime createdAt = LocalDateTime.now();

        public Long getId() { return id; }
        public String getReturnNumber() { return returnNumber; }
        public void setReturnNumber(String returnNumber) { this.returnNumber = returnNumber; }
        public ReturnType getReturnType() { return returnType; }
        public void setReturnType(ReturnType returnType) { this.returnType = returnType; }
        public Long getWarehouseId() { return warehouseId; }
        public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }
        public String getReferenceNumber() { return referenceNumber; }
        public void setReferenceNumber(String referenceNumber) { this.referenceNumber = referenceNumber; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public LocalDateTime getCreatedAt() { return createdAt; }
    }

    @Entity(name = "ReturnItem")
    @Table(name = "return_items")
    public static class ReturnItemEntity {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;
        private Long returnId;
        private Long productId;
        private Integer quantity;
        private String itemCondition;

        public Long getId() { return id; }
        public Long getReturnId() { return returnId; }
        public void setReturnId(Long returnId) { this.returnId = returnId; }
        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        public Integer getQuantity() { return quantity; }
        public void setQuantity(Integer quantity) { this.quantity = quantity; }
        public String getItemCondition() { return itemCondition; }
        public void setItemCondition(String itemCondition) { this.itemCondition = itemCondition; }
    }

    @Entity(name = "AuditLog")
    @Table(name = "audit_logs")
    public static class AuditLogEntity {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;
        private String actorEmail;
        private String action;
        private String entityType;
        private String entityId;
        private String description;
        private LocalDateTime createdAt = LocalDateTime.now();

        public Long getId() { return id; }
        public String getActorEmail() { return actorEmail; }
        public void setActorEmail(String actorEmail) { this.actorEmail = actorEmail; }
        public String getAction() { return action; }
        public void setAction(String action) { this.action = action; }
        public String getEntityType() { return entityType; }
        public void setEntityType(String entityType) { this.entityType = entityType; }
        public String getEntityId() { return entityId; }
        public void setEntityId(String entityId) { this.entityId = entityId; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public LocalDateTime getCreatedAt() { return createdAt; }
    }
}
