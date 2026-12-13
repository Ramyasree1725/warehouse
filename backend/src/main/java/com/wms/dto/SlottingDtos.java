package com.wms.dto;

import com.wms.enums.SlottingEnums.*;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Request and response DTO contracts for Warehouse Slotting Optimization.
 */
public final class SlottingDtos {

    private SlottingDtos() {
    }

    public record UpsertBinDimensionSpecRequest(
            @NotNull Long warehouseId,
            @NotBlank @Size(max = 50) String binCode,
            @NotBlank @Size(max = 30) String zoneCode,
            @NotNull ErgonomicTier ergonomicTier,
            @NotNull @DecimalMin("1.0") BigDecimal distanceFromPackMeters,
            @NotNull @DecimalMin("10.0") BigDecimal lengthCm,
            @NotNull @DecimalMin("10.0") BigDecimal widthCm,
            @NotNull @DecimalMin("10.0") BigDecimal heightCm,
            @NotNull @DecimalMin("10.0") BigDecimal maxWeightKg,
            @DecimalMin("0.0") @DecimalMax("100.0") BigDecimal occupiedVolumePct,
            Boolean pickFaceActive
    ) {}

    public record UpsertSlottingProfileRequest(
            @NotNull Long warehouseId,
            @NotNull Long productId,
            String currentBinCode,
            @NotNull @DecimalMin("0.0") BigDecimal dailyPickHits,
            @NotNull @DecimalMin("0.1") BigDecimal avgUnitsPerPick,
            @NotNull @DecimalMin("0.01") BigDecimal unitWeightKg,
            @NotNull @DecimalMin("1.0") BigDecimal unitVolumeCm3,
            XyzVariabilityClass xyzClass,
            String affinityGroup,
            Boolean heavyCrushableFlag
    ) {}

    public record RunSlottingOptimizationRequest(
            @NotNull Long warehouseId,
            @NotNull SlottingStrategy strategy,
            @Min(1) @Max(100) Integer maxRecommendations
    ) {}

    public record SlottingMatrixOverview(
            long totalBins,
            long totalProfiles,
            long pendingRecommendations,
            long appliedRecommendations,
            double goldenZoneACoveragePercent,
            double projectedDailyWalkSavingsMeters,
            Map<String, Long> abcXyzMatrixCounts
    ) {}
}
