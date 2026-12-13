package com.wms.enums;

/**
 * Enumerations for Light-Manufacturing Kitting, Bill-of-Materials (BOM) assembly,
 * de-kitting, and Value-Added Services (VAS) fulfillment workflows.
 */
public final class KittingEnums {

    private KittingEnums() {
    }

    public enum BomStatus {
        DRAFT,
        ACTIVE,
        DEPRECATED
    }

    public enum KittingWorkOrderType {
        BUILD_TO_STOCK_KIT,
        BUILD_TO_ORDER_KIT,
        DEKIT_DISASSEMBLY
    }

    public enum KittingWorkOrderStatus {
        PLANNED,
        COMPONENTS_ALLOCATED,
        IN_ASSEMBLY,
        QA_COMPLETED,
        CANCELLED
    }

    public enum VasServiceType {
        RETAIL_BARCODE_LABELING,
        GIFT_WRAPPING_INSERT,
        SHRINK_WRAP_BUNDLE,
        CUSTOM_EXPORT_STICKERING,
        PRE_RETAIL_HANGTAGGING
    }

    public enum VasTaskStatus {
        QUEUED,
        IN_PROGRESS,
        COMPLETED,
        CANCELLED
    }
}
