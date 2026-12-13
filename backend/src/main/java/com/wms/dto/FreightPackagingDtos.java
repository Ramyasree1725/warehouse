package com.wms.dto;

import com.wms.enums.FreightPackagingEnums.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;

/**
 * Request and response DTOs for Cartonization Simulation and Carrier Freight Rate Shopping.
 */
public final class FreightPackagingDtos {

    private FreightPackagingDtos() {
    }

    public record UpsertCartonDefinitionRequest(
            @NotBlank @Size(max = 40) String cartonCode,
            @NotNull CartonType cartonType,
            @NotNull @DecimalMin("5.0") BigDecimal innerLengthCm,
            @NotNull @DecimalMin("5.0") BigDecimal innerWidthCm,
            @NotNull @DecimalMin("2.0") BigDecimal innerHeightCm,
            @NotNull @DecimalMin("0.05") BigDecimal tareWeightKg,
            @NotNull @DecimalMin("0.5") BigDecimal maxPayloadKg,
            @NotNull @DecimalMin("1.0") BigDecimal unitCostInr,
            Boolean active
    ) {}

    public record PackItemSpec(
            @NotBlank String sku,
            @NotNull @Min(1) Integer quantity,
            @NotNull @DecimalMin("1.0") BigDecimal lengthCm,
            @NotNull @DecimalMin("1.0") BigDecimal widthCm,
            @NotNull @DecimalMin("1.0") BigDecimal heightCm,
            @NotNull @DecimalMin("0.01") BigDecimal unitWeightKg
    ) {}

    public record RunCartonizationRequest(
            @NotNull Long warehouseId,
            @NotBlank @Size(max = 80) String orderReference,
            @Min(1000) @Max(10000) Integer dimDivisor,
            @NotEmpty @Valid List<PackItemSpec> items
    ) {}

    public record CreateRateCardRequest(
            @NotBlank @Size(max = 40) String carrierCode,
            @NotBlank @Size(max = 120) String carrierName,
            @NotNull CarrierServiceTier serviceTier,
            @NotBlank @Size(max = 30) String originZone,
            @NotBlank @Size(max = 30) String destinationZone,
            @NotNull @DecimalMin("10.0") BigDecimal baseChargeInr,
            @NotNull @DecimalMin("1.0") BigDecimal perKgRateInr,
            @DecimalMin("0.0") @DecimalMax("50.0") BigDecimal fuelSurchargePct,
            @Min(1000) @Max(10000) Integer dimDivisor,
            @Min(1) @Max(30) Integer transitDays
    ) {}

    public record RateShopRequest(
            @NotNull Long planId,
            @NotBlank String originZone,
            @NotBlank String destinationZone
    ) {}

    public record CartonizationPlanDetail(
            Object plan,
            List<?> boxes,
            List<?> quotes
    ) {}
}
