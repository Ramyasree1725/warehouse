package com.wms.dto;

import com.wms.dto.ColdChainDtos.*;
import com.wms.dto.CrossDockDtos.*;
import com.wms.dto.FreightPackagingDtos.*;
import com.wms.dto.KittingDtos.*;
import com.wms.dto.RmaInspectionDtos.*;
import com.wms.dto.SlottingDtos.*;
import com.wms.enums.ColdChainEnums.ThermalZoneBand;
import com.wms.enums.CrossDockEnums.CrossDockPriority;
import com.wms.enums.CrossDockEnums.StagingLaneType;
import com.wms.enums.FreightPackagingEnums.CartonType;
import com.wms.enums.KittingEnums.KittingWorkOrderType;
import com.wms.enums.RmaInspectionEnums.InspectionGrade;
import com.wms.enums.SlottingEnums.ErgonomicTier;
import com.wms.enums.SlottingEnums.SlottingStrategy;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExtendedDtosValidationTest {

    private static Validator validator;

    @BeforeAll
    static void initValidator() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @Test
    void crossDockDtos_validateRequiredFieldsAndRanges() {
        CreateStagingLaneRequest validLane = new CreateStagingLaneRequest(
                1L, "CD-L1", "Z1", StagingLaneType.FLOW_THROUGH_DIRECT,
                16, BigDecimal.valueOf(12000), false, "IN-1", "OUT-1");
        assertTrue(validator.validate(validLane).isEmpty());

        CreateStagingLaneRequest invalidLane = new CreateStagingLaneRequest(
                1L, " ", "Z1", StagingLaneType.FLOW_THROUGH_DIRECT,
                0, BigDecimal.valueOf(50), false, null, null);
        Set<ConstraintViolation<CreateStagingLaneRequest>> laneViolations = validator.validate(invalidLane);
        assertFalse(laneViolations.isEmpty());

        CreateCrossDockOrderRequest emptyLinesOrder = new CreateCrossDockOrderRequest(
                1L, "ASN-1", "LOAD-1", "D1", "D2", "Carrier",
                CrossDockPriority.STANDARD, LocalDateTime.now(), LocalDateTime.now().plusHours(2),
                null, List.of());
        assertFalse(validator.validate(emptyLinesOrder).isEmpty());
    }

    @Test
    void coldChainAndSlottingDtos_validatePhysicalBounds() {
        UpsertTemperatureZoneRuleRequest invalidHumidity = new UpsertTemperatureZoneRuleRequest(
                1L, "Z-COLD", ThermalZoneBand.CHILLED_PHARMA,
                BigDecimal.valueOf(2), BigDecimal.valueOf(8),
                BigDecimal.valueOf(-5), BigDecimal.valueOf(120),
                15, true, "SENS-1");
        assertFalse(validator.validate(invalidHumidity).isEmpty());

        UpsertBinDimensionSpecRequest validBin = new UpsertBinDimensionSpecRequest(
                1L, "A-01-01", "Z1", ErgonomicTier.GOLDEN_ZONE_WAIST,
                BigDecimal.valueOf(10), BigDecimal.valueOf(120),
                BigDecimal.valueOf(100), BigDecimal.valueOf(140),
                BigDecimal.valueOf(600), BigDecimal.valueOf(15), true);
        assertTrue(validator.validate(validBin).isEmpty());

        RunSlottingOptimizationRequest invalidMax = new RunSlottingOptimizationRequest(
                1L, SlottingStrategy.GOLDEN_ZONE_ERGONOMICS, 0);
        assertFalse(validator.validate(invalidMax).isEmpty());
    }

    @Test
    void freightRmaAndKittingDtos_validateNestedItemsAndAmounts() {
        UpsertCartonDefinitionRequest validCarton = new UpsertCartonDefinitionRequest(
                "BOX-10", CartonType.CORRUGATED_SINGLE_WALL,
                BigDecimal.valueOf(30), BigDecimal.valueOf(20), BigDecimal.valueOf(15),
                BigDecimal.valueOf(0.3), BigDecimal.valueOf(12), BigDecimal.valueOf(28), true);
        assertTrue(validator.validate(validCarton).isEmpty());

        RunCartonizationRequest invalidPack = new RunCartonizationRequest(
                1L, "SO-1", 5000,
                List.of(new PackItemSpec("SKU-1", 0, BigDecimal.ZERO, BigDecimal.TEN, BigDecimal.TEN, BigDecimal.ONE)));
        assertFalse(validator.validate(invalidPack).isEmpty());

        CreateRmaOrderRequest validRma = new CreateRmaOrderRequest(
                1L, "Cust-1", "SO-1", "Transit damage",
                List.of(new RmaItemInput(1L, 2, "SN-10")));
        assertTrue(validator.validate(validRma).isEmpty());

        GradeRmaItemRequest validGrade = new GradeRmaItemRequest(
                1L, InspectionGrade.GRADE_B_MINOR_COSMETIC, null, "Minor scuff", BigDecimal.TEN);
        assertTrue(validator.validate(validGrade).isEmpty());

        CreateKittingWorkOrderRequest invalidWo = new CreateKittingWorkOrderRequest(
                1L, 1L, KittingWorkOrderType.BUILD_TO_STOCK_KIT, 0, "ST-1", null);
        assertFalse(validator.validate(invalidWo).isEmpty());

        CreateKitBomRequest validBom = new CreateKitBomRequest(
                10L, "BOM-1", "v1.0", 10, BigDecimal.valueOf(25),
                List.of(new BomComponentInput(11L, 2, false)));
        assertTrue(validator.validate(validBom).isEmpty());
    }
}
