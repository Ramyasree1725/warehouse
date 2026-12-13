package com.wms.dto;

import com.wms.enums.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Request and response DTOs for enterprise WMS operations and analytics endpoints.
 */
public class EnterpriseDtos {

    // --- Cycle Count ---
    public record CreateCycleCountRequest(
            @NotNull Long warehouseId,
            String zoneCode,
            LocalDate scheduledDate,
            String assignedCounter,
            Boolean blindCount,
            List<Long> productIds,
            String notes
    ) {}

    public record CycleCountLineInput(
            @NotNull Long lineId,
            @NotNull @Min(0) Integer countedQty,
            String discrepancyReason
    ) {}

    public record SubmitCycleCountRequest(
            @NotEmpty List<CycleCountLineInput> lines
    ) {}

    public record CycleCountPlanSummary(
            Long id,
            String planCode,
            Long warehouseId,
            String zoneCode,
            LocalDate scheduledDate,
            CycleCountStatus status,
            String assignedCounter,
            Boolean blindCount,
            Integer totalLines,
            Integer countedLines,
            Integer totalVarianceUnits,
            BigDecimal totalVarianceValue,
            LocalDateTime createdAt,
            LocalDateTime reconciledAt
    ) {}

    // --- Wave Picking & Directed Putaway ---
    public record CreateWaveRequest(
            @NotNull Long warehouseId,
            @NotEmpty List<Long> salesOrderIds,
            String priorityLevel,
            String assignedPicker
    ) {}

    public record PickLineConfirmRequest(
            @NotNull Long lineId,
            @NotNull @Min(0) Integer pickedQty
    ) {}

    public record CreatePutawayRequest(
            @NotNull Long warehouseId,
            @NotNull Long productId,
            Long targetBinId,
            @NotNull @Min(1) Integer quantity,
            String sourceReference,
            String assignedTo
    ) {}

    // --- Yard, Dock & Manifest ---
    public record CreateDockDoorRequest(
            @NotNull Long warehouseId,
            @NotBlank String doorCode,
            String doorType,
            Boolean supportsReefer
    ) {}

    public record ScheduleDockAppointmentRequest(
            @NotNull Long dockDoorId,
            @NotBlank String direction,
            @NotBlank String carrierName,
            String trailerNumber,
            String driverName,
            String referenceNumber,
            @NotNull LocalDateTime windowStart,
            @NotNull LocalDateTime windowEnd
    ) {}

    public record CreateManifestRequest(
            @NotNull Long warehouseId,
            @NotBlank String carrierName,
            String vehicleNumber,
            @NotNull @Min(0) Integer shipmentCount,
            @NotNull BigDecimal totalWeightKg
    ) {}

    // --- Quality Holds, Reorder Policies & Alerts ---
    public record CreateQualityHoldRequest(
            @NotNull Long warehouseId,
            @NotNull Long productId,
            String batchNumber,
            @NotNull @Min(1) Integer quantity,
            @NotBlank String reason
    ) {}

    public record ResolveQualityHoldRequest(
            @NotNull QualityHoldStatus targetStatus,
            String inspectorNotes
    ) {}

    public record UpsertReorderPolicyRequest(
            @NotNull Long warehouseId,
            @NotNull Long productId,
            @NotNull @Min(0) Integer safetyStock,
            @NotNull @Min(0) Integer reorderPoint,
            @NotNull @Min(1) Integer maxStockLevel,
            @NotNull @Min(1) Integer leadTimeDays,
            @NotNull BigDecimal avgDailyDemand,
            Long preferredSupplierId,
            Boolean autoReplenish
    ) {}

    // --- Analytics Projections ---
    public record AbcSkuMetric(
            Long productId,
            String sku,
            String productName,
            String categoryName,
            Integer totalUnits,
            BigDecimal inventoryValue,
            double valueSharePercent,
            double cumulativeSharePercent,
            AbcClassification classification
    ) {}

    public record AbcSummaryReport(
            int totalEvaluatedSkus,
            BigDecimal totalInventoryValue,
            int classACount,
            int classBCount,
            int classCCount,
            List<AbcSkuMetric> items
    ) {}

    public record ReplenishmentRecommendation(
            Long warehouseId,
            String warehouseCode,
            Long productId,
            String sku,
            String productName,
            Integer availableToPromise,
            Integer reorderPoint,
            Integer safetyStock,
            Integer economicOrderQty,
            Integer suggestedOrderQty,
            double estimatedDaysOfCover,
            String urgency
    ) {}

    public record BinSlottingRecommendation(
            Long warehouseId,
            String warehouseCode,
            String binCode,
            Integer maxCapacity,
            Integer currentUnits,
            double utilizationPercent,
            String loadStatus,
            String recommendation
    ) {}

    public record StockAgingBucket(
            String bucketLabel,
            int skuCount,
            long totalUnits,
            BigDecimal valuation
    ) {}

    public record SupplyChainKpiSnapshot(
            double orderFillRatePercent,
            double onTimeDispatchPercent,
            double inventoryTurnoverRatio,
            double cycleAccuracyPercent,
            double dockUtilizationPercent,
            long activeQualityHolds,
            long openOperationalAlerts,
            BigDecimal totalQuarantinedValue
    ) {}
}
