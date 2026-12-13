package com.wms.analytics;

import com.wms.dto.EnterpriseDtos.BinSlottingRecommendation;
import com.wms.entity.CatalogInventoryEntities.InventoryEntity;
import com.wms.entity.IdentityEntities.WarehouseBinEntity;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/**
 * Evaluates bin-level storage utilization and produces slotting optimization advice
 * (rebalance, consolidate, or high-velocity readiness).
 */
@Component
public class WarehouseSlottingOptimizer {

    private static final double OVER_CAPACITY_THRESHOLD = 90.0;
    private static final double HIGH_LOAD_THRESHOLD = 75.0;
    private static final double UNDER_UTILIZED_THRESHOLD = 15.0;

    public List<BinSlottingRecommendation> analyzeBinUtilization(
            List<WarehouseBinEntity> bins,
            List<InventoryEntity> inventoryRows) {
        if (bins == null || bins.isEmpty()) {
            return List.of();
        }

        Map<Long, Integer> unitsByBin = new HashMap<>();
        if (inventoryRows != null) {
            for (InventoryEntity inv : inventoryRows) {
                if (inv.getBin() != null) {
                    int qty = Math.max(0, inv.getQuantityOnHand() != null ? inv.getQuantityOnHand() : 0);
                    unitsByBin.merge(inv.getBin().getId(), qty, Integer::sum);
                }
            }
        }

        List<BinSlottingRecommendation> results = new ArrayList<>(bins.size());
        for (WarehouseBinEntity bin : bins) {
            int maxCap = bin.getMaxCapacity() != null && bin.getMaxCapacity() > 0 ? bin.getMaxCapacity() : 500;
            int current = unitsByBin.getOrDefault(bin.getId(), 0);
            double util = BigDecimal.valueOf((current * 100.0) / maxCap)
                    .setScale(2, RoundingMode.HALF_UP)
                    .doubleValue();

            String status;
            String advice;
            if (util >= OVER_CAPACITY_THRESHOLD) {
                status = "OVERFLOW_RISK";
                advice = "Split overflow stock into adjacent low-utilization bin";
            } else if (util >= HIGH_LOAD_THRESHOLD) {
                status = "HIGH_DENSITY";
                advice = "Monitor inbound putaway; reserve overflow slot";
            } else if (util > UNDER_UTILIZED_THRESHOLD) {
                status = "OPTIMAL";
                advice = "Balanced capacity; suitable for steady-velocity SKUs";
            } else if (current > 0) {
                status = "UNDERUTILIZED";
                advice = "Consolidate partial pallets to free prime pick faces";
            } else {
                status = "EMPTY";
                advice = "Available for fast-moving Class A putaway";
            }

            results.add(new BinSlottingRecommendation(
                    bin.getWarehouse().getId(),
                    bin.getWarehouse().getCode(),
                    bin.getLocationCode(),
                    maxCap,
                    current,
                    util,
                    status,
                    advice
            ));
        }

        results.sort(Comparator.comparingDouble(BinSlottingRecommendation::utilizationPercent).reversed());
        return results;
    }

    public Optional<WarehouseBinEntity> suggestOptimalTargetBin(
            Long warehouseId,
            int incomingUnits,
            List<WarehouseBinEntity> bins,
            List<InventoryEntity> inventoryRows) {
        if (bins == null || bins.isEmpty()) {
            return Optional.empty();
        }
        Map<Long, Integer> unitsByBin = new HashMap<>();
        if (inventoryRows != null) {
            for (InventoryEntity inv : inventoryRows) {
                if (inv.getBin() != null) {
                    unitsByBin.merge(inv.getBin().getId(), Math.max(0, inv.getQuantityOnHand()), Integer::sum);
                }
            }
        }

        return bins.stream()
                .filter(b -> Objects.equals(b.getWarehouse().getId(), warehouseId))
                .filter(b -> {
                    int maxCap = b.getMaxCapacity() != null ? b.getMaxCapacity() : 500;
                    int current = unitsByBin.getOrDefault(b.getId(), 0);
                    return current + Math.max(0, incomingUnits) <= maxCap;
                })
                .min(Comparator.comparingInt(b -> unitsByBin.getOrDefault(b.getId(), 0)));
    }
}
