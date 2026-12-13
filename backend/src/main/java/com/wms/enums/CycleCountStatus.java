package com.wms.enums;

/**
 * Lifecycle states for warehouse cycle count plans and reconciliation runs.
 */
public enum CycleCountStatus {
    PLANNED,
    IN_PROGRESS,
    PENDING_APPROVAL,
    RECONCILED,
    CANCELLED
}
