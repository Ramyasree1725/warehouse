package com.wms.entity;

import com.wms.enums.DockAppointmentStatus;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Entities supporting yard management, dock door scheduling, and outbound carrier manifests.
 */
public class YardAndDockEntities {

    @Entity(name = "DockDoor")
    @Table(name = "dock_doors")
    public static class DockDoorEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "warehouse_id", nullable = false)
        private Long warehouseId;

        @Column(name = "door_code", nullable = false, unique = true, length = 40)
        private String doorCode;

        @Column(name = "door_type", nullable = false, length = 30)
        private String doorType = "BOTH";

        @Column(name = "supports_reefer", nullable = false)
        private Boolean supportsReefer = false;

        @Column(name = "active", nullable = false)
        private Boolean active = true;

        public Long getId() { return id; }
        public Long getWarehouseId() { return warehouseId; }
        public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }
        public String getDoorCode() { return doorCode; }
        public void setDoorCode(String doorCode) { this.doorCode = doorCode; }
        public String getDoorType() { return doorType; }
        public void setDoorType(String doorType) { this.doorType = doorType; }
        public Boolean getSupportsReefer() { return supportsReefer; }
        public void setSupportsReefer(Boolean supportsReefer) { this.supportsReefer = supportsReefer; }
        public Boolean getActive() { return active; }
        public void setActive(Boolean active) { this.active = active; }
    }

    @Entity(name = "DockAppointment")
    @Table(name = "dock_appointments")
    public static class DockAppointmentEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "appointment_code", nullable = false, unique = true, length = 60)
        private String appointmentCode;

        @Column(name = "dock_door_id", nullable = false)
        private Long dockDoorId;

        @Column(name = "warehouse_id", nullable = false)
        private Long warehouseId;

        @Column(name = "direction", nullable = false, length = 20)
        private String direction;

        @Column(name = "carrier_name", nullable = false, length = 120)
        private String carrierName;

        @Column(name = "trailer_number", length = 60)
        private String trailerNumber;

        @Column(name = "driver_name", length = 120)
        private String driverName;

        @Column(name = "reference_number", length = 80)
        private String referenceNumber;

        @Column(name = "window_start", nullable = false)
        private LocalDateTime windowStart;

        @Column(name = "window_end", nullable = false)
        private LocalDateTime windowEnd;

        @Enumerated(EnumType.STRING)
        @Column(nullable = false, length = 30)
        private DockAppointmentStatus status = DockAppointmentStatus.SCHEDULED;

        @Column(name = "checked_in_at")
        private LocalDateTime checkedInAt;

        @Column(name = "completed_at")
        private LocalDateTime completedAt;

        @Column(name = "created_by", length = 150)
        private String createdBy;

        public Long getId() { return id; }
        public String getAppointmentCode() { return appointmentCode; }
        public void setAppointmentCode(String appointmentCode) { this.appointmentCode = appointmentCode; }
        public Long getDockDoorId() { return dockDoorId; }
        public void setDockDoorId(Long dockDoorId) { this.dockDoorId = dockDoorId; }
        public Long getWarehouseId() { return warehouseId; }
        public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }
        public String getDirection() { return direction; }
        public void setDirection(String direction) { this.direction = direction; }
        public String getCarrierName() { return carrierName; }
        public void setCarrierName(String carrierName) { this.carrierName = carrierName; }
        public String getTrailerNumber() { return trailerNumber; }
        public void setTrailerNumber(String trailerNumber) { this.trailerNumber = trailerNumber; }
        public String getDriverName() { return driverName; }
        public void setDriverName(String driverName) { this.driverName = driverName; }
        public String getReferenceNumber() { return referenceNumber; }
        public void setReferenceNumber(String referenceNumber) { this.referenceNumber = referenceNumber; }
        public LocalDateTime getWindowStart() { return windowStart; }
        public void setWindowStart(LocalDateTime windowStart) { this.windowStart = windowStart; }
        public LocalDateTime getWindowEnd() { return windowEnd; }
        public void setWindowEnd(LocalDateTime windowEnd) { this.windowEnd = windowEnd; }
        public DockAppointmentStatus getStatus() { return status; }
        public void setStatus(DockAppointmentStatus status) { this.status = status; }
        public LocalDateTime getCheckedInAt() { return checkedInAt; }
        public void setCheckedInAt(LocalDateTime checkedInAt) { this.checkedInAt = checkedInAt; }
        public LocalDateTime getCompletedAt() { return completedAt; }
        public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
        public String getCreatedBy() { return createdBy; }
        public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
    }

    @Entity(name = "CarrierManifest")
    @Table(name = "carrier_manifests")
    public static class CarrierManifestEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "manifest_number", nullable = false, unique = true, length = 60)
        private String manifestNumber;

        @Column(name = "warehouse_id", nullable = false)
        private Long warehouseId;

        @Column(name = "carrier_name", nullable = false, length = 120)
        private String carrierName;

        @Column(name = "vehicle_number", length = 60)
        private String vehicleNumber;

        @Column(name = "shipment_count", nullable = false)
        private Integer shipmentCount = 0;

        @Column(name = "total_weight_kg", precision = 12, scale = 2, nullable = false)
        private BigDecimal totalWeightKg = BigDecimal.ZERO;

        @Column(name = "status", nullable = false, length = 30)
        private String status = "OPEN";

        @Column(name = "dispatched_by", length = 150)
        private String dispatchedBy;

        @Column(name = "created_at", nullable = false)
        private LocalDateTime createdAt = LocalDateTime.now();

        @Column(name = "dispatched_at")
        private LocalDateTime dispatchedAt;

        public Long getId() { return id; }
        public String getManifestNumber() { return manifestNumber; }
        public void setManifestNumber(String manifestNumber) { this.manifestNumber = manifestNumber; }
        public Long getWarehouseId() { return warehouseId; }
        public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }
        public String getCarrierName() { return carrierName; }
        public void setCarrierName(String carrierName) { this.carrierName = carrierName; }
        public String getVehicleNumber() { return vehicleNumber; }
        public void setVehicleNumber(String vehicleNumber) { this.vehicleNumber = vehicleNumber; }
        public Integer getShipmentCount() { return shipmentCount; }
        public void setShipmentCount(Integer shipmentCount) { this.shipmentCount = shipmentCount; }
        public BigDecimal getTotalWeightKg() { return totalWeightKg; }
        public void setTotalWeightKg(BigDecimal totalWeightKg) { this.totalWeightKg = totalWeightKg; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getDispatchedBy() { return dispatchedBy; }
        public void setDispatchedBy(String dispatchedBy) { this.dispatchedBy = dispatchedBy; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
        public LocalDateTime getDispatchedAt() { return dispatchedAt; }
        public void setDispatchedAt(LocalDateTime dispatchedAt) { this.dispatchedAt = dispatchedAt; }
    }
}
