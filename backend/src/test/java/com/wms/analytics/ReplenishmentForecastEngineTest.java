package com.wms.analytics;

import com.wms.dto.EnterpriseDtos.ReplenishmentRecommendation;
import com.wms.entity.CatalogInventoryEntities.InventoryEntity;
import com.wms.entity.CatalogInventoryEntities.ProductEntity;
import com.wms.entity.IdentityEntities.WarehouseEntity;
import com.wms.entity.PlanningAndQualityEntities.ReorderPolicyEntity;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ReplenishmentForecastEngineTest {

    private final ReplenishmentForecastEngine engine = new ReplenishmentForecastEngine();

    @Test
    void calculatesEoqAndSafetyStockWithinReasonableBounds() {
        int eoq = engine.calculateEconomicOrderQty(1200, new BigDecimal("500.00"));
        assertThat(eoq).isGreaterThanOrEqualTo(10);

        int fallbackEoq = engine.calculateEconomicOrderQty(0, BigDecimal.ZERO);
        assertThat(fallbackEoq).isEqualTo(25);

        int safety = engine.calculateRecommendedSafetyStock(4.0, 9);
        // ceil(1.65 * 4 * 3) = ceil(19.8) = 20
        assertThat(safety).isEqualTo(20);
    }

    @Test
    void flagsStockoutAndCriticalBeforeReorderNowAndSkipsHealthy() {
        WarehouseEntity wh = new WarehouseEntity();
        ReflectionTestUtils.setField(wh, "id", 1L);
        wh.setCode("WH-HYD");

        ProductEntity pStockout = prod(10L, "SKU-0", "Zero Unit", "200.00", 20);
        ProductEntity pCritical = prod(11L, "SKU-C", "Crit Unit", "200.00", 25);
        ProductEntity pHealthy = prod(12L, "SKU-H", "Healthy Unit", "200.00", 15);

        InventoryEntity i0 = inv(wh, pStockout, 0, 0);
        InventoryEntity iCrit = inv(wh, pCritical, 10, 5); // ATP = 5 <= safetyStock 10
        InventoryEntity iHealthy = inv(wh, pHealthy, 250, 0);

        ReorderPolicyEntity policy = new ReorderPolicyEntity();
        policy.setWarehouseId(1L);
        policy.setProductId(11L);
        policy.setSafetyStock(10);
        policy.setReorderPoint(25);
        policy.setMaxStockLevel(120);
        policy.setLeadTimeDays(4);
        policy.setAvgDailyDemand(new BigDecimal("2.50"));

        List<ReplenishmentRecommendation> recs = engine.evaluateReplenishment(
                List.of(iHealthy, iCrit, i0),
                List.of(policy)
        );

        assertThat(recs).hasSize(2);
        assertThat(recs.get(0).sku()).isEqualTo("SKU-0");
        assertThat(recs.get(0).urgency()).isEqualTo("STOCKOUT");
        assertThat(recs.get(0).suggestedOrderQty()).isPositive();

        assertThat(recs.get(1).sku()).isEqualTo("SKU-C");
        assertThat(recs.get(1).urgency()).isEqualTo("CRITICAL");
        assertThat(recs.get(1).estimatedDaysOfCover()).isEqualTo(2.0);
    }

    private ProductEntity prod(Long id, String sku, String name, String price, int reorder) {
        ProductEntity p = new ProductEntity();
        ReflectionTestUtils.setField(p, "id", id);
        p.setSku(sku);
        p.setName(name);
        p.setPurchasePrice(new BigDecimal(price));
        p.setSellingPrice(new BigDecimal(price).multiply(BigDecimal.valueOf(1.3)));
        p.setReorderLevel(reorder);
        return p;
    }

    private InventoryEntity inv(WarehouseEntity wh, ProductEntity p, int onHand, int reserved) {
        InventoryEntity inv = new InventoryEntity();
        inv.setWarehouse(wh);
        inv.setProduct(p);
        inv.setQuantityOnHand(onHand);
        inv.setQuantityReserved(reserved);
        return inv;
    }
}
