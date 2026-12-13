package com.wms.enums;

/**
 * Enumerations for reverse-logistics RMA inspection grading, disposition routing,
 * refurbishment work orders, and supplier warranty recovery claims.
 */
public final class RmaInspectionEnums {

    private RmaInspectionEnums() {
    }

    public enum RmaOrderStatus {
        AWAITING_RECEIPT,
        RECEIVED_AT_DOCK,
        IN_INSPECTION,
        DISPOSITIONED,
        CLOSED
    }

    public enum InspectionGrade {
        GRADE_A_NEW_SEALED,
        GRADE_B_MINOR_COSMETIC,
        GRADE_C_REFURBISHABLE,
        GRADE_D_DEFECTIVE_SCRAP
    }

    public enum DispositionAction {
        PENDING,
        RESTOCK_PRIME_BIN,
        REPACK_OUTLET_GRADE_B,
        ROUTE_TO_REFURBISHMENT,
        VENDOR_RTV_CLAIM,
        LIQUIDATE_OR_SCRAP
    }

    public enum RefurbishmentStatus {
        OPEN,
        PARTS_ALLOCATED,
        IN_REPAIR,
        QA_PASSED,
        FAILED_TO_SCRAP
    }

    public enum VendorClaimStatus {
        DRAFT,
        SUBMITTED_TO_VENDOR,
        APPROVED_CREDIT_NOTE,
        PARTIAL_SETTLEMENT,
        REJECTED
    }
}
