package com.wms.repository;

import com.wms.entity.ColdChainEntities.*;
import com.wms.enums.ColdChainEnums.ExcursionState;
import com.wms.enums.ColdChainEnums.HazmatClass;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repositories for Cold-Chain zone rules, sensor readings,
 * thermal excursions, and hazardous material permits.
 */
public class ColdChainRepositories {

    public interface TemperatureZoneRuleRepo extends JpaRepository<TemperatureZoneRuleEntity, Long> {
        Optional<TemperatureZoneRuleEntity> findByZoneCode(String zoneCode);
        List<TemperatureZoneRuleEntity> findByWarehouseIdOrderByZoneCodeAsc(Long warehouseId);
    }

    public interface SensorReadingRepo extends JpaRepository<SensorReadingEntity, Long> {
        List<SensorReadingEntity> findTop100ByOrderByRecordedAtDesc();
        List<SensorReadingEntity> findByZoneRuleIdOrderByRecordedAtDesc(Long zoneRuleId);
    }

    public interface ThermalExcursionRepo extends JpaRepository<ThermalExcursionEntity, Long> {
        List<ThermalExcursionEntity> findAllByOrderByDetectedAtDesc();
        List<ThermalExcursionEntity> findByStateIn(List<ExcursionState> states);
        Optional<ThermalExcursionEntity> findFirstByZoneRuleIdAndStateOrderByDetectedAtDesc(Long zoneRuleId, ExcursionState state);
    }

    public interface HazmatStoragePermitRepo extends JpaRepository<HazmatStoragePermitEntity, Long> {
        boolean existsByPermitNumber(String permitNumber);
        List<HazmatStoragePermitEntity> findByWarehouseIdOrderByValidUntilAsc(Long warehouseId);
        List<HazmatStoragePermitEntity> findByWarehouseIdAndHazmatClass(Long warehouseId, HazmatClass hazmatClass);
    }
}
