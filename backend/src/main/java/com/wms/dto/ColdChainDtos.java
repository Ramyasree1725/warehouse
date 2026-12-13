package com.wms.dto;

import com.wms.enums.ColdChainEnums.*;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Request and response DTO contracts for Cold-Chain Telemetry, Thermal Excursions,
 * Mean Kinetic Temperature analytics, and Hazmat Compliance Permits.
 */
public final class ColdChainDtos {

    private ColdChainDtos() {
    }

    public record UpsertTemperatureZoneRuleRequest(
            @NotNull Long warehouseId,
            @NotBlank @Size(max = 40) String zoneCode,
            @NotNull ThermalZoneBand thermalBand,
            @NotNull @DecimalMin("-100.0") @DecimalMax("60.0") BigDecimal minTempCelsius,
            @NotNull @DecimalMin("-100.0") @DecimalMax("60.0") BigDecimal maxTempCelsius,
            @NotNull @DecimalMin("0.0") @DecimalMax("100.0") BigDecimal minHumidityPct,
            @NotNull @DecimalMin("0.0") @DecimalMax("100.0") BigDecimal maxHumidityPct,
            @NotNull @Min(1) @Max(240) Integer maxExcursionMinutes,
            Boolean autoQuarantineOnBreach,
            @NotBlank @Size(max = 80) String sensorDeviceId
    ) {}

    public record IngestSensorReadingRequest(
            @NotNull Long zoneRuleId,
            @NotNull @DecimalMin("-100.0") @DecimalMax("80.0") BigDecimal temperatureCelsius,
            @NotNull @DecimalMin("0.0") @DecimalMax("100.0") BigDecimal humidityPct,
            @Min(0) @Max(100) Integer batteryPct,
            Integer observedDurationMinutes
    ) {}

    public record ResolveExcursionRequest(
            @NotNull ExcursionState targetState,
            @NotBlank @Size(max = 600) String capaNotes
    ) {}

    public record RegisterHazmatPermitRequest(
            @NotNull Long warehouseId,
            @NotBlank @Size(max = 40) String zoneCode,
            @NotBlank @Size(max = 60) String permitNumber,
            @NotNull HazmatClass hazmatClass,
            @NotBlank @Size(max = 20) String unNumber,
            @NotNull @DecimalMin("1.0") BigDecimal maxAuthorizedKg,
            @DecimalMin("0.0") BigDecimal currentStoredKg,
            @NotBlank @Size(max = 80) String fireSuppressionType,
            @NotNull LocalDate validUntil
    ) {}

    public record HazmatCompatibilityCheckRequest(
            @NotNull HazmatClass primaryClass,
            @NotNull HazmatClass secondaryClass,
            @NotNull Long warehouseId,
            @DecimalMin("0.01") BigDecimal proposedAdditionalKg
    ) {}

    public record HazmatCompatibilityResult(
            boolean compatible,
            String segregationRule,
            boolean capacityWithinPermit,
            String recommendation
    ) {}

    public record ZoneTelemetrySummary(
            Long zoneRuleId,
            String zoneCode,
            ThermalZoneBand thermalBand,
            long readingCount,
            double avgTemperatureCelsius,
            double minObservedCelsius,
            double maxObservedCelsius,
            double meanKineticTempCelsius,
            long breachCount
    ) {}

    public record ColdChainOverviewMetrics(
            long monitoredZones,
            long totalReadings,
            long openExcursions,
            long activeHazmatPermits,
            long expiringPermits,
            double overallCompliancePercent
    ) {}
}
