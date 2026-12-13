package com.wms.enums;

/**
 * Domain enumerations governing cross-docking flow-through operations,
 * staging lane reservations, transfer execution, and exception escalation.
 */
public final class CrossDockEnums {

    private CrossDockEnums() {
    }

    public enum CrossDockOrderStatus {
        PLANNED,
        STAGING_ASSIGNED,
        RECEIVING_INBOUND,
        ALLOCATED,
        LOADING_OUTBOUND,
        DISPATCHED,
        PARTIALLY_COMPLETED,
        ON_HOLD,
        CANCELLED
    }

    public enum CrossDockPriority {
        STANDARD,
        EXPEDITED,
        CRITICAL_SLA,
        PERISHABLE_PRIORITY
    }

    public enum StagingLaneType {
        INBOUND_BREAKDOWN,
        OUTBOUND_CONSOLIDATION,
        FLOW_THROUGH_DIRECT,
        REFRIGERATED_STAGING,
        HAZMAT_ISOLATION
    }

    public enum StagingLaneStatus {
        AVAILABLE,
        RESERVED,
        OCCUPIED,
        MAINTENANCE_LOCKED
    }

    public enum CrossDockTaskStatus {
        QUEUED,
        IN_TRANSIT,
        STAGED,
        VERIFIED,
        EXCEPTION_FLAGGED,
        CANCELLED
    }

    public enum CrossDockExceptionCode {
        NONE,
        SHORT_SHIPPED_INBOUND,
        DAMAGED_ON_ARRIVAL,
        OUTBOUND_TRAILER_DELAYED,
        LANE_CAPACITY_EXCEEDED,
        TEMPERATURE_MISMATCH,
        DOCUMENTATION_MISMATCH
    }
}
