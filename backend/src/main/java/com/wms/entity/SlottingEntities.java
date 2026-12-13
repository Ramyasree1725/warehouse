package com.wms.entity;

import com.wms.enums.SlottingEnums.*;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * JPA entities for physical bin dimension profiles, SKU slotting affinity rules,
 * historical velocity snapshots, and actionable bin-relocation recommendations.
 */
public class SlottingEntities {

    @Entity(name = "BinDimensionSpec")
    @Table(name = "sl_bin_specs")
    public static class BinDimensionSpecEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "warehouse_id", nullable = false)
        private Long warehouseId;

        @Column(name = "bin_code", nullable = false, unique = true, length = 50)
        private String binCode;

        @Column(name = "zone_code", nullable = false, length = 30)
        private String zoneCode;

        @Enumerated(EnumType.STRING)
        @Column(name = "ergonomic_tier", nullable = false, length = 35)
        private ErgonomicTier ergonomicTier = ErgonomicTier.GOLDEN_ZONE_WAIST;

        @Column(name = "distance_from_pack_meters", precision = 8, scale = 2, nullable = false)
        private BigDecimal distanceFromPackMeters = BigDecimal.valueOf(25.0);

        @Column(name = "length_cm", precision = 8, scale = 2, nullable = false)
        private BigDecimal lengthCm = BigDecimal.valueOf(120.0);

        @Column(name = "width_cm", precision = 8, scale = 2, nullable = false)
        private BigDecimal widthCm = BigDecimal.valueOf(100.0);

        @Column(name = "height_cm", precision = 8, scale = 2, nullable = false)
        private BigDecimal heightCm = BigDecimal.valueOf(150.0);

        @Column(name = "max_weight_kg", precision = 10, scale = 2, nullable = false)
        private BigDecimal maxWeightKg = BigDecimal.valueOf(1000.0);

        @Column(name = "occupied_volume_pct", precision = 5, scale = 2, nullable = false)
        private BigDecimal occupiedVolumePct = BigDecimal.ZERO;

        @Column(name = "pick_face_active", nullable = false)
        private Boolean pickFaceActive = true;

        public Long getId() { return id; }
        public Long getWarehouseId() { return warehouseId; }
        public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }
        public String getBinCode() { return binCode; }
        public void setBinCode(String binCode) { this.binCode = binCode; }
        public String getZoneCode() { return zoneCode; }
        public void setZoneCode(String zoneCode) { this.zoneCode = zoneCode; }
        public ErgonomicTier getErgonomicTier() { return ergonomicTier; }
        public void setErgonomicTier(ErgonomicTier ergonomicTier) { this.ergonomicTier = ergonomicTier; }
        public BigDecimal getDistanceFromPackMeters() { return distanceFromPackMeters; }
        public void setDistanceFromPackMeters(BigDecimal distanceFromPackMeters) { this.distanceFromPackMeters = distanceFromPackMeters; }
        public BigDecimal getLengthCm() { return lengthCm; }
        public void setLengthCm(BigDecimal lengthCm) { this.lengthCm = lengthCm; }
        public BigDecimal getWidthCm() { return widthCm; }
        public void setWidthCm(BigDecimal widthCm) { this.widthCm = widthCm; }
        public BigDecimal getHeightCm() { return heightCm; }
        public void setHeightCm(BigDecimal heightCm) { this.heightCm = heightCm; }
        public BigDecimal getMaxWeightKg() { return maxWeightKg; }
        public void setMaxWeightKg(BigDecimal maxWeightKg) { this.maxWeightKg = maxWeightKg; }
        public BigDecimal getOccupiedVolumePct() { return occupiedVolumePct; }
        public void setOccupiedVolumePct(BigDecimal occupiedVolumePct) { this.occupiedVolumePct = occupiedVolumePct; }
        public Boolean getPickFaceActive() { return pickFaceActive; }
        public void setPickFaceActive(Boolean pickFaceActive) { this.pickFaceActive = pickFaceActive; }
    }

    @Entity(name = "SlottingProfile")
    @Table(name = "sl_sku_profiles", uniqueConstraints = @UniqueConstraint(columnNames = {"warehouse_id", "product_id"}))
    public static class SlottingProfileEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "warehouse_id", nullable = false)
        private Long warehouseId;

        @Column(name = "product_id", nullable = false)
        private Long productId;

        @Column(name = "sku", nullable = false, length = 60)
        private String sku;

        @Column(name = "current_bin_code", length = 50)
        private String currentBinCode;

        @Enumerated(EnumType.STRING)
        @Column(name = "abc_class", nullable = false, length = 30)
        private AbcVelocityClass abcClass = AbcVelocityClass.B_MEDIUM_MOVER;

        @Enumerated(EnumType.STRING)
        @Column(name = "xyz_class", nullable = false, length = 30)
        private XyzVariabilityClass xyzClass = XyzVariabilityClass.X_UNIFORM_DEMAND;

        @Column(name = "daily_pick_hits", precision = 10, scale = 2, nullable = false)
        private BigDecimal dailyPickHits = BigDecimal.valueOf(5.0);

        @Column(name = "avg_units_per_pick", precision = 10, scale = 2, nullable = false)
        private BigDecimal avgUnitsPerPick = BigDecimal.valueOf(2.0);

        @Column(name = "unit_weight_kg", precision = 8, scale = 3, nullable = false)
        private BigDecimal unitWeightKg = BigDecimal.valueOf(1.25);

        @Column(name = "unit_volume_cm3", precision = 12, scale = 2, nullable = false)
        private BigDecimal unitVolumeCm3 = BigDecimal.valueOf(2400.0);

        @Column(name = "affinity_group", length = 60)
        private String affinityGroup;

        @Column(name = "heavy_crushable_flag", nullable = false)
        private Boolean heavyCrushableFlag = false;

        @Column(name = "updated_at", nullable = false)
        private LocalDateTime updatedAt = LocalDateTime.now();

        public Long getId() { return id; }
        public Long getWarehouseId() { return warehouseId; }
        public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }
        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        public String getSku() { return sku; }
        public void setSku(String sku) { this.sku = sku; }
        public String getCurrentBinCode() { return currentBinCode; }
        public void setCurrentBinCode(String currentBinCode) { this.currentBinCode = currentBinCode; }
        public AbcVelocityClass getAbcClass() { return abcClass; }
        public void setAbcClass(AbcVelocityClass abcClass) { this.abcClass = abcClass; }
        public XyzVariabilityClass getXyzClass() { return xyzClass; }
        public void setXyzClass(XyzVariabilityClass xyzClass) { this.xyzClass = xyzClass; }
        public BigDecimal getDailyPickHits() { return dailyPickHits; }
        public void setDailyPickHits(BigDecimal dailyPickHits) { this.dailyPickHits = dailyPickHits; }
        public BigDecimal getAvgUnitsPerPick() { return avgUnitsPerPick; }
        public void setAvgUnitsPerPick(BigDecimal avgUnitsPerPick) { this.avgUnitsPerPick = avgUnitsPerPick; }
        public BigDecimal getUnitWeightKg() { return unitWeightKg; }
        public void setUnitWeightKg(BigDecimal unitWeightKg) { this.unitWeightKg = unitWeightKg; }
        public BigDecimal getUnitVolumeCm3() { return unitVolumeCm3; }
        public void setUnitVolumeCm3(BigDecimal unitVolumeCm3) { this.unitVolumeCm3 = unitVolumeCm3; }
        public String getAffinityGroup() { return affinityGroup; }
        public void setAffinityGroup(String affinityGroup) { this.affinityGroup = affinityGroup; }
        public Boolean getHeavyCrushableFlag() { return heavyCrushableFlag; }
        public void setHeavyCrushableFlag(Boolean heavyCrushableFlag) { this.heavyCrushableFlag = heavyCrushableFlag; }
        public LocalDateTime getUpdatedAt() { return updatedAt; }
        public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    }

    @Entity(name = "SlottingRecommendation")
    @Table(name = "sl_recommendations")
    public static class SlottingRecommendationEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "recommendation_code", nullable = false, unique = true, length = 60)
        private String recommendationCode;

        @Column(name = "warehouse_id", nullable = false)
        private Long warehouseId;

        @Column(name = "product_id", nullable = false)
        private Long productId;

        @Column(name = "sku", nullable = false, length = 60)
        private String sku;

        @Column(name = "from_bin_code", length = 50)
        private String fromBinCode;

        @Column(name = "recommended_bin_code", nullable = false, length = 50)
        private String recommendedBinCode;

        @Enumerated(EnumType.STRING)
        @Column(nullable = false, length = 40)
        private SlottingStrategy strategy = SlottingStrategy.TRAVEL_DISTANCE_MINIMIZATION;

        @Enumerated(EnumType.STRING)
        @Column(nullable = false, length = 30)
        private RecommendationStatus status = RecommendationStatus.PROPOSED;

        @Column(name = "estimated_daily_meters_saved", precision = 10, scale = 2, nullable = false)
        private BigDecimal estimatedDailyMetersSaved = BigDecimal.ZERO;

        @Column(name = "ergonomic_score_gain", precision = 6, scale = 2, nullable = false)
        private BigDecimal ergonomicScoreGain = BigDecimal.ZERO;

        @Column(name = "rationale", length = 400)
        private String rationale;

        @Column(name = "created_at", nullable = false)
        private LocalDateTime createdAt = LocalDateTime.now();

        @Column(name = "applied_at")
        private LocalDateTime appliedAt;

        @Column(name = "approved_by", length = 150)
        private String approvedBy;

        public Long getId() { return id; }
        public String getRecommendationCode() { return recommendationCode; }
        public void setRecommendationCode(String recommendationCode) { this.recommendationCode = recommendationCode; }
        public Long getWarehouseId() { return warehouseId; }
        public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }
        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        public String getSku() { return sku; }
        public void setSku(String sku) { this.sku = sku; }
        public String getFromBinCode() { return fromBinCode; }
        public void setFromBinCode(String fromBinCode) { this.fromBinCode = fromBinCode; }
        public String getRecommendedBinCode() { return recommendedBinCode; }
        public void setRecommendedBinCode(String recommendedBinCode) { this.recommendedBinCode = recommendedBinCode; }
        public SlottingStrategy getStrategy() { return strategy; }
        public void setStrategy(SlottingStrategy strategy) { this.strategy = strategy; }
        public RecommendationStatus getStatus() { return status; }
        public void setStatus(RecommendationStatus status) { this.status = status; }
        public BigDecimal getEstimatedDailyMetersSaved() { return estimatedDailyMetersSaved; }
        public void setEstimatedDailyMetersSaved(BigDecimal estimatedDailyMetersSaved) { this.estimatedDailyMetersSaved = estimatedDailyMetersSaved; }
        public BigDecimal getErgonomicScoreGain() { return ergonomicScoreGain; }
        public void setErgonomicScoreGain(BigDecimal ergonomicScoreGain) { this.ergonomicScoreGain = ergonomicScoreGain; }
        public String getRationale() { return rationale; }
        public void setRationale(String rationale) { this.rationale = rationale; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
        public LocalDateTime getAppliedAt() { return appliedAt; }
        public void setAppliedAt(LocalDateTime appliedAt) { this.appliedAt = appliedAt; }
        public String getApprovedBy() { return approvedBy; }
        public void setApprovedBy(String approvedBy) { this.approvedBy = approvedBy; }
    }

    @Entity(name = "VelocitySnapshot")
    @Table(name = "sl_velocity_snapshots")
    public static class VelocitySnapshotEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "warehouse_id", nullable = false)
        private Long warehouseId;

        @Column(name = "snapshot_date", nullable = false)
        private LocalDate snapshotDate;

        @Column(name = "total_skus_evaluated", nullable = false)
        private Integer totalSkusEvaluated;

        @Column(name = "a_class_count", nullable = false)
        private Integer aClassCount;

        @Column(name = "b_class_count", nullable = false)
        private Integer bClassCount;

        @Column(name = "c_class_count", nullable = false)
        private Integer cClassCount;

        @Column(name = "golden_zone_a_coverage_pct", precision = 5, scale = 2, nullable = false)
        private BigDecimal goldenZoneACoveragePct;

        @Column(name = "estimated_daily_walk_saved_meters", precision = 12, scale = 2, nullable = false)
        private BigDecimal estimatedDailyWalkSavedMeters;

        public Long getId() { return id; }
        public Long getWarehouseId() { return warehouseId; }
        public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }
        public LocalDate getSnapshotDate() { return snapshotDate; }
        public void setSnapshotDate(LocalDate snapshotDate) { this.snapshotDate = snapshotDate; }
        public Integer getTotalSkusEvaluated() { return totalSkusEvaluated; }
        public void setTotalSkusEvaluated(Integer totalSkusEvaluated) { this.totalSkusEvaluated = totalSkusEvaluated; }
        public Integer getAClassCount() { return aClassCount; }
        public void setAClassCount(Integer aClassCount) { this.aClassCount = aClassCount; }
        public Integer getBClassCount() { return bClassCount; }
        public void setBClassCount(Integer bClassCount) { this.bClassCount = bClassCount; }
        public Integer getCClassCount() { return cClassCount; }
        public void setCClassCount(Integer cClassCount) { this.cClassCount = cClassCount; }
        public BigDecimal getGoldenZoneACoveragePct() { return goldenZoneACoveragePct; }
        public void setGoldenZoneACoveragePct(BigDecimal goldenZoneACoveragePct) { this.goldenZoneACoveragePct = goldenZoneACoveragePct; }
        public BigDecimal getEstimatedDailyWalkSavedMeters() { return estimatedDailyWalkSavedMeters; }
        public void setEstimatedDailyWalkSavedMeters(BigDecimal estimatedDailyWalkSavedMeters) { this.estimatedDailyWalkSavedMeters = estimatedDailyWalkSavedMeters; }
    }
}
