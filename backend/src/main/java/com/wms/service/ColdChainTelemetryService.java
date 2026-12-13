package com.wms.service;

import com.wms.dto.ColdChainDtos.*;
import com.wms.entity.ColdChainEntities.*;
import com.wms.enums.ColdChainEnums.*;
import com.wms.exception.WmsExceptions.BadRequestException;
import com.wms.exception.WmsExceptions.ConflictException;
import com.wms.exception.WmsExceptions.ResourceNotFoundException;
import com.wms.repository.ColdChainRepositories.*;
import com.wms.repository.WmsRepositories.WarehouseRepo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Provides IoT cold-chain sensor ingestion, Mean Kinetic Temperature (MKT) calculations,
 * automated excursion detection, and regulatory hazardous material compatibility checks.
 */
@Service
public class ColdChainTelemetryService {

    private static final AtomicLong EXCURSION_SEQ = new AtomicLong(3000);
    private static final double ACTIVATION_ENERGY_OVER_R = 10000.0; // Haynes approximation (deltaH / R in Kelvin)
    private static final double KELVIN_OFFSET = 273.15;

    private static final Map<HazmatClass, Set<HazmatClass>> INCOMPATIBLE_HAZMAT_PAIRS = Map.of(
            HazmatClass.CLASS_3_FLAMMABLE_LIQUID, Set.of(HazmatClass.CLASS_5_OXIDIZER, HazmatClass.CLASS_6_TOXIC),
            HazmatClass.CLASS_5_OXIDIZER, Set.of(
                    HazmatClass.CLASS_3_FLAMMABLE_LIQUID,
                    HazmatClass.CLASS_4_FLAMMABLE_SOLID,
                    HazmatClass.CLASS_9_LITHIUM_BATTERIES),
            HazmatClass.CLASS_4_FLAMMABLE_SOLID, Set.of(HazmatClass.CLASS_5_OXIDIZER, HazmatClass.CLASS_8_CORROSIVE),
            HazmatClass.CLASS_8_CORROSIVE, Set.of(HazmatClass.CLASS_4_FLAMMABLE_SOLID, HazmatClass.CLASS_2_GASES),
            HazmatClass.CLASS_2_GASES, Set.of(HazmatClass.CLASS_8_CORROSIVE)
    );

    private final TemperatureZoneRuleRepo zoneRuleRepo;
    private final SensorReadingRepo readingRepo;
    private final ThermalExcursionRepo excursionRepo;
    private final HazmatStoragePermitRepo permitRepo;
    private final WarehouseRepo warehouseRepo;
    private final WmsCoreService coreService;

    public ColdChainTelemetryService(
            TemperatureZoneRuleRepo zoneRuleRepo,
            SensorReadingRepo readingRepo,
            ThermalExcursionRepo excursionRepo,
            HazmatStoragePermitRepo permitRepo,
            WarehouseRepo warehouseRepo,
            WmsCoreService coreService) {
        this.zoneRuleRepo = zoneRuleRepo;
        this.readingRepo = readingRepo;
        this.excursionRepo = excursionRepo;
        this.permitRepo = permitRepo;
        this.warehouseRepo = warehouseRepo;
        this.coreService = coreService;
    }

    public List<TemperatureZoneRuleEntity> listZoneRules(Long warehouseId) {
        if (warehouseId != null) {
            return zoneRuleRepo.findByWarehouseIdOrderByZoneCodeAsc(warehouseId);
        }
        return zoneRuleRepo.findAll();
    }

