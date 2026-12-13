package com.wms.analytics;

import com.wms.analytics.InventoryValuationEngine.CategoryValuationRow;
import com.wms.analytics.InventoryValuationEngine.DeadStockCandidate;
import com.wms.entity.CatalogInventoryEntities.CategoryEntity;
import com.wms.entity.CatalogInventoryEntities.InventoryEntity;
import com.wms.entity.CatalogInventoryEntities.InventoryMovementEntity;
import com.wms.entity.CatalogInventoryEntities.ProductEntity;
import com.wms.entity.IdentityEntities.WarehouseEntity;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class InventoryValuationEngineTest {

    private final InventoryValuationEngine engine = new InventoryValuationEngine();

    @Test
    void computesCategoryCostRetailAndMarginPercentages() {
        CategoryEntity sensors = new CategoryEntity();
        sensors.setName("Sensors");
        CategoryEntity valves = new CategoryEntity();
        valves.setName("Valves");

        ProductEntity p1 = prod(1L, "SKU-1", "Optical Sensor", sensors, "100.00", "150.00");
        ProductEntity p2 = prod(2L, "SKU-2", "Gate Valve", valves, "200.00", "250.00");

        InventoryEntity i1 = new InventoryEntity();
        i1.setProduct(p1);
        i1.setQuantityOnHand(10); // cost 1000, retail 1500, margin 500 (33.33%)

        InventoryEntity i2 = new InventoryEntity();
        i2.setProduct(p2);
        i2.setQuantityOnHand(20); // cost 4000, retail 5000, margin 1000 (20.00%)

        List<CategoryValuationRow> rows = engine.computeCategoryValuation(List.of(i1, i2));
        assertThat(rows).hasSize(2);
        assertThat(rows.get(0).categoryName()).isEqualTo("Valves");
        assertThat(rows.get(0).costValuation()).isEqualByComparingTo("4000.00");
        assertThat(rows.get(0).marginPercent()).isEqualTo(20.0);

        assertThat(rows.get(1).categoryName()).isEqualTo("Sensors");
        assertThat(rows.get(1).potentialGrossMargin()).isEqualByComparingTo("500.00");
        assertThat(rows.get(1).marginPercent()).isEqualTo(33.33);
    }

    @Test
    void detectsDeadStockWithNoRecentMovement() {
        WarehouseEntity wh = new WarehouseEntity();
        ReflectionTestUtils.setField(wh, "id", 1L);
        wh.setCode("WH-HYD");

        CategoryEntity cat = new CategoryEntity();
        cat.setName("Hardware");

        ProductEntity staleProd = prod(10L, "SKU-STALE", "Stale Item", cat, "300.00", "400.00");
        ProductEntity activeProd = prod(11L, "SKU-ACTIVE", "Active Item", cat, "300.00", "400.00");

        InventoryEntity iStale = new InventoryEntity();
        iStale.setWarehouse(wh);
        iStale.setProduct(staleProd);
        iStale.setQuantityOnHand(15);

        InventoryEntity iActive = new InventoryEntity();
        iActive.setWarehouse(wh);
        iActive.setProduct(activeProd);
        iActive.setQuantityOnHand(15);

        LocalDateTime now = LocalDateTime.of(2026, 12, 13, 12, 0);

        InventoryMovementEntity oldMov = new InventoryMovementEntity();
        oldMov.setWarehouseId(1L);
        oldMov.setProductId(10L);
        ReflectionTestUtils.setField(oldMov, "createdAt", now.minusDays(120));

        InventoryMovementEntity freshMov = new InventoryMovementEntity();
        freshMov.setWarehouseId(1L);
        freshMov.setProductId(11L);
        ReflectionTestUtils.setField(freshMov, "createdAt", now.minusDays(5));

        List<DeadStockCandidate> dead = engine.detectDeadStock(
                List.of(iStale, iActive), List.of(oldMov, freshMov), 90, now
        );

        assertThat(dead).hasSize(1);
        assertThat(dead.get(0).sku()).isEqualTo("SKU-STALE");
        assertThat(dead.get(0).tiedUpCapital()).isEqualByComparingTo("4500.00");
    }

    private ProductEntity prod(Long id, String sku, String name, CategoryEntity cat, String buy, String sell) {
        ProductEntity p = new ProductEntity();
        ReflectionTestUtils.setField(p, "id", id);
        p.setSku(sku);
        p.setName(name);
        p.setCategory(cat);
        p.setPurchasePrice(new BigDecimal(buy));
        p.setSellingPrice(new BigDecimal(sell));
        return p;
    }
}
