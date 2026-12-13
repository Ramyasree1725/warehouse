package com.wms.analytics;

import com.wms.dto.EnterpriseDtos.ReplenishmentRecommendation;
import com.wms.entity.CatalogInventoryEntities.InventoryEntity;
import com.wms.entity.PlanningAndQualityEntities.ReorderPolicyEntity;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/**
 * Evaluates warehouse stock positions against reorder policies to produce
 * Economic Order Quantity (EOQ), safety stock buffers, days-of-cover, and urgency tiers.
 */
@Component
public class ReplenishmentForecastEngine {

    private static final double DEFAULT_DAILY_DEMAND = 2.5;
    private static final double DEFAULT_ORDERING_COST = 250.0;
    private static final double ANNUAL_HOLDING_RATE = 0.22;

    public int calculateEconomicOrderQty(double annualDemand, BigDecimal unitCost) {
        if (annualDemand <= 0.0 || unitCost == null || unitCost.compareTo(BigDecimal.ZERO) <= 0) {
            return 25;
        }
        double holdingCostPerUnit = Math.max(1.0, unitCost.doubleValue() * ANNUAL_HOLDING_RATE);
        double eoq = Math.sqrt((2.0 * annualDemand * DEFAULT_ORDERING_COST) / holdingCostPerUnit);
        return Math.max(10, (int) Math.ceil(eoq));
    }

    public int calculateRecommendedSafetyStock(double avgDailyDemand, int leadTimeDays) {
        if (avgDailyDemand <= 0.0 || leadTimeDays <= 0) {
            return 5;
        }
        // Standard 1.65 service factor (~95% service level) scaled by sqrt of lead time
        return Math.max(5, (int) Math.ceil(1.65 * avgDailyDemand * Math.sqrt(leadTimeDays)));
    }

    public List<ReplenishmentRecommendation> evaluateReplenishment(
            List<InventoryEntity> inventoryRows,
            List<ReorderPolicyEntity> policies) {
        if (inventoryRows == null || inventoryRows.isEmpty()) {
            return List.of();
        }

        Map<String, ReorderPolicyEntity> policyMap = new HashMap<>();
        if (policies != null) {
            for (ReorderPolicyEntity pol : policies) {
                policyMap.put(pol.getWarehouseId() + ":" + pol.getProductId(), pol);
            }
        }

        List<ReplenishmentRecommendation> recommendations = new ArrayList<>();
        for (InventoryEntity inv : inventoryRows) {
            if (inv.getWarehouse() == null || inv.getProduct() == null) {
                continue;
            }
            Long whId = inv.getWarehouse().getId();
            Long prodId = inv.getProduct().getId();
            ReorderPolicyEntity policy = policyMap.get(whId + ":" + prodId);

            int atp = inv.getAvailableToPromise();
            int defaultReorder = inv.getProduct().getReorderLevel() != null ? inv.getProduct().getReorderLevel() : 15;
            int reorderPoint = policy != null ? policy.getReorderPoint() : defaultReorder;
            int leadTimeDays = policy != null ? policy.getLeadTimeDays() : 5;
            double dailyDemand = policy != null && policy.getAvgDailyDemand() != null
                    ? Math.max(0.25, policy.getAvgDailyDemand().doubleValue())
                    : DEFAULT_DAILY_DEMAND;
            int safetyStock = policy != null
                    ? policy.getSafetyStock()
                    : calculateRecommendedSafetyStock(dailyDemand, leadTimeDays);
            int maxStock = policy != null ? policy.getMaxStockLevel() : Math.max(reorderPoint * 4, 150);

            int eoq = calculateEconomicOrderQty(dailyDemand * 365.0, inv.getProduct().getPurchasePrice());
            double daysOfCover = BigDecimal.valueOf(atp / dailyDemand)
                    .setScale(1, RoundingMode.HALF_UP)
                    .doubleValue();

            String urgency = resolveUrgency(atp, safetyStock, reorderPoint);
            int suggestedQty = 0;
            if (atp <= reorderPoint) {
                int targetGap = Math.max(0, maxStock - atp);
                suggestedQty = Math.min(Math.max(eoq, reorderPoint - atp + safetyStock), Math.max(targetGap, eoq));
            }

            if (suggestedQty > 0 || !"HEALTHY".equals(urgency)) {
                recommendations.add(new ReplenishmentRecommendation(
                        whId,
                        inv.getWarehouse().getCode(),
                        prodId,
                        inv.getProduct().getSku(),
                        inv.getProduct().getName(),
                        atp,
                        reorderPoint,
                        safetyStock,
                        eoq,
                        suggestedQty,
                        daysOfCover,
                        urgency
                ));
            }
        }

        recommendations.sort(Comparator
                .comparingInt((ReplenishmentRecommendation r) -> urgencyRank(r.urgency()))
                .thenComparingDouble(ReplenishmentRecommendation::estimatedDaysOfCover));
        return recommendations;
    }

    private String resolveUrgency(int atp, int safetyStock, int reorderPoint) {
        if (atp <= 0) {
            return "STOCKOUT";
        }
        if (atp <= safetyStock) {
            return "CRITICAL";
        }
        if (atp <= reorderPoint) {
            return "REORDER_NOW";
        }
        return "HEALTHY";
    }

    private int urgencyRank(String urgency) {
        return switch (urgency) {
            case "STOCKOUT" -> 0;
            case "CRITICAL" -> 1;
            case "REORDER_NOW" -> 2;
            default -> 3;
        };
    }
}
