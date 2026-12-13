package com.wms.dto;

import com.wms.enums.KittingEnums.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;

/**
 * Request and response DTOs for Kitting BOMs, Assembly Work Orders, and VAS tasks.
 */
public final class KittingDtos {

    private KittingDtos() {
    }

    public record BomComponentInput(
            @NotNull Long componentProductId,
            @NotNull @Min(1) Integer qtyPerKit,
            Boolean isOptional
    ) {}

    public record CreateKitBomRequest(
            @NotNull Long kitProductId,
            @NotBlank @Size(max = 60) String bomCode,
            @Size(max = 20) String versionTag,
            @Min(1) Integer standardLaborMinutes,
            @DecimalMin("0.0") BigDecimal assemblyFeeInr,
            @NotEmpty @Valid List<BomComponentInput> components
    ) {}

    public record CreateKittingWorkOrderRequest(
            @NotNull Long warehouseId,
            @NotNull Long bomId,
            @NotNull KittingWorkOrderType orderType,
            @NotNull @Min(1) Integer targetKitQty,
            String stationCode,
            String assignedLead
    ) {}

    public record CompleteKittingWorkOrderRequest(
            @NotNull @Min(1) Integer completedKitQty
    ) {}

    public record CreateVasTaskRequest(
            @NotNull Long warehouseId,
            @NotBlank @Size(max = 80) String referenceOrder,
            @NotNull VasServiceType serviceType,
            @NotNull @Min(1) Integer unitsToProcess,
            @NotNull @DecimalMin("0.5") BigDecimal unitFeeInr,
            String instructions
    ) {}

    public record KitBomDetailResponse(
            Object bom,
            List<?> components
    ) {}

    public record KittingOverviewMetrics(
            long activeBoms,
            long openWorkOrders,
            long completedWorkOrders,
            long pendingVasTasks,
            BigDecimal totalVasRevenueInr
    ) {}
}
