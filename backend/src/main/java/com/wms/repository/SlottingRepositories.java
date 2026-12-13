package com.wms.repository;

import com.wms.entity.SlottingEntities.*;
import com.wms.enums.SlottingEnums.RecommendationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repositories for BinDimensionSpec, SlottingProfile,
 * SlottingRecommendation, and VelocitySnapshot entities.
 */
public class SlottingRepositories {

    public interface BinDimensionSpecRepo extends JpaRepository<BinDimensionSpecEntity, Long> {
        Optional<BinDimensionSpecEntity> findByBinCode(String binCode);
        List<BinDimensionSpecEntity> findByWarehouseIdOrderByDistanceFromPackMetersAsc(Long warehouseId);
    }

    public interface SlottingProfileRepo extends JpaRepository<SlottingProfileEntity, Long> {
        Optional<SlottingProfileEntity> findByWarehouseIdAndProductId(Long warehouseId, Long productId);
        List<SlottingProfileEntity> findByWarehouseIdOrderByDailyPickHitsDesc(Long warehouseId);
    }

    public interface SlottingRecommendationRepo extends JpaRepository<SlottingRecommendationEntity, Long> {
        List<SlottingRecommendationEntity> findAllByOrderByCreatedAtDesc();
        List<SlottingRecommendationEntity> findByWarehouseIdAndStatusOrderByEstimatedDailyMetersSavedDesc(
                Long warehouseId, RecommendationStatus status);
    }

    public interface VelocitySnapshotRepo extends JpaRepository<VelocitySnapshotEntity, Long> {
        List<VelocitySnapshotEntity> findByWarehouseIdOrderBySnapshotDateDesc(Long warehouseId);
    }
}