    @Transactional
    public TemperatureZoneRuleEntity upsertZoneRule(UpsertTemperatureZoneRuleRequest req, String actor) {
        warehouseRepo.findById(req.warehouseId())
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found: " + req.warehouseId()));

        if (req.maxTempCelsius().compareTo(req.minTempCelsius()) <= 0) {
            throw new BadRequestException("maxTempCelsius must be strictly greater than minTempCelsius");
        }
        if (req.maxHumidityPct().compareTo(req.minHumidityPct()) <= 0) {
            throw new BadRequestException("maxHumidityPct must be strictly greater than minHumidityPct");
        }

        String normalizedZone = req.zoneCode().trim().toUpperCase();
        TemperatureZoneRuleEntity rule = zoneRuleRepo.findByZoneCode(normalizedZone)
                .orElseGet(TemperatureZoneRuleEntity::new);

        rule.setWarehouseId(req.warehouseId());
        rule.setZoneCode(normalizedZone);
        rule.setThermalBand(req.thermalBand());
        rule.setMinTempCelsius(req.minTempCelsius());
        rule.setMaxTempCelsius(req.maxTempCelsius());
        rule.setMinHumidityPct(req.minHumidityPct());
        rule.setMaxHumidityPct(req.maxHumidityPct());
        rule.setMaxExcursionMinutes(req.maxExcursionMinutes());
        rule.setAutoQuarantineOnBreach(!Boolean.FALSE.equals(req.autoQuarantineOnBreach()));
        rule.setSensorDeviceId(req.sensorDeviceId().trim().toUpperCase());
        rule.setSensorStatus(SensorStatus.ONLINE);
        rule.setLastCalibratedAt(LocalDateTime.now());
        rule.setUpdatedAt(LocalDateTime.now());
        zoneRuleRepo.save(rule);

        coreService.recordAudit(actor, "CC_ZONE_RULE_UPSERT", "TemperatureZoneRule", String.valueOf(rule.getId()), normalizedZone);
        return rule;
    }

    public List<SensorReadingEntity> listRecentReadings(Long zoneRuleId) {
        if (zoneRuleId != null) {
            return readingRepo.findByZoneRuleIdOrderByRecordedAtDesc(zoneRuleId);
        }
        return readingRepo.findTop100ByOrderByRecordedAtDesc();
    }

    @Transactional
    public SensorReadingEntity ingestReading(IngestSensorReadingRequest req, String actor) {
        TemperatureZoneRuleEntity rule = zoneRuleRepo.findById(req.zoneRuleId())
                .orElseThrow(() -> new ResourceNotFoundException("Temperature zone rule not found: " + req.zoneRuleId()));

        boolean tempOk = req.temperatureCelsius().compareTo(rule.getMinTempCelsius()) >= 0
                && req.temperatureCelsius().compareTo(rule.getMaxTempCelsius()) <= 0;
        boolean humidityOk = req.humidityPct().compareTo(rule.getMinHumidityPct()) >= 0
                && req.humidityPct().compareTo(rule.getMaxHumidityPct()) <= 0;
        boolean withinThreshold = tempOk && humidityOk;

        SensorReadingEntity reading = new SensorReadingEntity();
        reading.setZoneRuleId(rule.getId());
        reading.setWarehouseId(rule.getWarehouseId());
        reading.setZoneCode(rule.getZoneCode());
        reading.setSensorDeviceId(rule.getSensorDeviceId());
        reading.setTemperatureCelsius(req.temperatureCelsius());
        reading.setHumidityPct(req.humidityPct());
        reading.setWithinThreshold(withinThreshold);
        reading.setBatteryPct(req.batteryPct() != null ? req.batteryPct() : 98);
        reading.setRecordedAt(LocalDateTime.now());
        readingRepo.save(reading);

        if (!withinThreshold) {
            recordOrUpdateExcursion(rule, req, actor);
        }

        return reading;
    }

    public List<ThermalExcursionEntity> listExcursions(boolean openOnly) {
        if (openOnly) {
            return excursionRepo.findByStateIn(List.of(ExcursionState.OPEN, ExcursionState.ACKNOWLEDGED, ExcursionState.QUARANTINED));
        }
        return excursionRepo.findAllByOrderByDetectedAtDesc();
    }

