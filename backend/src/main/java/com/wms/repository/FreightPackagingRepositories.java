package com.wms.repository;

import com.wms.entity.FreightPackagingEntities.*;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repositories for CartonDefinition, CartonizationPlan,
 * CartonizationBox, CarrierRateCard, and FreightQuote entities.
 */
public class FreightPackagingRepositories {

    public interface CartonDefinitionRepo extends JpaRepository<CartonDefinitionEntity, Long> {
        Optional<CartonDefinitionEntity> findByCartonCode(String cartonCode);
        List<CartonDefinitionEntity> findByActiveTrueOrderByUnitCostInrAsc();
    }

    public interface CartonizationPlanRepo extends JpaRepository<CartonizationPlanEntity, Long> {
        List<CartonizationPlanEntity> findAllByOrderByCreatedAtDesc();
    }

    public interface CartonizationBoxRepo extends JpaRepository<CartonizationBoxEntity, Long> {
        List<CartonizationBoxEntity> findByPlanIdOrderByBoxSequenceAsc(Long planId);
    }

    public interface CarrierRateCardRepo extends JpaRepository<CarrierRateCardEntity, Long> {
        List<CarrierRateCardEntity> findByOriginZoneAndDestinationZoneAndActiveTrue(String originZone, String destinationZone);
        List<CarrierRateCardEntity> findByActiveTrueOrderByBaseChargeInrAsc();
    }

    public interface FreightQuoteRepo extends JpaRepository<FreightQuoteEntity, Long> {
        List<FreightQuoteEntity> findByPlanIdOrderByTotalFreightInrAsc(Long planId);
    }
}
