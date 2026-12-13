package com.wms.enums;

/**
 * Enumerations for automated cartonization, dimensional weight calculation,
 * carrier rate cards, and freight quote selection.
 */
public final class FreightPackagingEnums {

    private FreightPackagingEnums() {
    }

    public enum CartonType {
        CORRUGATED_SINGLE_WALL,
        DOUBLE_WALL_HEAVY,
        POLY_MAILER,
        INSULATED_COLD_BOX,
        EURO_PALLET_MASTER
    }

    public enum CarrierServiceTier {
        GROUND_ECONOMY,
        EXPRESS_NEXT_DAY,
        AIR_PRIORITY,
        LTL_PALLET_FREIGHT,
        TEMPERATURE_CONTROLLED_LINEHAUL
    }

    public enum PlanStatus {
        DRAFT,
        COMPUTED,
        PACKED,
        RATE_LOCKED
    }

    public enum QuoteStatus {
        QUOTED,
        SELECTED,
        BOOKED,
        EXPIRED
    }
}