    @Transactional
    public ThermalExcursionEntity resolveExcursion(Long excursionId, ResolveExcursionRequest req, String actor) {
        ThermalExcursionEntity excursion = excursionRepo.findById(excursionId)
                .orElseThrow(() -> new ResourceNotFoundException("Thermal excursion not found: " + excursionId));

        if (excursion.getState() == ExcursionState.DISPOSITIONED_RELEASED
                || excursion.getState() == ExcursionState.DISPOSITIONED_SCRAPPED) {
            throw new ConflictException("Thermal excursion already closed in state: " + excursion.getState());
        }

        excursion.setState(req.targetState());
        excursion.setCapaNotes(req.capaNotes());
        if (req.targetState() == ExcursionState.DISPOSITIONED_RELEASED
                || req.targetState() == ExcursionState.DISPOSITIONED_SCRAPPED) {
            excursion.setResolvedAt(LocalDateTime.now());
            excursion.setResolvedBy(actor);
        }
        excursionRepo.save(excursion);

        coreService.recordAudit(actor, "CC_EXCURSION_UPDATED", "ThermalExcursion",
                String.valueOf(excursionId), req.targetState().name());
        return excursion;
    }

    public List<HazmatStoragePermitEntity> listHazmatPermits(Long warehouseId) {
        List<HazmatStoragePermitEntity> permits = warehouseId != null
                ? permitRepo.findByWarehouseIdOrderByValidUntilAsc(warehouseId)
                : permitRepo.findAll();

        LocalDate today = LocalDate.now();
        permits.forEach(p -> refreshPermitComplianceState(p, today));
        return permits;
    }

    @Transactional
    public HazmatStoragePermitEntity registerHazmatPermit(RegisterHazmatPermitRequest req, String actor) {
        warehouseRepo.findById(req.warehouseId())
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found: " + req.warehouseId()));

        String permitCode = req.permitNumber().trim().toUpperCase();
        if (permitRepo.existsByPermitNumber(permitCode)) {
            throw new ConflictException("Hazmat permit number already exists: " + permitCode);
        }

        BigDecimal stored = req.currentStoredKg() != null ? req.currentStoredKg() : BigDecimal.ZERO;
        if (stored.compareTo(req.maxAuthorizedKg()) > 0) {
            throw new BadRequestException("Current stored weight cannot exceed max authorized weight");
        }

        HazmatStoragePermitEntity permit = new HazmatStoragePermitEntity();
        permit.setWarehouseId(req.warehouseId());
        permit.setZoneCode(req.zoneCode().trim().toUpperCase());
        permit.setPermitNumber(permitCode);
        permit.setHazmatClass(req.hazmatClass());
        permit.setUnNumber(req.unNumber().trim().toUpperCase());
        permit.setMaxAuthorizedKg(req.maxAuthorizedKg());
        permit.setCurrentStoredKg(stored);
        permit.setFireSuppressionType(req.fireSuppressionType().trim());
        permit.setValidUntil(req.validUntil());
        refreshPermitComplianceState(permit, LocalDate.now());
        permitRepo.save(permit);

        coreService.recordAudit(actor, "CC_HAZMAT_PERMIT_ADDED", "HazmatStoragePermit",
                String.valueOf(permit.getId()), permitCode);
        return permit;
    }

    public HazmatCompatibilityResult evaluateHazmatCompatibility(HazmatCompatibilityCheckRequest req) {
        boolean incompatible = INCOMPATIBLE_HAZMAT_PAIRS
                .getOrDefault(req.primaryClass(), Set.of())
                .contains(req.secondaryClass());

        List<HazmatStoragePermitEntity> matchingPermits = permitRepo.findByWarehouseIdAndHazmatClass(
                req.warehouseId(), req.primaryClass());

        BigDecimal proposed = req.proposedAdditionalKg() != null ? req.proposedAdditionalKg() : BigDecimal.ZERO;
        boolean capacityOk = matchingPermits.stream().anyMatch(p ->
                !p.getValidUntil().isBefore(LocalDate.now())
                        && p.getCurrentStoredKg().add(proposed).compareTo(p.getMaxAuthorizedKg()) <= 0);

        String rule = incompatible
                ? "SEGREGATE_IN_ISOLATED_FIRE_CELLS: " + req.primaryClass() + " cannot share aisle with " + req.secondaryClass()
                : "COMPATIBLE_WITH_STANDARD_CONTAINMENT";

        String recommendation;
        if (incompatible) {
            recommendation = "Assign separate fire-rated hazmat bays with minimum 6m separation.";
        } else if (!capacityOk) {
            recommendation = "No active hazmat permit with sufficient remaining weight capacity in warehouse " + req.warehouseId();
        } else {
            recommendation = "Approved for storage under active warehouse permit.";
        }

        return new HazmatCompatibilityResult(!incompatible, rule, capacityOk, recommendation);
    }

