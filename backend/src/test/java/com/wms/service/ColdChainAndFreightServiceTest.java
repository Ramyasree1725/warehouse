package com.wms.service;

import com.wms.dto.ColdChainDtos.*;
import com.wms.dto.FreightPackagingDtos.*;
import com.wms.entity.ColdChainEntities.*;
import com.wms.entity.FreightPackagingEntities.*;
import com.wms.entity.IdentityEntities.WarehouseEntity;
import com.wms.enums.ColdChainEnums.*;
import com.wms.enums.FreightPackagingEnums.*;
import com.wms.exception.WmsExceptions.BadRequestException;
import com.wms.exception.WmsExceptions.ConflictException;
import com.wms.repository.ColdChainRepositories.*;
import com.wms.repository.FreightPackagingRepositories.*;
import com.wms.repository.WmsRepositories.WarehouseRepo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ColdChainAndFreightServiceTest {

    @Mock private TemperatureZoneRuleRepo zoneRuleRepo;
    @Mock private SensorReadingRepo readingRepo;
    @Mock private ThermalExcursionRepo excursionRepo;
    @Mock private HazmatStoragePermitRepo permitRepo;

    @Mock private CartonDefinitionRepo cartonRepo;
    @Mock private CartonizationPlanRepo planRepo;
    @Mock private CartonizationBoxRepo boxRepo;
    @Mock private CarrierRateCardRepo rateCardRepo;
    @Mock private FreightQuoteRepo quoteRepo;

    @Mock private WarehouseRepo warehouseRepo;
    @Mock private WmsCoreService coreService;

    private ColdChainTelemetryService coldChainService;
    private FreightCartonizationService freightService;
    private WarehouseEntity warehouse;

    @BeforeEach
    void setUp() {
        coldChainService = new ColdChainTelemetryService(
                zoneRuleRepo, readingRepo, excursionRepo, permitRepo, warehouseRepo, coreService);
        freightService = new FreightCartonizationService(
                cartonRepo, planRepo, boxRepo, rateCardRepo, quoteRepo, warehouseRepo, coreService);

        warehouse = new WarehouseEntity();
        ReflectionTestUtils.setField(warehouse, "id", 1L);
        warehouse.setCode("WH-BLR-01");
    }

    @Test
    void upsertZoneRule_rejectsInvalidTempBounds() {
        when(warehouseRepo.findById(1L)).thenReturn(Optional.of(warehouse));

        assertThrows(BadRequestException.class, () -> coldChainService.upsertZoneRule(
                new UpsertTemperatureZoneRuleRequest(
                        1L, "COLD-Z1", ThermalZoneBand.CHILLED_PHARMA,
                        BigDecimal.valueOf(10), BigDecimal.valueOf(4),
                        BigDecimal.valueOf(30), BigDecimal.valueOf(60),
                        15, true, "SENS-01"
                ),
                "manager@wms.demo"
        ));
    }

    @Test
    void ingestReading_triggersAutoQuarantineExcursionOnSevereBreach() {
        TemperatureZoneRuleEntity rule = new TemperatureZoneRuleEntity();
        ReflectionTestUtils.setField(rule, "id", 12L);
        rule.setWarehouseId(1L);
        rule.setZoneCode("PHARMA-Z1");
        rule.setMinTempCelsius(BigDecimal.valueOf(2.0));
        rule.setMaxTempCelsius(BigDecimal.valueOf(8.0));
        rule.setMinHumidityPct(BigDecimal.valueOf(30.0));
        rule.setMaxHumidityPct(BigDecimal.valueOf(65.0));
        rule.setMaxExcursionMinutes(15);
        rule.setAutoQuarantineOnBreach(true);
        rule.setSensorDeviceId("IOT-001");

        when(zoneRuleRepo.findById(12L)).thenReturn(Optional.of(rule));
        when(excursionRepo.findFirstByZoneRuleIdAndStateOrderByDetectedAtDesc(12L, ExcursionState.OPEN))
                .thenReturn(Optional.empty());
        when(excursionRepo.save(any(ThermalExcursionEntity.class))).thenAnswer(inv -> {
            ThermalExcursionEntity exc = inv.getArgument(0);
            ReflectionTestUtils.setField(exc, "id", 90L);
            return exc;
        });

        SensorReadingEntity reading = coldChainService.ingestReading(
                new IngestSensorReadingRequest(12L, BigDecimal.valueOf(14.5), BigDecimal.valueOf(50.0), 92, 20),
                "iot@wms.demo"
        );

        assertFalse(reading.getWithinThreshold());
        verify(excursionRepo).save(argThat(exc ->
                exc.getState() == ExcursionState.QUARANTINED
                        && exc.getSeverity() == ExcursionSeverity.CRITICAL_SPOILAGE_RISK));
    }

    @Test
    void computeMeanKineticTemperature_weightsHigherTemperaturesMoreHeavily() {
        SensorReadingEntity r1 = new SensorReadingEntity();
        r1.setTemperatureCelsius(BigDecimal.valueOf(2.0));
        SensorReadingEntity r2 = new SensorReadingEntity();
        r2.setTemperatureCelsius(BigDecimal.valueOf(2.0));
        SensorReadingEntity r3 = new SensorReadingEntity();
        r3.setTemperatureCelsius(BigDecimal.valueOf(12.0));

        double mkt = coldChainService.computeMeanKineticTemperature(List.of(r1, r2, r3));
        double arithmeticMean = (2.0 + 2.0 + 12.0) / 3.0;

        assertTrue(mkt > arithmeticMean, "MKT must exceed arithmetic mean due to exponential Arrhenius weighting");
    }

    @Test
    void evaluateHazmatCompatibility_detectsIncompatibleOxidizerAndFlammableLiquid() {
        HazmatStoragePermitEntity permit = new HazmatStoragePermitEntity();
        permit.setWarehouseId(1L);
        permit.setHazmatClass(HazmatClass.CLASS_3_FLAMMABLE_LIQUID);
        permit.setMaxAuthorizedKg(BigDecimal.valueOf(2000));
        permit.setCurrentStoredKg(BigDecimal.valueOf(400));
        permit.setValidUntil(LocalDate.now().plusMonths(6));

        when(permitRepo.findByWarehouseIdAndHazmatClass(1L, HazmatClass.CLASS_3_FLAMMABLE_LIQUID))
                .thenReturn(List.of(permit));

        HazmatCompatibilityResult result = coldChainService.evaluateHazmatCompatibility(
                new HazmatCompatibilityCheckRequest(
                        HazmatClass.CLASS_3_FLAMMABLE_LIQUID,
                        HazmatClass.CLASS_5_OXIDIZER,
                        1L,
                        BigDecimal.valueOf(200)
                )
        );

        assertFalse(result.compatible());
        assertTrue(result.capacityWithinPermit());
        assertTrue(result.segregationRule().contains("SEGREGATE_IN_ISOLATED_FIRE_CELLS"));
    }

    @Test
    void computeCartonizationAndRateShop_packsBoxesAndSelectsCheapestQuote() {
        when(warehouseRepo.findById(1L)).thenReturn(Optional.of(warehouse));

        CartonDefinitionEntity smallBox = new CartonDefinitionEntity();
        ReflectionTestUtils.setField(smallBox, "id", 1L);
        smallBox.setCartonCode("BOX-SM");
        smallBox.setInnerLengthCm(BigDecimal.valueOf(30));
        smallBox.setInnerWidthCm(BigDecimal.valueOf(25));
        smallBox.setInnerHeightCm(BigDecimal.valueOf(20));
        smallBox.setTareWeightKg(BigDecimal.valueOf(0.3));
        smallBox.setMaxPayloadKg(BigDecimal.valueOf(10));
        smallBox.setUnitCostInr(BigDecimal.valueOf(25));

        CartonDefinitionEntity largeBox = new CartonDefinitionEntity();
        ReflectionTestUtils.setField(largeBox, "id", 2L);
        largeBox.setCartonCode("BOX-LG");
        largeBox.setInnerLengthCm(BigDecimal.valueOf(50));
        largeBox.setInnerWidthCm(BigDecimal.valueOf(40));
        largeBox.setInnerHeightCm(BigDecimal.valueOf(30));
        largeBox.setTareWeightKg(BigDecimal.valueOf(0.6));
        largeBox.setMaxPayloadKg(BigDecimal.valueOf(25));
        largeBox.setUnitCostInr(BigDecimal.valueOf(50));

        when(cartonRepo.findByActiveTrueOrderByUnitCostInrAsc()).thenReturn(List.of(smallBox, largeBox));
        AtomicLong planSeq = new AtomicLong(10);
        when(planRepo.save(any(CartonizationPlanEntity.class))).thenAnswer(inv -> {
            CartonizationPlanEntity p = inv.getArgument(0);
            if (p.getId() == null) ReflectionTestUtils.setField(p, "id", planSeq.incrementAndGet());
            return p;
        });
        when(boxRepo.save(any(CartonizationBoxEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        CartonizationPlanDetail detail = freightService.computeCartonizationPlan(
                new RunCartonizationRequest(
                        1L,
                        "SO-500",
                        5000,
                        List.of(new PackItemSpec(
                                "SKU-WIDGET",
                                6,
                                BigDecimal.valueOf(20),
                                BigDecimal.valueOf(15),
                                BigDecimal.valueOf(10),
                                BigDecimal.valueOf(1.5)
                        ))
                ),
                "packer@wms.demo"
        );

        CartonizationPlanEntity plan = (CartonizationPlanEntity) detail.plan();
        assertEquals(6, plan.getTotalUnits());
        assertTrue(plan.getTotalBoxes() >= 1);
        assertTrue(plan.getBillableWeightKg().doubleValue() > 0);

        CarrierRateCardEntity ground = new CarrierRateCardEntity();
        ReflectionTestUtils.setField(ground, "id", 21L);
        ground.setCarrierCode("DELV");
        ground.setCarrierName("Delhivery Ground");
        ground.setServiceTier(CarrierServiceTier.GROUND_ECONOMY);
        ground.setBaseChargeInr(BigDecimal.valueOf(100));
        ground.setPerKgRateInr(BigDecimal.valueOf(25));
        ground.setFuelSurchargePct(BigDecimal.valueOf(10));
        ground.setDimDivisor(5000);
        ground.setTransitDays(4);

        CarrierRateCardEntity air = new CarrierRateCardEntity();
        ReflectionTestUtils.setField(air, "id", 22L);
        air.setCarrierCode("BDART");
        air.setCarrierName("BlueDart Air");
        air.setServiceTier(CarrierServiceTier.AIR_PRIORITY);
        air.setBaseChargeInr(BigDecimal.valueOf(250));
        air.setPerKgRateInr(BigDecimal.valueOf(60));
        air.setFuelSurchargePct(BigDecimal.valueOf(15));
        air.setDimDivisor(5000);
        air.setTransitDays(1);

        when(planRepo.findById(plan.getId())).thenReturn(Optional.of(plan));
        when(rateCardRepo.findByOriginZoneAndDestinationZoneAndActiveTrue("HYD", "BOM"))
                .thenReturn(List.of(air, ground));
        when(boxRepo.findByPlanIdOrderByBoxSequenceAsc(plan.getId())).thenReturn(List.of());
        when(cartonRepo.findAll()).thenReturn(List.of(smallBox, largeBox));
        AtomicLong quoteSeq = new AtomicLong(300);
        when(quoteRepo.save(any(FreightQuoteEntity.class))).thenAnswer(inv -> {
            FreightQuoteEntity q = inv.getArgument(0);
            if (q.getId() == null) ReflectionTestUtils.setField(q, "id", quoteSeq.incrementAndGet());
            return q;
        });

        List<FreightQuoteEntity> quotes = freightService.rateShopForPlan(
                new RateShopRequest(plan.getId(), "HYD", "BOM"), "sales@wms.demo");

        assertEquals(2, quotes.size());
        assertEquals("Delhivery Ground", quotes.get(0).getCarrierName());
        assertTrue(quotes.get(0).getTotalFreightInr().compareTo(quotes.get(1).getTotalFreightInr()) < 0);
    }

    @Test
    void resolveExcursion_rejectsAlreadyDispositionedExcursion() {
        ThermalExcursionEntity closed = new ThermalExcursionEntity();
        ReflectionTestUtils.setField(closed, "id", 55L);
        closed.setState(ExcursionState.DISPOSITIONED_RELEASED);
        when(excursionRepo.findById(55L)).thenReturn(Optional.of(closed));

        assertThrows(ConflictException.class, () -> coldChainService.resolveExcursion(
                55L,
                new ResolveExcursionRequest(ExcursionState.DISPOSITIONED_SCRAPPED, "Duplicate"),
                "qa@wms.demo"
        ));
    }
}
