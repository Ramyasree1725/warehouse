package com.wms.entity;

import com.wms.enums.ColdChainEnums.*;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * JPA entities for cold-chain zone temperature rules, IoT sensor telemetry readings,
 * thermal excursion incidents, and regulatory hazmat storage permits.
 */
public class ColdChainEntities {

    @Entity(name = "TemperatureZoneRule")
    @Table(name = "cc_zone_rules")
    public static class TemperatureZoneRuleEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "warehouse_id", nullable = false)
        private Long warehouseId;

        @Column(name = "zone_code", nullable = false, unique = true, length = 40)
        private String zoneCode;

        @Enumerated(EnumType.STRING)
        @Column(name = "thermal_band", nullable = false, length = 40)
        private ThermalZoneBand thermalBand = ThermalZoneBand.CHILLED_PHARMA;

        @Column(name = "min_temp_celsius", precision = 6, scale = 2, nullable = false)
        private BigDecimal minTempCelsius = BigDecimal.valueOf(2.0);

        @Column(name = "max_temp_celsius", precision = 6, scale = 2, nullable = false)
        private BigDecimal maxTempCelsius = BigDecimal.valueOf(8.0);

        @Column(name = "min_humidity_pct", precision = 5, scale = 2, nullable = false)
        private BigDecimal minHumidityPct = BigDecimal.valueOf(30.0);

        @Column(name = "max_humidity_pct", precision = 5, scale = 2, nullable = false)
        private BigDecimal maxHumidityPct = BigDecimal.valueOf(65.0);

        @Column(name = "max_excursion_minutes", nullable = false)
        private Integer maxExcursionMinutes = 15;

        @Column(name = "auto_quarantine_on_breach", nullable = false)
        private Boolean autoQuarantineOnBreach = true;

        @Enumerated(EnumType.STRING)
        @Column(name = "sensor_status", nullable = false, length = 30)
        private SensorStatus sensorStatus = SensorStatus.ONLINE;

        @Column(name = "sensor_device_id", nullable = false, length = 80)
        private String sensorDeviceId;

        @Column(name = "last_calibrated_at")
        private LocalDateTime lastCalibratedAt;

        @Column(name = "updated_at", nullable = false)
        private LocalDateTime updatedAt = LocalDateTime.now();

        public Long getId() { return id; }
        public Long getWarehouseId() { return warehouseId; }
        public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }
        public String getZoneCode() { return zoneCode; }
        public void setZoneCode(String zoneCode) { this.zoneCode = zoneCode; }
        public ThermalZoneBand getThermalBand() { return thermalBand; }
        public void setThermalBand(ThermalZoneBand thermalBand) { this.thermalBand = thermalBand; }
        public BigDecimal getMinTempCelsius() { return minTempCelsius; }
        public void setMinTempCelsius(BigDecimal minTempCelsius) { this.minTempCelsius = minTempCelsius; }
        public BigDecimal getMaxTempCelsius() { return maxTempCelsius; }
        public void setMaxTempCelsius(BigDecimal maxTempCelsius) { this.maxTempCelsius = maxTempCelsius; }
        public BigDecimal getMinHumidityPct() { return minHumidityPct; }
        public void setMinHumidityPct(BigDecimal minHumidityPct) { this.minHumidityPct = minHumidityPct; }
        public BigDecimal getMaxHumidityPct() { return maxHumidityPct; }
        public void setMaxHumidityPct(BigDecimal maxHumidityPct) { this.maxHumidityPct = maxHumidityPct; }
        public Integer getMaxExcursionMinutes() { return maxExcursionMinutes; }
        public void setMaxExcursionMinutes(Integer maxExcursionMinutes) { this.maxExcursionMinutes = maxExcursionMinutes; }
        public Boolean getAutoQuarantineOnBreach() { return autoQuarantineOnBreach; }
        public void setAutoQuarantineOnBreach(Boolean autoQuarantineOnBreach) { this.autoQuarantineOnBreach = autoQuarantineOnBreach; }
        public SensorStatus getSensorStatus() { return sensorStatus; }
        public void setSensorStatus(SensorStatus sensorStatus) { this.sensorStatus = sensorStatus; }
        public String getSensorDeviceId() { return sensorDeviceId; }
        public void setSensorDeviceId(String sensorDeviceId) { this.sensorDeviceId = sensorDeviceId; }
        public LocalDateTime getLastCalibratedAt() { return lastCalibratedAt; }
        public void setLastCalibratedAt(LocalDateTime lastCalibratedAt) { this.lastCalibratedAt = lastCalibratedAt; }
        public LocalDateTime getUpdatedAt() { return updatedAt; }
        public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    }

    @Entity(name = "SensorReading")
    @Table(name = "cc_sensor_readings")
    public static class SensorReadingEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "zone_rule_id", nullable = false)
        private Long zoneRuleId;

        @Column(name = "warehouse_id", nullable = false)
        private Long warehouseId;

        @Column(name = "zone_code", nullable = false, length = 40)
        private String zoneCode;

        @Column(name = "sensor_device_id", nullable = false, length = 80)
        private String sensorDeviceId;

        @Column(name = "temperature_celsius", precision = 6, scale = 2, nullable = false)
        private BigDecimal temperatureCelsius;

        @Column(name = "humidity_pct", precision = 5, scale = 2, nullable = false)
        private BigDecimal humidityPct;

        @Column(name = "within_threshold", nullable = false)
        private Boolean withinThreshold = true;

        @Column(name = "battery_pct", nullable = false)
        private Integer batteryPct = 100;

        @Column(name = "recorded_at", nullable = false)
        private LocalDateTime recordedAt = LocalDateTime.now();

        public Long getId() { return id; }
        public Long getZoneRuleId() { return zoneRuleId; }
        public void setZoneRuleId(Long zoneRuleId) { this.zoneRuleId = zoneRuleId; }
        public Long getWarehouseId() { return warehouseId; }
        public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }
        public String getZoneCode() { return zoneCode; }
        public void setZoneCode(String zoneCode) { this.zoneCode = zoneCode; }
        public String getSensorDeviceId() { return sensorDeviceId; }
        public void setSensorDeviceId(String sensorDeviceId) { this.sensorDeviceId = sensorDeviceId; }
        public BigDecimal getTemperatureCelsius() { return temperatureCelsius; }
        public void setTemperatureCelsius(BigDecimal temperatureCelsius) { this.temperatureCelsius = temperatureCelsius; }
        public BigDecimal getHumidityPct() { return humidityPct; }
        public void setHumidityPct(BigDecimal humidityPct) { this.humidityPct = humidityPct; }
        public Boolean getWithinThreshold() { return withinThreshold; }
        public void setWithinThreshold(Boolean withinThreshold) { this.withinThreshold = withinThreshold; }
        public Integer getBatteryPct() { return batteryPct; }
        public void setBatteryPct(Integer batteryPct) { this.batteryPct = batteryPct; }
        public LocalDateTime getRecordedAt() { return recordedAt; }
        public void setRecordedAt(LocalDateTime recordedAt) { this.recordedAt = recordedAt; }
    }

    @Entity(name = "ThermalExcursion")
    @Table(name = "cc_thermal_excursions")
    public static class ThermalExcursionEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "excursion_code", nullable = false, unique = true, length = 60)
        private String excursionCode;

        @Column(name = "zone_rule_id", nullable = false)
        private Long zoneRuleId;

        @Column(name = "warehouse_id", nullable = false)
        private Long warehouseId;

        @Column(name = "zone_code", nullable = false, length = 40)
        private String zoneCode;

        @Enumerated(EnumType.STRING)
        @Column(nullable = false, length = 30)
        private ExcursionSeverity severity = ExcursionSeverity.MINOR_WARNING;

        @Enumerated(EnumType.STRING)
        @Column(nullable = false, length = 35)
        private ExcursionState state = ExcursionState.OPEN;

        @Column(name = "peak_temp_celsius", precision = 6, scale = 2, nullable = false)
        private BigDecimal peakTempCelsius;

        @Column(name = "duration_minutes", nullable = false)
        private Integer durationMinutes = 0;

        @Column(name = "affected_lot_count", nullable = false)
        private Integer affectedLotCount = 0;

        @Column(name = "capa_notes", length = 600)
        private String capaNotes;

        @Column(name = "detected_at", nullable = false)
        private LocalDateTime detectedAt = LocalDateTime.now();

        @Column(name = "resolved_at")
        private LocalDateTime resolvedAt;

        @Column(name = "resolved_by", length = 150)
        private String resolvedBy;

        public Long getId() { return id; }
        public String getExcursionCode() { return excursionCode; }
        public void setExcursionCode(String excursionCode) { this.excursionCode = excursionCode; }
        public Long getZoneRuleId() { return zoneRuleId; }
        public void setZoneRuleId(Long zoneRuleId) { this.zoneRuleId = zoneRuleId; }
        public Long getWarehouseId() { return warehouseId; }
        public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }
        public String getZoneCode() { return zoneCode; }
        public void setZoneCode(String zoneCode) { this.zoneCode = zoneCode; }
        public ExcursionSeverity getSeverity() { return severity; }
        public void setSeverity(ExcursionSeverity severity) { this.severity = severity; }
        public ExcursionState getState() { return state; }
        public void setState(ExcursionState state) { this.state = state; }
        public BigDecimal getPeakTempCelsius() { return peakTempCelsius; }
        public void setPeakTempCelsius(BigDecimal peakTempCelsius) { this.peakTempCelsius = peakTempCelsius; }
        public Integer getDurationMinutes() { return durationMinutes; }
        public void setDurationMinutes(Integer durationMinutes) { this.durationMinutes = durationMinutes; }
        public Integer getAffectedLotCount() { return affectedLotCount; }
        public void setAffectedLotCount(Integer affectedLotCount) { this.affectedLotCount = affectedLotCount; }
        public String getCapaNotes() { return capaNotes; }
        public void setCapaNotes(String capaNotes) { this.capaNotes = capaNotes; }
        public LocalDateTime getDetectedAt() { return detectedAt; }
        public void setDetectedAt(LocalDateTime detectedAt) { this.detectedAt = detectedAt; }
        public LocalDateTime getResolvedAt() { return resolvedAt; }
        public void setResolvedAt(LocalDateTime resolvedAt) { this.resolvedAt = resolvedAt; }
        public String getResolvedBy() { return resolvedBy; }
        public void setResolvedBy(String resolvedBy) { this.resolvedBy = resolvedBy; }
    }

    @Entity(name = "HazmatStoragePermit")
    @Table(name = "cc_hazmat_permits")
    public static class HazmatStoragePermitEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "permit_number", nullable = false, unique = true, length = 60)
        private String permitNumber;

        @Column(name = "warehouse_id", nullable = false)
        private Long warehouseId;

        @Column(name = "zone_code", nullable = false, length = 40)
        private String zoneCode;

        @Enumerated(EnumType.STRING)
        @Column(name = "hazmat_class", nullable = false, length = 40)
        private HazmatClass hazmatClass;

        @Column(name = "un_number", nullable = false, length = 20)
        private String unNumber;

        @Column(name = "max_authorized_kg", precision = 12, scale = 2, nullable = false)
        private BigDecimal maxAuthorizedKg;

        @Column(name = "current_stored_kg", precision = 12, scale = 2, nullable = false)
        private BigDecimal currentStoredKg = BigDecimal.ZERO;

        @Column(name = "fire_suppression_type", nullable = false, length = 80)
        private String fireSuppressionType;

        @Column(name = "valid_until", nullable = false)
        private LocalDate validUntil;

        @Enumerated(EnumType.STRING)
        @Column(name = "compliance_state", nullable = false, length = 30)
        private PermitComplianceState complianceState = PermitComplianceState.ACTIVE;

        public Long getId() { return id; }
        public String getPermitNumber() { return permitNumber; }
        public void setPermitNumber(String permitNumber) { this.permitNumber = permitNumber; }
        public Long getWarehouseId() { return warehouseId; }
        public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }
        public String getZoneCode() { return zoneCode; }
        public void setZoneCode(String zoneCode) { this.zoneCode = zoneCode; }
        public HazmatClass getHazmatClass() { return hazmatClass; }
        public void setHazmatClass(HazmatClass hazmatClass) { this.hazmatClass = hazmatClass; }
        public String getUnNumber() { return unNumber; }
        public void setUnNumber(String unNumber) { this.unNumber = unNumber; }
        public BigDecimal getMaxAuthorizedKg() { return maxAuthorizedKg; }
        public void setMaxAuthorizedKg(BigDecimal maxAuthorizedKg) { this.maxAuthorizedKg = maxAuthorizedKg; }
        public BigDecimal getCurrentStoredKg() { return currentStoredKg; }
        public void setCurrentStoredKg(BigDecimal currentStoredKg) { this.currentStoredKg = currentStoredKg; }
        public String getFireSuppressionType() { return fireSuppressionType; }
        public void setFireSuppressionType(String fireSuppressionType) { this.fireSuppressionType = fireSuppressionType; }
        public LocalDate getValidUntil() { return validUntil; }
        public void setValidUntil(LocalDate validUntil) { this.validUntil = validUntil; }
        public PermitComplianceState getComplianceState() { return complianceState; }
        public void setComplianceState(PermitComplianceState complianceState) { this.complianceState = complianceState; }
    }
}
