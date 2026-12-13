package com.wms.analytics;

import com.wms.dto.EnterpriseDtos.BinSlottingRecommendation;
import com.wms.entity.CatalogInventoryEntities.InventoryEntity;
import com.wms.entity.IdentityEntities.WarehouseBinEntity;
import com.wms.entity.IdentityEntities.WarehouseEntity;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class WarehouseSlottingOptimizerTest {

    private final WarehouseSlottingOptimizer optimizer = new WarehouseSlottingOptimizer();

    @Test
    void detectsOverflowUnderutilizedAndEmptyBins() {
        WarehouseEntity wh = new WarehouseEntity();
        ReflectionTestUtils.setField(wh, "id", 1L);
        wh.setCode("WH-HYD");

        WarehouseBinEntity bFull = bin(1L, wh, "WH-HYD-B01", 100);
        WarehouseBinEntity bLow = bin(2L, wh, "WH-HYD-B02", 100);
        WarehouseBinEntity bEmpty = bin(3L, wh, "WH-HYD-B03", 100);

        InventoryEntity i1 = new InventoryEntity();
        i1.setBin(bFull);
        i1.setQuantityOnHand(95);

        InventoryEntity i2 = new InventoryEntity();
        i2.setBin(bLow);
        i2.setQuantityOnHand(10);

        List<BinSlottingRecommendation> recs = optimizer.analyzeBinUtilization(
                List.of(bLow, bEmpty, bFull),
                List.of(i1, i2)
        );

        assertThat(recs).hasSize(3);
        assertThat(recs.get(0).binCode()).isEqualTo("WH-HYD-B01");
        assertThat(recs.get(0).loadStatus()).isEqualTo("OVERFLOW_RISK");
        assertThat(recs.get(1).loadStatus()).isEqualTo("UNDERUTILIZED");
        assertThat(recs.get(2).loadStatus()).isEqualTo("EMPTY");
    }

    @Test
    void suggestsLeastLoadedBinWithSufficientRemainingCapacity() {
        WarehouseEntity wh = new WarehouseEntity();
        ReflectionTestUtils.setField(wh, "id", 1L);
        wh.setCode("WH-HYD");

        WarehouseBinEntity bBusy = bin(1L, wh, "BIN-BUSY", 100);
        WarehouseBinEntity bLight = bin(2L, wh, "BIN-LIGHT", 100);

        InventoryEntity iBusy = new InventoryEntity();
        iBusy.setBin(bBusy);
        iBusy.setQuantityOnHand(85);

        InventoryEntity iLight = new InventoryEntity();
        iLight.setBin(bLight);
        iLight.setQuantityOnHand(20);

        Optional<WarehouseBinEntity> best = optimizer.suggestOptimalTargetBin(
                1L, 30, List.of(bBusy, bLight), List.of(iBusy, iLight)
        );

        assertThat(best).isPresent();
        assertThat(best.get().getLocationCode()).isEqualTo("BIN-LIGHT");
    }

    private WarehouseBinEntity bin(Long id, WarehouseEntity wh, String code, int cap) {
        WarehouseBinEntity b = new WarehouseBinEntity();
        ReflectionTestUtils.setField(b, "id", id);
        b.setWarehouse(wh);
        b.setLocationCode(code);
        b.setMaxCapacity(cap);
        return b;
    }
}