    public List<ZoneTelemetrySummary> getZoneTelemetrySummaries() {
        List<TemperatureZoneRuleEntity> rules = zoneRuleRepo.findAll();
        List<ZoneTelemetrySummary> summaries = new ArrayList<>();

        for (TemperatureZoneRuleEntity rule : rules) {
            List<SensorReadingEntity> readings = readingRepo.findByZoneRuleIdOrderByRecordedAtDesc(rule.getId());
            if (readings.isEmpty()) {
                summaries.add(new ZoneTelemetrySummary(
                        rule.getId(), rule.getZoneCode(), rule.getThermalBand(), 0L, 0.0, 0.0, 0.0, 0.0, 0L));
                continue;
            }

            double sum = 0.0;
            double min = Double.MAX_VALUE;
            double max = -Double.MAX_VALUE;
            long breaches = 0;

            for (SensorReadingEntity r : readings) {
                double t = r.getTemperatureCelsius().doubleValue();
                sum += t;
                if (t < min) min = t;
                if (t > max) max = t;
                if (!Boolean.TRUE.equals(r.getWithinThreshold())) {
                    breaches++;
                }
            }

            double avg = roundTwo(sum / readings.size());
            double mkt = roundTwo(computeMeanKineticTemperature(readings));
            summaries.add(new ZoneTelemetrySummary(
                    rule.getId(),
                    rule.getZoneCode(),
                    rule.getThermalBand(),
                    readings.size(),
                    avg,
                    roundTwo(min),
                    roundTwo(max),
                    mkt,
                    breaches
            ));
        }
        return summaries;
    }

    public ColdChainOverviewMetrics getOverviewMetrics() {
        List<TemperatureZoneRuleEntity> rules = zoneRuleRepo.findAll();
        long readingsCount = readingRepo.count();
        long openExcursions = excursionRepo.findByStateIn(
                List.of(ExcursionState.OPEN, ExcursionState.ACKNOWLEDGED, ExcursionState.QUARANTINED)).size();

        List<HazmatStoragePermitEntity> permits = permitRepo.findAll();
        LocalDate today = LocalDate.now();
        long activePermits = permits.stream().filter(p -> !p.getValidUntil().isBefore(today)).count();
        long expiringPermits = permits.stream()
                .filter(p -> !p.getValidUntil().isBefore(today) && !p.getValidUntil().isAfter(today.plusDays(30)))
                .count();

        List<SensorReadingEntity> recent = readingRepo.findTop100ByOrderByRecordedAtDesc();
        long compliant = recent.stream().filter(r -> Boolean.TRUE.equals(r.getWithinThreshold())).count();
        double compliancePct = recent.isEmpty() ? 100.0 : roundTwo((compliant * 100.0) / recent.size());

        return new ColdChainOverviewMetrics(
                rules.size(),
                readingsCount,
                openExcursions,
                activePermits,
                expiringPermits,
                compliancePct
        );
    }

    public double computeMeanKineticTemperature(List<SensorReadingEntity> readings) {
        if (readings == null || readings.isEmpty()) {
            return 0.0;
        }
        double expSum = 0.0;
        for (SensorReadingEntity r : readings) {
            double kelvin = r.getTemperatureCelsius().doubleValue() + KELVIN_OFFSET;
            if (kelvin > 1.0) {
                expSum += Math.exp(-ACTIVATION_ENERGY_OVER_R / kelvin);
            }
        }
        double meanExp = expSum / readings.size();
        if (meanExp <= 0.0) {
            return 0.0;
        }
        double mktKelvin = -ACTIVATION_ENERGY_OVER_R / Math.log(meanExp);
        return mktKelvin - KELVIN_OFFSET;
    }

