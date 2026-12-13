package com.wms.service;

import com.wms.dto.SlottingDtos.*;
import com.wms.entity.CatalogInventoryEntities.ProductEntity;
import com.wms.entity.SlottingEntities.*;
import com.wms.enums.SlottingEnums.*;
import com.wms.exception.WmsExceptions.BadRequestException;
import com.wms.exception.WmsExceptions.ConflictException;
import com.wms.exception.WmsExceptions.ResourceNotFoundException;
import com.wms.repository.SlottingRepositories.*;
import com.wms.repository.WmsRepositories.ProductRepo;
import com.wms.repository.WmsRepositories.WarehouseRepo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Computes ABC-XYZ velocity classification, evaluates physical bin dimension/weight compatibility,
 * and generates ergonomic & travel-distance optimized warehouse slotting recommendations.
 */
@Service
public class SlottingOptimizationService {

    private static final AtomicLong REC_SEQ = new AtomicLong(6000);

    private final BinDimensionSpecRepo binSpecRepo;
    private final SlottingProfileRepo profileRepo;
    private final SlottingRecommendationRepo recommendationRepo;
    private final VelocitySnapshotRepo snapshotRepo;
    private final WarehouseRepo warehouseRepo;
    private final ProductRepo productRepo;
    private final WmsCoreService coreService;

    public SlottingOptimizationService(
            BinDimensionSpecRepo binSpecRepo,
            SlottingProfileRepo profileRepo,
            SlottingRecommendationRepo recommendationRepo,
            VelocitySnapshotRepo snapshotRepo,
            WarehouseRepo warehouseRepo,
            ProductRepo productRepo,
            WmsCoreService coreService) {
        this.binSpecRepo = binSpecRepo;
        this.profileRepo = profileRepo;
        this.recommendationRepo = recommendationRepo;
        this.snapshotRepo = snapshotRepo;
        this.warehouseRepo = warehouseRepo;
        this.productRepo = productRepo;
        this.coreService = coreService;
    }

    public List<BinDimensionSpecEntity> listBinSpecs(Long warehouseId) {
        if (warehouseId != null) {
            return binSpecRepo.findByWarehouseIdOrderByDistanceFromPackMetersAsc(warehouseId);
        }
        return binSpecRepo.findAll();
    }

    @Transactional
    public BinDimensionSpecEntity upsertBinSpec(UpsertBinDimensionSpecRequest req, String actor) {
        warehouseRepo.findById(req.warehouseId())
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found: " + req.warehouseId()));

        String normalizedCode = req.binCode().trim().toUpperCase();
        BinDimensionSpecEntity spec = binSpecRepo.findByBinCode(normalizedCode)
                .orElseGet(BinDimensionSpecEntity::new);

        spec.setWarehouseId(req.warehouseId());
        spec.setBinCode(normalizedCode);
        spec.setZoneCode(req.zoneCode().trim().toUpperCase());
        spec.setErgonomicTier(req.ergonomicTier());
        spec.setDistanceFromPackMeters(req.distanceFromPackMeters());
        spec.setLengthCm(req.lengthCm());
        spec.setWidthCm(req.widthCm());
        spec.setHeightCm(req.heightCm());
        spec.setMaxWeightKg(req.maxWeightKg());
        spec.setOccupiedVolumePct(req.occupiedVolumePct() != null ? req.occupiedVolumePct() : BigDecimal.ZERO);
        spec.setPickFaceActive(!Boolean.FALSE.equals(req.pickFaceActive()));
        binSpecRepo.save(spec);

        coreService.recordAudit(actor, "SL_BIN_SPEC_UPSERT", "BinDimensionSpec", String.valueOf(spec.getId()), normalizedCode);
        return spec;
    }

    public List<SlottingProfileEntity> listProfiles(Long warehouseId) {
        if (warehouseId != null) {
            return profileRepo.findByWarehouseIdOrderByDailyPickHitsDesc(warehouseId);
        }
        return profileRepo.findAll();
    }

    @Transactional
    public SlottingProfileEntity upsertProfile(UpsertSlottingProfileRequest req, String actor) {
        warehouseRepo.findById(req.warehouseId())
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found: " + req.warehouseId()));
        ProductEntity product = productRepo.findById(req.productId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + req.productId()));

        SlottingProfileEntity profile = profileRepo.findByWarehouseIdAndProductId(req.warehouseId(), req.productId())
                .orElseGet(SlottingProfileEntity::new);

