package com.wms.analytics;

import com.wms.entity.CatalogInventoryEntities.InventoryEntity;
import com.wms.entity.CatalogInventoryEntities.InventoryMovementEntity;
import com.wms.entity.CatalogInventoryEntities.ProductEntity;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Computes category-level inventory valuation, potential gross margin,
 * and dead/slow-moving stock identification across warehouses.
 */
@Component
public class InventoryValuationEngine {

    public record CategoryValuationRow(
            String categoryName,
            int skuCount,
            long totalUnits,
            BigDecimal costValuation,
            BigDecimal retailValuation,
            BigDecimal potentialGrossMargin,
            double marginPercent
    ) {}

    public record DeadStockCandidate(
            Long warehouseId,
            String warehouseCode,
            Long productId,
            String sku,
            String productName,
            int quantityOnHand,
            BigDecimal tiedUpCapital,
            LocalDateTime lastMovementAt
    ) {}

    public List<CategoryValuationRow> computeCategoryValuation(List<InventoryEntity> inventoryRows) {
        if (inventoryRows == null || inventoryRows.isEmpty()) {
            return List.of();
        }

        Map<String, CategoryAccumulator> grouped = new LinkedHashMap<>();
        for (InventoryEntity inv : inventoryRows) {
            if (inv == null || inv.getProduct() == null) continue;
            ProductEntity prod = inv.getProduct();
            int qty = Math.max(0, inv.getQuantityOnHand() != null ? inv.getQuantityOnHand() : 0);
            String category = prod.getCategory() != null ? prod.getCategory().getName() : "Uncategorized";

            BigDecimal cost = (prod.getPurchasePrice() != null ? prod.getPurchasePrice() : BigDecimal.ZERO)
                    .multiply(BigDecimal.valueOf(qty));
            BigDecimal retail = (prod.getSellingPrice() != null ? prod.getSellingPrice() : BigDecimal.ZERO)
                    .multiply(BigDecimal.valueOf(qty));

            grouped.computeIfAbsent(category, CategoryAccumulator::new)
                    .accumulate(prod.getId(), qty, cost, retail);
        }

        return grouped.values().stream()
                .map(CategoryAccumulator::toRow)
                .sorted((a, b) -> b.costValuation().compareTo(a.costValuation()))
                .toList();
    }

    public List<DeadStockCandidate> detectDeadStock(
            List<InventoryEntity> inventoryRows,
            List<InventoryMovementEntity> movements,
            int inactiveDaysThreshold,
            LocalDateTime referenceNow) {
        if (inventoryRows == null || inventoryRows.isEmpty()) {
            return List.of();
        }

        LocalDateTime now = referenceNow != null ? referenceNow : LocalDateTime.now();
        LocalDateTime cutoff = now.minusDays(Math.max(1, inactiveDaysThreshold));

        Map<String, LocalDateTime> lastMoveByWhProd = new HashMap<>();
        if (movements != null) {
            for (InventoryMovementEntity mov : movements) {
                if (mov.getWarehouseId() == null || mov.getProductId() == null || mov.getCreatedAt() == null) {
                    continue;
                }
                String key = mov.getWarehouseId() + ":" + mov.getProductId();
                lastMoveByWhProd.merge(key, mov.getCreatedAt(), (a, b) -> a.isAfter(b) ? a : b);
            }
        }

        List<DeadStockCandidate> candidates = new ArrayList<>();
        for (InventoryEntity inv : inventoryRows) {
            if (inv.getWarehouse() == null || inv.getProduct() == null) continue;
            int qty = Math.max(0, inv.getQuantityOnHand() != null ? inv.getQuantityOnHand() : 0);
            if (qty == 0) continue;

            String key = inv.getWarehouse().getId() + ":" + inv.getProduct().getId();
            LocalDateTime lastMoved = lastMoveByWhProd.get(key);
            if (lastMoved == null || lastMoved.isBefore(cutoff)) {
                BigDecimal capital = inv.getProduct().getPurchasePrice()
                        .multiply(BigDecimal.valueOf(qty))
                        .setScale(2, RoundingMode.HALF_UP);
                candidates.add(new DeadStockCandidate(
                        inv.getWarehouse().getId(),
                        inv.getWarehouse().getCode(),
                        inv.getProduct().getId(),
                        inv.getProduct().getSku(),
                        inv.getProduct().getName(),
                        qty,
                        capital,
                        lastMoved
                ));
            }
        }

        candidates.sort((a, b) -> b.tiedUpCapital().compareTo(a.tiedUpCapital()));
        return candidates;
    }

    private static class CategoryAccumulator {
        private final String categoryName;
        private final Set<Long> productIds = new HashSet<>();
        private long totalUnits = 0L;
        private BigDecimal costTotal = BigDecimal.ZERO;
        private BigDecimal retailTotal = BigDecimal.ZERO;

        CategoryAccumulator(String categoryName) {
            this.categoryName = categoryName;
        }

        void accumulate(Long productId, int qty, BigDecimal cost, BigDecimal retail) {
            if (productId != null) productIds.add(productId);
            totalUnits += qty;
            costTotal = costTotal.add(cost);
            retailTotal = retailTotal.add(retail);
        }

        CategoryValuationRow toRow() {
            BigDecimal costScaled = costTotal.setScale(2, RoundingMode.HALF_UP);
            BigDecimal retailScaled = retailTotal.setScale(2, RoundingMode.HALF_UP);
            BigDecimal margin = retailScaled.subtract(costScaled).setScale(2, RoundingMode.HALF_UP);
            double marginPct = 0.0;
            if (retailScaled.compareTo(BigDecimal.ZERO) > 0) {
                marginPct = margin.multiply(BigDecimal.valueOf(100))
                        .divide(retailScaled, 2, RoundingMode.HALF_UP)
                        .doubleValue();
            }
            return new CategoryValuationRow(
                    categoryName,
                    productIds.size(),
                    totalUnits,
                    costScaled,
                    retailScaled,
                    margin,
                    marginPct
            );
        }
    }
}
