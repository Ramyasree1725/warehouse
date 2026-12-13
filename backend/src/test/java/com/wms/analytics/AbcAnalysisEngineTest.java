package com.wms.analytics;

import com.wms.dto.EnterpriseDtos.AbcSummaryReport;
import com.wms.entity.CatalogInventoryEntities.CategoryEntity;
import com.wms.entity.CatalogInventoryEntities.InventoryEntity;
import com.wms.entity.CatalogInventoryEntities.ProductEntity;
import com.wms.enums.AbcClassification;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AbcAnalysisEngineTest {

    private final AbcAnalysisEngine engine = new AbcAnalysisEngine();

    @Test
    void returnsEmptyReportForEmptyOrNullInventory() {
        AbcSummaryReport empty = engine.classifyInventory(List.of());
        assertThat(empty.totalEvaluatedSkus()).isZero();
        assertThat(empty.totalInventoryValue()).isEqualByComparingTo("0");
        assertThat(empty.items()).isEmpty();

        AbcSummaryReport nullReport = engine.classifyInventory(null);
        assertThat(nullReport.totalEvaluatedSkus()).isZero();
    }

    @Test
    void classifiesSkusIntoParetoAbcTiersAndAggregatesAcrossWarehouses() {
        CategoryEntity cat = new CategoryEntity();
        cat.setName("Industrial Sensors");

        ProductEntity p1 = product(1L, "SKU-A1", "High Value Controller", cat, "1000.00");
        ProductEntity p2 = product(2L, "SKU-B1", "Mid Value Valve", cat, "100.00");
        ProductEntity p3 = product(3L, "SKU-C1", "Low Value Bolt", cat, "10.00");
        ProductEntity p4 = product(4L, "SKU-Z0", "Zero Stock Item", cat, "500.00");

        // Total value = (70*1000 + 10*1000)=80,000 + 150*100=15,000 + 500*10=5,000 -> 100,000
        List<InventoryEntity> rows = List.of(
                inv(p1, 70),
                inv(p1, 10),
                inv(p2, 150),
                inv(p3, 500),
                inv(p4, 0)
        );

        AbcSummaryReport report = engine.classifyInventory(rows);

        assertThat(report.totalEvaluatedSkus()).isEqualTo(4);
        assertThat(report.totalInventoryValue()).isEqualByComparingTo("100000.00");
        assertThat(report.classACount()).isEqualTo(1);
        assertThat(report.classBCount()).isEqualTo(1);
        assertThat(report.classCCount()).isEqualTo(2);

        assertThat(report.items().get(0).sku()).isEqualTo("SKU-A1");
        assertThat(report.items().get(0).totalUnits()).isEqualTo(80);
        assertThat(report.items().get(0).classification()).isEqualTo(AbcClassification.CLASS_A);
        assertThat(report.items().get(1).classification()).isEqualTo(AbcClassification.CLASS_B);
        assertThat(report.items().get(2).classification()).isEqualTo(AbcClassification.CLASS_C);
        assertThat(report.items().get(3).classification()).isEqualTo(AbcClassification.CLASS_C);
    }

    private ProductEntity product(Long id, String sku, String name, CategoryEntity cat, String price) {
        ProductEntity p = new ProductEntity();
        ReflectionTestUtils.setField(p, "id", id);
        p.setSku(sku);
        p.setName(name);
        p.setCategory(cat);
        p.setPurchasePrice(new BigDecimal(price));
        p.setSellingPrice(new BigDecimal(price).multiply(BigDecimal.valueOf(1.2)));
        return p;
    }

    private InventoryEntity inv(ProductEntity prod, int qty) {
        InventoryEntity i = new InventoryEntity();
        i.setProduct(prod);
        i.setQuantityOnHand(qty);
        i.setQuantityReserved(0);
        return i;
    }
}
