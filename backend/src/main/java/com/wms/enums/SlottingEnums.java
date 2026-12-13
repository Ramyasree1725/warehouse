package com.wms.enums;

/**
 * Enumerations for warehouse slotting optimization, ABC-XYZ demand velocity segmentation,
 * ergonomic pick-height tiers, and relocation recommendation lifecycle.
 */
public final class SlottingEnums {

    private SlottingEnums() {
    }

    public enum AbcVelocityClass {
        A_FAST_MOVER,
        B_MEDIUM_MOVER,
        C_SLOW_MOVER
    }

    public enum XyzVariabilityClass {
        X_UNIFORM_DEMAND,
        Y_SEASONAL_MODERATE,
        Z_ERRATIC_SPIKE
    }

    public enum ErgonomicTier {
        GOLDEN_ZONE_WAIST,
        FLOOR_HEAVY_PALLET,
        EYE_LEVEL_LIGHT,
        HIGH_BAY_RESERVE
    }

    public enum SlottingStrategy {
        TRAVEL_DISTANCE_MINIMIZATION,
        GOLDEN_ZONE_ERGONOMICS,
        FAMILY_GROUPING_AFFINITY,
        CUBE_UTILIZATION_MAX
    }

    public enum RecommendationStatus {
        PROPOSED,
        APPROVED,
        IN_EXECUTION,
        APPLIED,
        REJECTED
    }
}
