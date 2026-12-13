package com.wms.dto;

import com.wms.enums.RmaInspectionEnums.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;

/**
 * Request and response DTOs for Reverse Logistics RMA Inspection,
 * Refurbishment Work Orders, and Vendor Recovery Claims.
 */
public final class RmaInspectionDtos {

    private RmaInspectionDtos() {
    }

    public record RmaItemInput(
            @NotNull Long productId,
            @NotNull @Min(1) Integer quantity,
            String serialNumber
    ) {}

    public record CreateRmaOrderRequest(
            @NotNull Long warehouseId,
            @NotBlank @Size(max = 120) String customerReference,
            String salesOrderReference,
            @NotBlank @Size(max = 250) String returnReason,
            @NotEmpty @Valid List<RmaItemInput> items
    ) {}

    public record GradeRmaItemRequest(
            @NotNull Long itemId,
            @NotNull InspectionGrade grade,
            DispositionAction overrideDisposition,
            String defectNotes,
            @DecimalMin("0.0") BigDecimal estimatedRepairCostInr
    ) {}

    public record CompleteRefurbishmentRequest(
            @NotNull RefurbishmentStatus targetStatus,
            @NotNull @DecimalMin("0.0") BigDecimal actualRepairCostInr,
            String technicianNotes
    ) {}

    public record CreateVendorClaimRequest(
            @NotNull Long supplierId,
            @NotNull Long rmaOrderId,
            @NotNull Long rmaItemId,
            @NotNull @DecimalMin("1.0") BigDecimal claimedAmountInr
    ) {}

    public record SettleVendorClaimRequest(
            @NotNull VendorClaimStatus status,
            @NotNull @DecimalMin("0.0") BigDecimal approvedAmountInr,
            String creditNoteReference
    ) {}

    public record RmaOverviewMetrics(
            long totalRmaOrders,
            long awaitingInspection,
            long openRefurbishments,
            long pendingVendorClaims,
            BigDecimal totalRecoveryValueInr,
            BigDecimal totalApprovedVendorCreditsInr
    ) {}

    public record RmaOrderDetailResponse(
            Object order,
            List<?> items,
            List<?> refurbishments,
            List<?> vendorClaims
    ) {}
}
