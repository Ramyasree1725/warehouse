package com.wms.dto;

import com.wms.enums.CrossDockEnums.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Request and response DTO contracts for Cross-Docking and Flow-Through operations.
 */
public final class CrossDockDtos {

    private CrossDockDtos() {
    }

    public record CreateStagingLaneRequest(
            @NotNull Long warehouseId,
            @NotBlank @Size(max = 40) String laneCode,
            @NotBlank @Size(max = 30) String zoneCode,
            @NotNull StagingLaneType laneType,
            @NotNull @Min(1) @Max(500) Integer maxPalletCapacity,
            @NotNull @DecimalMin("100.0") BigDecimal maxWeightKg,
            Boolean supportsColdChain,
            String linkedInboundDoor,
            String linkedOutboundDoor
    ) {}

    public record UpdateLaneStatusRequest(
            @NotNull StagingLaneStatus status
    ) {}

    public record CrossDockLineInput(
            @NotNull Long productId,
            @NotNull @Min(1) Integer expectedQty,
            @Min(1) Integer palletCount,
            @DecimalMin("0.01") BigDecimal unitWeightKg,
            String destinationCustomerCode,
            String lotCode
    ) {}

    public record CreateCrossDockOrderRequest(
            @NotNull Long warehouseId,
            @NotBlank @Size(max = 80) String inboundReference,
            @NotBlank @Size(max = 80) String outboundReference,
            String inboundDoorCode,
            String outboundDoorCode,
            String carrierName,
            CrossDockPriority priority,
            @NotNull LocalDateTime expectedArrivalAt,
            @NotNull LocalDateTime targetDispatchAt,
            String notes,
            @NotEmpty @Valid List<CrossDockLineInput> lines
    ) {}

    public record AssignStagingLaneRequest(
            @NotNull Long stagingLaneId
    ) {}

    public record ReceiveLineScanRequest(
            @NotNull Long lineId,
            @NotNull @Min(0) Integer receivedQty,
            @Min(0) Integer damagedQty,
            @NotBlank String handlingUnitLpn,
            String assignedOperator
    ) {}

    public record LoadOutboundLineRequest(
            @NotNull Long lineId,
            @NotNull @Min(1) Integer loadedQty
    ) {}

    public record FlagCrossDockExceptionRequest(
            @NotNull CrossDockExceptionCode exceptionCode,
            @NotBlank @Size(max = 500) String reason
    ) {}

    public record CrossDockSummaryMetrics(
            long totalOrders,
            long activeOrders,
            long dispatchedOrders,
            long onHoldOrders,
            long availableLanes,
            long occupiedLanes,
            double averageTurnaroundMinutes,
            double slaCompliancePercent,
            long pendingTransferTasks
    ) {}

    public record CrossDockOrderDetailResponse(
            Long id,
            String orderCode,
            Long warehouseId,
            String inboundReference,
            String outboundReference,
            String inboundDoorCode,
            String outboundDoorCode,
            Long stagingLaneId,
            String carrierName,
            CrossDockPriority priority,
            CrossDockOrderStatus status,
            CrossDockExceptionCode exceptionCode,
            LocalDateTime expectedArrivalAt,
            LocalDateTime targetDispatchAt,
            LocalDateTime actualArrivalAt,
            LocalDateTime dispatchedAt,
            Integer totalPallets,
            BigDecimal totalWeightKg,
            double fulfillmentPercent,
            List<?> lines,
            List<?> tasks
    ) {}
}