    private void recordOrUpdateExcursion(
            TemperatureZoneRuleEntity rule,
            IngestSensorReadingRequest req,
            String actor) {
        int duration = req.observedDurationMinutes() != null ? req.observedDurationMinutes() : 5;
        BigDecimal tempDelta = computeBreachDelta(rule, req.temperatureCelsius());

        ExcursionSeverity severity;
        if (duration >= rule.getMaxExcursionMinutes() || tempDelta.compareTo(BigDecimal.valueOf(5.0)) >= 0) {
            severity = ExcursionSeverity.CRITICAL_SPOILAGE_RISK;
        } else if (tempDelta.compareTo(BigDecimal.valueOf(2.0)) >= 0) {
            severity = ExcursionSeverity.MAJOR_BREACH;
        } else {
            severity = ExcursionSeverity.MINOR_WARNING;
        }

        Optional<ThermalExcursionEntity> active = excursionRepo.findFirstByZoneRuleIdAndStateOrderByDetectedAtDesc(
                rule.getId(), ExcursionState.OPEN);

        if (active.isPresent()) {
            ThermalExcursionEntity existing = active.get();
            existing.setDurationMinutes(existing.getDurationMinutes() + duration);
            if (req.temperatureCelsius().compareTo(existing.getPeakTempCelsius()) > 0) {
                existing.setPeakTempCelsius(req.temperatureCelsius());
            }
            if (severity.ordinal() > existing.getSeverity().ordinal()) {
                existing.setSeverity(severity);
            }
            if (Boolean.TRUE.equals(rule.getAutoQuarantineOnBreach())
                    && existing.getDurationMinutes() >= rule.getMaxExcursionMinutes()) {
                existing.setState(ExcursionState.QUARANTINED);
            }
            excursionRepo.save(existing);
            return;
        }

        ThermalExcursionEntity excursion = new ThermalExcursionEntity();
        excursion.setExcursionCode("EXC-" + EXCURSION_SEQ.incrementAndGet());
        excursion.setZoneRuleId(rule.getId());
        excursion.setWarehouseId(rule.getWarehouseId());
        excursion.setZoneCode(rule.getZoneCode());
        excursion.setSeverity(severity);
        excursion.setState(Boolean.TRUE.equals(rule.getAutoQuarantineOnBreach())
                && duration >= rule.getMaxExcursionMinutes()
                ? ExcursionState.QUARANTINED
                : ExcursionState.OPEN);
        excursion.setPeakTempCelsius(req.temperatureCelsius());
        excursion.setDurationMinutes(duration);
        excursion.setAffectedLotCount(1);
        excursion.setDetectedAt(LocalDateTime.now());
        excursionRepo.save(excursion);

        coreService.recordAudit(actor, "CC_THERMAL_EXCURSION", "ThermalExcursion",
                String.valueOf(excursion.getId()), rule.getZoneCode() + " @ " + req.temperatureCelsius() + "C");
    }

    private BigDecimal computeBreachDelta(TemperatureZoneRuleEntity rule, BigDecimal observed) {
        if (observed.compareTo(rule.getMaxTempCelsius()) > 0) {
            return observed.subtract(rule.getMaxTempCelsius());
        }
        if (observed.compareTo(rule.getMinTempCelsius()) < 0) {
            return rule.getMinTempCelsius().subtract(observed);
        }
        return BigDecimal.ZERO;
    }

    private void refreshPermitComplianceState(HazmatStoragePermitEntity permit, LocalDate today) {
        if (permit.getValidUntil().isBefore(today)) {
            permit.setComplianceState(PermitComplianceState.EXPIRED);
        } else if (!permit.getValidUntil().isAfter(today.plusDays(30))) {
            permit.setComplianceState(PermitComplianceState.EXPIRING_SOON);
        } else {
            permit.setComplianceState(PermitComplianceState.ACTIVE);
        }
    }

    private double roundTwo(double val) {
        return Math.round(val * 100.0) / 100.0;
    }
}