        profile.setWarehouseId(req.warehouseId());
        profile.setProductId(req.productId());
        profile.setSku(product.getSku());
        profile.setCurrentBinCode(req.currentBinCode() != null ? req.currentBinCode().trim().toUpperCase() : null);
        profile.setDailyPickHits(req.dailyPickHits());
        profile.setAvgUnitsPerPick(req.avgUnitsPerPick());
        profile.setUnitWeightKg(req.unitWeightKg());
        profile.setUnitVolumeCm3(req.unitVolumeCm3());
        profile.setXyzClass(req.xyzClass() != null ? req.xyzClass() : XyzVariabilityClass.X_UNIFORM_DEMAND);
        profile.setAffinityGroup(req.affinityGroup());
        profile.setHeavyCrushableFlag(Boolean.TRUE.equals(req.heavyCrushableFlag()));
        profile.setUpdatedAt(LocalDateTime.now());
        profileRepo.save(profile);

        reclassifyAbcSegments(req.warehouseId());
        coreService.recordAudit(actor, "SL_PROFILE_UPSERT", "SlottingProfile", String.valueOf(profile.getId()), product.getSku());
        return profileRepo.findById(profile.getId()).orElse(profile);
    }

    @Transactional
    public List<SlottingRecommendationEntity> generateRecommendations(RunSlottingOptimizationRequest req, String actor) {
        warehouseRepo.findById(req.warehouseId())
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found: " + req.warehouseId()));

        List<SlottingProfileEntity> profiles = reclassifyAbcSegments(req.warehouseId());
        List<BinDimensionSpecEntity> bins = binSpecRepo.findByWarehouseIdOrderByDistanceFromPackMetersAsc(req.warehouseId());

        if (profiles.isEmpty() || bins.isEmpty()) {
            throw new BadRequestException("Both SKU slotting profiles and bin dimension specs are required to run optimization");
        }

        Map<String, BinDimensionSpecEntity> binByCode = new HashMap<>();
        for (BinDimensionSpecEntity bin : bins) {
            binByCode.put(bin.getBinCode(), bin);
        }

        int limit = req.maxRecommendations() != null ? req.maxRecommendations() : 25;
        List<SlottingRecommendationEntity> created = new ArrayList<>();
        Set<String> targetedBins = new HashSet<>();

        for (SlottingProfileEntity profile : profiles) {
            if (created.size() >= limit) {
                break;
            }
            BinDimensionSpecEntity currentBin = profile.getCurrentBinCode() != null
                    ? binByCode.get(profile.getCurrentBinCode())
                    : null;

            BinDimensionSpecEntity bestBin = selectOptimalBin(profile, bins, targetedBins, req.strategy());
            if (bestBin == null) {
                continue;
            }
            if (currentBin != null && currentBin.getBinCode().equals(bestBin.getBinCode())) {
                continue;
            }

            double currentDistance = currentBin != null ? currentBin.getDistanceFromPackMeters().doubleValue() : 80.0;
            double candidateDistance = bestBin.getDistanceFromPackMeters().doubleValue();
            double distanceDelta = currentDistance - candidateDistance;
            double dailySavings = Math.max(0.0, distanceDelta * 2.0 * profile.getDailyPickHits().doubleValue());

            double currentErgoScore = currentBin != null ? ergonomicAlignmentScore(profile, currentBin) : 40.0;
            double newErgoScore = ergonomicAlignmentScore(profile, bestBin);
            double ergoGain = newErgoScore - currentErgoScore;

            if (dailySavings <= 1.0 && ergoGain <= 5.0) {
                continue;
            }

            SlottingRecommendationEntity rec = new SlottingRecommendationEntity();
            rec.setRecommendationCode("SLOT-" + REC_SEQ.incrementAndGet());
            rec.setWarehouseId(req.warehouseId());
            rec.setProductId(profile.getProductId());
            rec.setSku(profile.getSku());
            rec.setFromBinCode(profile.getCurrentBinCode());
            rec.setRecommendedBinCode(bestBin.getBinCode());
            rec.setStrategy(req.strategy());
            rec.setStatus(RecommendationStatus.PROPOSED);
            rec.setEstimatedDailyMetersSaved(BigDecimal.valueOf(dailySavings).setScale(2, RoundingMode.HALF_UP));
            rec.setErgonomicScoreGain(BigDecimal.valueOf(ergoGain).setScale(2, RoundingMode.HALF_UP));
            rec.setRationale(buildRationale(profile, currentBin, bestBin, dailySavings));
            rec.setCreatedAt(LocalDateTime.now());
            recommendationRepo.save(rec);

            created.add(rec);
            targetedBins.add(bestBin.getBinCode());
        }

        recordVelocitySnapshot(req.warehouseId(), profiles, binByCode, created);
        coreService.recordAudit(actor, "SL_OPTIMIZATION_RUN", "Warehouse",
                String.valueOf(req.warehouseId()), "Generated " + created.size() + " recommendations");
        return created;
    }

    public List<SlottingRecommendationEntity> listRecommendations(Long warehouseId) {
        if (warehouseId != null) {
            return recommendationRepo.findByWarehouseIdAndStatusOrderByEstimatedDailyMetersSavedDesc(
                    warehouseId, RecommendationStatus.PROPOSED);
        }
        return recommendationRepo.findAllByOrderByCreatedAtDesc();
    }

    @Transactional
    public SlottingRecommendationEntity applyRecommendation(Long recommendationId, String actor) {
        SlottingRecommendationEntity rec = recommendationRepo.findById(recommendationId)
                .orElseThrow(() -> new ResourceNotFoundException("Slotting recommendation not found: " + recommendationId));

        if (rec.getStatus() == RecommendationStatus.APPLIED || rec.getStatus() == RecommendationStatus.REJECTED) {
            throw new ConflictException("Slotting recommendation already closed: " + rec.getStatus());
        }

        SlottingProfileEntity profile = profileRepo.findByWarehouseIdAndProductId(rec.getWarehouseId(), rec.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Slotting profile missing for product: " + rec.getProductId()));

        profile.setCurrentBinCode(rec.getRecommendedBinCode());
        profile.setUpdatedAt(LocalDateTime.now());
        profileRepo.save(profile);

        rec.setStatus(RecommendationStatus.APPLIED);
        rec.setAppliedAt(LocalDateTime.now());
        rec.setApprovedBy(actor);
        recommendationRepo.save(rec);

        coreService.recordAudit(actor, "SL_RECOMMENDATION_APPLIED", "SlottingRecommendation",
                String.valueOf(rec.getId()), rec.getSku() + " -> " + rec.getRecommendedBinCode());
        return rec;
    }

    @Transactional
    public SlottingRecommendationEntity rejectRecommendation(Long recommendationId, String actor) {
        SlottingRecommendationEntity rec = recommendationRepo.findById(recommendationId)
                .orElseThrow(() -> new ResourceNotFoundException("Slotting recommendation not found: " + recommendationId));
        if (rec.getStatus() == RecommendationStatus.APPLIED) {
            throw new ConflictException("Cannot reject an already applied slotting recommendation");
        }
        rec.setStatus(RecommendationStatus.REJECTED);
        rec.setApprovedBy(actor);
        recommendationRepo.save(rec);
        coreService.recordAudit(actor, "SL_RECOMMENDATION_REJECTED", "SlottingRecommendation",
                String.valueOf(rec.getId()), rec.getRecommendationCode());
        return rec;
    }

    public List<VelocitySnapshotEntity> listSnapshots(Long warehouseId) {
        if (warehouseId != null) {
            return snapshotRepo.findByWarehouseIdOrderBySnapshotDateDesc(warehouseId);
        }
        return snapshotRepo.findAll();
    }

    public SlottingMatrixOverview getMatrixOverview(Long warehouseId) {
        List<BinDimensionSpecEntity> bins = listBinSpecs(warehouseId);
        List<SlottingProfileEntity> profiles = listProfiles(warehouseId);
        List<SlottingRecommendationEntity> allRecs = recommendationRepo.findAll();

        long pending = allRecs.stream()
                .filter(r -> warehouseId == null || r.getWarehouseId().equals(warehouseId))
                .filter(r -> r.getStatus() == RecommendationStatus.PROPOSED || r.getStatus() == RecommendationStatus.APPROVED)
                .count();
        long applied = allRecs.stream()
                .filter(r -> warehouseId == null || r.getWarehouseId().equals(warehouseId))
                .filter(r -> r.getStatus() == RecommendationStatus.APPLIED)
                .count();

        double projectedSavings = allRecs.stream()
                .filter(r -> warehouseId == null || r.getWarehouseId().equals(warehouseId))
                .filter(r -> r.getStatus() == RecommendationStatus.PROPOSED)
                .mapToDouble(r -> r.getEstimatedDailyMetersSaved().doubleValue())
                .sum();

        Map<String, BinDimensionSpecEntity> binMap = new HashMap<>();
        for (BinDimensionSpecEntity b : bins) {
            binMap.put(b.getBinCode(), b);
        }

        List<SlottingProfileEntity> aMovers = profiles.stream()
                .filter(p -> p.getAbcClass() == AbcVelocityClass.A_FAST_MOVER)
                .toList();

        long goldenA = aMovers.stream()
                .filter(p -> {
                    BinDimensionSpecEntity b = p.getCurrentBinCode() != null ? binMap.get(p.getCurrentBinCode()) : null;
                    return b != null && b.getErgonomicTier() == ErgonomicTier.GOLDEN_ZONE_WAIST;
                })
                .count();

        double coveragePct = aMovers.isEmpty() ? 100.0 : Math.round((goldenA * 1000.0) / aMovers.size()) / 10.0;

        Map<String, Long> matrix = new LinkedHashMap<>();
        for (AbcVelocityClass a : AbcVelocityClass.values()) {
            for (XyzVariabilityClass x : XyzVariabilityClass.values()) {
                String key = a.name().substring(0, 1) + x.name().substring(0, 1);
                long count = profiles.stream()
                        .filter(p -> p.getAbcClass() == a && p.getXyzClass() == x)
                        .count();
                matrix.put(key, count);
            }
        }

        return new SlottingMatrixOverview(
                bins.size(),
                profiles.size(),
                pending,
                applied,
                coveragePct,
                Math.round(projectedSavings * 100.0) / 100.0,
                matrix
        );
    }

    private List<SlottingProfileEntity> reclassifyAbcSegments(Long warehouseId) {
        List<SlottingProfileEntity> profiles = profileRepo.findByWarehouseIdOrderByDailyPickHitsDesc(warehouseId);
        if (profiles.isEmpty()) {
            return profiles;
        }
        double totalHits = profiles.stream().mapToDouble(p -> p.getDailyPickHits().doubleValue()).sum();
        if (totalHits <= 0.0) {
            profiles.forEach(p -> p.setAbcClass(AbcVelocityClass.C_SLOW_MOVER));
            profileRepo.saveAll(profiles);
            return profiles;
        }

        double cumulative = 0.0;
        for (SlottingProfileEntity p : profiles) {
            cumulative += p.getDailyPickHits().doubleValue();
            double ratio = cumulative / totalHits;
            if (ratio <= 0.70) {
                p.setAbcClass(AbcVelocityClass.A_FAST_MOVER);
            } else if (ratio <= 0.90) {
                p.setAbcClass(AbcVelocityClass.B_MEDIUM_MOVER);
            } else {
                p.setAbcClass(AbcVelocityClass.C_SLOW_MOVER);
            }
        }
        profileRepo.saveAll(profiles);
        return profiles;
    }

    private BinDimensionSpecEntity selectOptimalBin(
            SlottingProfileEntity profile,
            List<BinDimensionSpecEntity> bins,
            Set<String> alreadyTargeted,
            SlottingStrategy strategy) {

        BinDimensionSpecEntity best = null;
        double bestScore = -Double.MAX_VALUE;

        for (BinDimensionSpecEntity bin : bins) {
            if (!Boolean.TRUE.equals(bin.getPickFaceActive())) continue;
            if (alreadyTargeted.contains(bin.getBinCode())) continue;
            if (bin.getOccupiedVolumePct().doubleValue() >= 90.0) continue;
            if (!fitsPhysically(profile, bin)) continue;

            double score = scoreCandidateBin(profile, bin, strategy);
            if (score > bestScore) {
                bestScore = score;
                best = bin;
            }
        }
        return best;
    }

    private boolean fitsPhysically(SlottingProfileEntity profile, BinDimensionSpecEntity bin) {
        double requiredWeight = profile.getUnitWeightKg().doubleValue() * profile.getAvgUnitsPerPick().doubleValue() * 5.0;
        if (requiredWeight > bin.getMaxWeightKg().doubleValue()) {
            return false;
        }
        double binVolumeCm3 = bin.getLengthCm().doubleValue() * bin.getWidthCm().doubleValue() * bin.getHeightCm().doubleValue();
        double freeRatio = Math.max(0.05, (100.0 - bin.getOccupiedVolumePct().doubleValue()) / 100.0);
        double requiredVol = profile.getUnitVolumeCm3().doubleValue() * profile.getAvgUnitsPerPick().doubleValue() * 3.0;
        return requiredVol <= binVolumeCm3 * freeRatio;
    }

    private double scoreCandidateBin(SlottingProfileEntity profile, BinDimensionSpecEntity bin, SlottingStrategy strategy) {
        double distScore = Math.max(0.0, 120.0 - bin.getDistanceFromPackMeters().doubleValue());
        double ergoScore = ergonomicAlignmentScore(profile, bin);
        double cubeFree = 100.0 - bin.getOccupiedVolumePct().doubleValue();

        return switch (strategy) {
            case TRAVEL_DISTANCE_MINIMIZATION -> (distScore * 0.65) + (ergoScore * 0.25) + (cubeFree * 0.10);
            case GOLDEN_ZONE_ERGONOMICS -> (ergoScore * 0.65) + (distScore * 0.25) + (cubeFree * 0.10);
            case CUBE_UTILIZATION_MAX -> (cubeFree * 0.55) + (distScore * 0.25) + (ergoScore * 0.20);
            case FAMILY_GROUPING_AFFINITY -> (distScore * 0.45) + (ergoScore * 0.40) + (cubeFree * 0.15);
        };
    }

    private double ergonomicAlignmentScore(SlottingProfileEntity profile, BinDimensionSpecEntity bin) {
        if (Boolean.TRUE.equals(profile.getHeavyCrushableFlag())) {
            return bin.getErgonomicTier() == ErgonomicTier.FLOOR_HEAVY_PALLET ? 100.0 : 30.0;
        }
        if (profile.getAbcClass() == AbcVelocityClass.A_FAST_MOVER) {
            return switch (bin.getErgonomicTier()) {
                case GOLDEN_ZONE_WAIST -> 100.0;
                case EYE_LEVEL_LIGHT -> 75.0;
                case FLOOR_HEAVY_PALLET -> 60.0;
                case HIGH_BAY_RESERVE -> 20.0;
            };
        }
        if (profile.getAbcClass() == AbcVelocityClass.B_MEDIUM_MOVER) {
            return switch (bin.getErgonomicTier()) {
                case EYE_LEVEL_LIGHT -> 90.0;
                case GOLDEN_ZONE_WAIST -> 80.0;
                case FLOOR_HEAVY_PALLET -> 70.0;
                case HIGH_BAY_RESERVE -> 45.0;
            };
        }
        return bin.getErgonomicTier() == ErgonomicTier.HIGH_BAY_RESERVE ? 90.0 : 60.0;
    }

    private String buildRationale(
            SlottingProfileEntity profile,
            BinDimensionSpecEntity fromBin,
            BinDimensionSpecEntity toBin,
            double dailySavings) {
        String fromLabel = fromBin != null ? fromBin.getBinCode() : "UNASSIGNED";
        return String.format(
                "Move %s (%s/%s, %.1f hits/day) from %s to %s (%s) saving %.1f m/day",
                profile.getSku(),
                profile.getAbcClass().name().substring(0, 1),
                profile.getXyzClass().name().substring(0, 1),
                profile.getDailyPickHits().doubleValue(),
                fromLabel,
                toBin.getBinCode(),
                toBin.getErgonomicTier().name(),
                dailySavings
        );
    }

    private void recordVelocitySnapshot(
            Long warehouseId,
            List<SlottingProfileEntity> profiles,
            Map<String, BinDimensionSpecEntity> binByCode,
            List<SlottingRecommendationEntity> created) {
        int aCount = (int) profiles.stream().filter(p -> p.getAbcClass() == AbcVelocityClass.A_FAST_MOVER).count();
        int bCount = (int) profiles.stream().filter(p -> p.getAbcClass() == AbcVelocityClass.B_MEDIUM_MOVER).count();
        int cCount = (int) profiles.stream().filter(p -> p.getAbcClass() == AbcVelocityClass.C_SLOW_MOVER).count();

        long goldenA = profiles.stream()
                .filter(p -> p.getAbcClass() == AbcVelocityClass.A_FAST_MOVER)
                .filter(p -> {
                    BinDimensionSpecEntity b = p.getCurrentBinCode() != null ? binByCode.get(p.getCurrentBinCode()) : null;
                    return b != null && b.getErgonomicTier() == ErgonomicTier.GOLDEN_ZONE_WAIST;
                })
                .count();
        double goldenPct = aCount == 0 ? 100.0 : (goldenA * 100.0) / aCount;
        double savedMeters = created.stream().mapToDouble(r -> r.getEstimatedDailyMetersSaved().doubleValue()).sum();

        VelocitySnapshotEntity snapshot = new VelocitySnapshotEntity();
        snapshot.setWarehouseId(warehouseId);
        snapshot.setSnapshotDate(LocalDate.now());
        snapshot.setTotalSkusEvaluated(profiles.size());
        snapshot.setAClassCount(aCount);
        snapshot.setBClassCount(bCount);
        snapshot.setCClassCount(cCount);
        snapshot.setGoldenZoneACoveragePct(BigDecimal.valueOf(goldenPct).setScale(2, RoundingMode.HALF_UP));
        snapshot.setEstimatedDailyWalkSavedMeters(BigDecimal.valueOf(savedMeters).setScale(2, RoundingMode.HALF_UP));
        snapshotRepo.save(snapshot);
    }
}
