package com.wms.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Request and response DTOs for billing, labor productivity, shipment milestones,
 * compliance checklists, automation rules, and lot/serial traceability.
 */
public class ExtendedEnterpriseDtos {

    // --- Billing & Labor ---
    public record UpsertFeePolicyRequest(
            @NotNull Long warehouseId,
            @NotNull BigDecimal dailyUnitRate,
            @NotNull BigDecimal inboundHandlingFee,
            @NotNull BigDecimal outboundPickFee,
            @NotNull BigDecimal taxRatePercent
    ) {}

    public record GenerateInvoiceRequest(
            @NotNull Long warehouseId,
            @NotNull LocalDate periodStart,
            @NotNull LocalDate periodEnd,
            @Min(0) Integer inboundTransactions,
            @Min(0) Integer outboundTransactions
    ) {}

    public record LogLaborShiftRequest(
            @NotNull Long warehouseId,
            @NotBlank String staffEmail,
            LocalDate shiftDate,
            @NotBlank String taskArea,
            @NotNull BigDecimal hoursWorked,
            @NotNull @Min(0) Integer unitsProcessed,
            @Min(0) Integer errorCount
    ) {}

    // --- Shipment Milestones, Compliance & Automation ---
    public record RecordTrackingEventRequest(
            @NotBlank String trackingNumber,
            Long salesOrderId,
            @NotBlank String milestone,
            @NotBlank String facilityLocation,
            String remarks
    ) {}

    public record CreateComplianceChecklistRequest(
            @NotNull Long warehouseId,
            @NotBlank String auditDomain,
            @NotBlank String title,
            @NotNull @Min(0) @Max(100) Integer scorePercent,
            String findings
    ) {}

    public record UpsertAutomationRuleRequest(
            @NotBlank String ruleCode,
            @NotBlank String name,
            @NotBlank String triggerEvent,
            @NotBlank String conditionExpr,
            @NotBlank String actionType,
            Boolean enabled
    ) {}

    // --- Lot & Serial Traceability ---
    public record RegisterLotRequest(
            @NotBlank String lotNumber,
            @NotNull Long warehouseId,
            @NotNull Long productId,
            Long supplierId,
            LocalDate manufacturedDate,
            LocalDate expiryDate,
            @NotNull @Min(1) Integer receivedQty,
            List<String> serialNumbers
    ) {}

    public record AllocateSerialRequest(
            @NotBlank String serialNumber,
            @NotNull Long salesOrderId
    ) {}

    public record IssueRecallRequest(
            @NotBlank String lotNumber,
            @NotBlank String severity,
            @NotBlank String reason
    ) {}
}
