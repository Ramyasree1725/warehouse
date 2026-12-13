package com.wms.enums;

/**
 * Enumerations for cold-chain environmental monitoring, thermal excursions,
 * Mean Kinetic Temperature (MKT) thresholds, and hazardous material storage permits.
 */
public final class ColdChainEnums {

    private ColdChainEnums() {
    }

    public enum ThermalZoneBand {
        CRYOGENIC_ULTRA_LOW,
        DEEP_FROZEN,
        CHILLED_PHARMA,
        CONTROLLED_AMBIENT,
        DRY_AMBIENT
    }

    public enum SensorStatus {
        ONLINE,
        CALIBRATION_DUE,
        SIGNAL_LOST,
        DECOMMISSIONED
    }

    public enum ExcursionSeverity {
        MINOR_WARNING,
        MAJOR_BREACH,
        CRITICAL_SPOILAGE_RISK
    }

    public enum ExcursionState {
        OPEN,
        ACKNOWLEDGED,
        QUARANTINED,
        DISPOSITIONED_RELEASED,
        DISPOSITIONED_SCRAPPED
    }

    public enum HazmatClass {
        NONE,
        CLASS_2_GASES,
        CLASS_3_FLAMMABLE_LIQUID,
        CLASS_4_FLAMMABLE_SOLID,
        CLASS_5_OXIDIZER,
        CLASS_6_TOXIC,
        CLASS_8_CORROSIVE,
        CLASS_9_LITHIUM_BATTERIES
    }

    public enum PermitComplianceState {
        ACTIVE,
        EXPIRING_SOON,
        EXPIRED,
        SUSPENDED
    }
}
