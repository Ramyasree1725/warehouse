package com.wms.analytics;

import com.wms.dto.EnterpriseDtos.AbcSkuMetric;
import com.wms.dto.EnterpriseDtos.AbcSummaryReport;
import com.wms.entity.CatalogInventoryEntities.InventoryEntity;
import com.wms.entity.CatalogInventoryEntities.ProductEntity;
import com.wms.enums.AbcClassification;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/**
 * Computes Pareto ABC inventory classification across SKUs based on total valuation.
 * Class A covers up to 80% cumulative value, Class B covers 80%-95%, and Class C covers the remaining 5%.
 */
@Component
public class AbcAnalysisEngine {

    private static final double CLASS_A_CUTOFF = 80.0;
    private static final double CLASS_B_CUTOFF = 95.0;

    public AbcSummaryReport classifyInventory(List<InventoryEntity> inventoryRows) {
        if (inventoryRows == null || inventoryRows.isEmpty()) {
            return new AbcSummaryReport(0, BigDecimal.ZERO, 0, 0, 0, List.of());
        }

        Map<Long, ProductAggregate> byProduct = new LinkedHashMap<>();
        for (InventoryEntity inv : inventoryRows) {
            if (inv == null || inv.getProduct() == null) {
                continue;
            }
            ProductEntity prod = inv.getProduct();
            int qty = Math.max(0, inv.getQuantityOnHand() != null ? inv.getQuantityOnHand() : 0);
            BigDecimal unitPrice = prod.getPurchasePrice() != null ? prod.getPurchasePrice() : BigDecimal.ZERO;
            BigDecimal rowValue = unitPrice.multiply(BigDecimal.valueOf(qty));

            byProduct.compute(prod.getId(), (id, existing) -> {
                if (existing == null) {
                    String catName = prod.getCategory() != null ? prod.getCategory().getName() : "Uncategorized";
                    return new ProductAggregate(prod.getId(), prod.getSku(), prod.getName(), catName, qty, rowValue);
                }
                return existing.add(qty, rowValue);
            });
        }

        List<ProductAggregate> sorted = new ArrayList<>(byProduct.values());
        sorted.sort((a, b) -> b.totalValue.compareTo(a.totalValue));

        BigDecimal totalValuation = sorted.stream()
                .map(p -> p.totalValue)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        List<AbcSkuMetric> metrics = new ArrayList<>(sorted.size());
        BigDecimal runningTotal = BigDecimal.ZERO;
        int classA = 0;
        int classB = 0;
        int classC = 0;

        for (ProductAggregate agg : sorted) {
            runningTotal = runningTotal.add(agg.totalValue);
            double valueShare = 0.0;
            double cumulativeShare = 0.0;

            if (totalValuation.compareTo(BigDecimal.ZERO) > 0) {
                valueShare = agg.totalValue
                        .multiply(BigDecimal.valueOf(100))
                        .divide(totalValuation, 2, RoundingMode.HALF_UP)
                        .doubleValue();
                cumulativeShare = runningTotal
                        .multiply(BigDecimal.valueOf(100))
                        .divide(totalValuation, 2, RoundingMode.HALF_UP)
                        .doubleValue();
            }

            AbcClassification tier = resolveTier(agg.totalValue, cumulativeShare, metrics.isEmpty());
            switch (tier) {
                case CLASS_A -> classA++;
                case CLASS_B -> classB++;
                case CLASS_C -> classC++;
            }

            metrics.add(new AbcSkuMetric(
                    agg.productId,
                    agg.sku,
                    agg.productName,
                    agg.categoryName,
                    agg.totalUnits,
                    agg.totalValue.setScale(2, RoundingMode.HALF_UP),
                    valueShare,
                    Math.min(100.0, cumulativeShare),
                    tier
            ));
        }

        return new AbcSummaryReport(
                metrics.size(),
                totalValuation,
                classA,
                classB,
                classC,
                metrics
        );
    }

    private AbcClassification resolveTier(BigDecimal itemValue, double cumulativeShare, boolean isFirstItem) {
        if (itemValue.compareTo(BigDecimal.ZERO) <= 0) {
            return AbcClassification.CLASS_C;
        }
        if (isFirstItem || cumulativeShare <= CLASS_A_CUTOFF) {
            return AbcClassification.CLASS_A;
        }
        if (cumulativeShare <= CLASS_B_CUTOFF) {
            return AbcClassification.CLASS_B;
        }
        return AbcClassification.CLASS_C;
    }

    private record ProductAggregate(
            Long productId,
            String sku,
            String productName,
            String categoryName,
            int totalUnits,
            BigDecimal totalValue
    ) {
        ProductAggregate add(int extraQty, BigDecimal extraValue) {
            return new ProductAggregate(
                    productId,
                    sku,
                    productName,
                    categoryName,
                    totalUnits + extraQty,
                    totalValue.add(extraValue)
            );
        }
    }
}
