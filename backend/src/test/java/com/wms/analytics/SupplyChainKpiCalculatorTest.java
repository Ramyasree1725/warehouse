package com.wms.analytics;

import com.wms.dto.EnterpriseDtos.StockAgingBucket;
import com.wms.dto.EnterpriseDtos.SupplyChainKpiSnapshot;
import com.wms.entity.CatalogInventoryEntities.InventoryEntity;
import com.wms.entity.CatalogInventoryEntities.InventoryMovementEntity;
import com.wms.entity.CatalogInventoryEntities.ProductEntity;
import com.wms.entity.CycleCountEntities.CycleCountPlanEntity;
import com.wms.entity.OrderProcurementEntities.SalesOrderEntity;
import com.wms.entity.PlanningAndQualityEntities.OperationalAlertEntity;
import com.wms.entity.PlanningAndQualityEntities.QualityHoldEntity;
import com.wms.entity.YardAndDockEntities.DockAppointmentEntity;
import com.wms.enums.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SupplyChainKpiCalculatorTest {

    private final SupplyChainKpiCalculator calc = new SupplyChainKpiCalculator();

    @Test
    void computesExpiryAgingBucketsAccurately() {
        LocalDate ref = LocalDate.of(2026, 12, 13);

        ProductEntity p = new ProductEntity();
        ReflectionTestUtils.setField(p, "id", 1L);
        p.setPurchasePrice(new BigDecimal("100.00"));

        InventoryEntity expired = inv(p, 5, ref.minusDays(2));
        InventoryEntity soon = inv(p, 10, ref.plusDays(15));
        InventoryEntity mid = inv(p, 20, ref.plusDays(60));
        InventoryEntity nonExp = inv(p, 30, null);

        List<StockAgingBucket> buckets = calc.buildExpiryAgingBuckets(List.of(expired, soon, mid, nonExp), ref);

        assertThat(buckets).hasSize(4);
        assertThat(buckets.get(0).totalUnits()).isEqualTo(5);
        assertThat(buckets.get(0).valuation()).isEqualByComparingTo("500.00");
        assertThat(buckets.get(1).totalUnits()).isEqualTo(10);
        assertThat(buckets.get(2).totalUnits()).isEqualTo(20);
        assertThat(buckets.get(3).totalUnits()).isEqualTo(30);
    }

    @Test
    void computesSupplierCompositeScoresAndTiers() {
        BigDecimal score = calc.computeSupplierCompositeScore(
                new BigDecimal("96.00"), new BigDecimal("99.00"), new BigDecimal("95.00"));
        assertThat(score).isEqualByComparingTo("96.80");
        assertThat(calc.resolveSupplierTier(score)).isEqualTo("PLATINUM");
        assertThat(calc.resolveSupplierTier(new BigDecimal("89.00"))).isEqualTo("GOLD");
        assertThat(calc.resolveSupplierTier(new BigDecimal("78.00"))).isEqualTo("SILVER");
        assertThat(calc.resolveSupplierTier(new BigDecimal("60.00"))).isEqualTo("BRONZE");
    }

    @Test
    void buildsSupplyChainSnapshotFromOperationalEntities() {
        ProductEntity p = new ProductEntity();
        ReflectionTestUtils.setField(p, "id", 1L);
        p.setPurchasePrice(new BigDecimal("50.00"));

        InventoryEntity inv = inv(p, 100, null);

        SalesOrderEntity so = new SalesOrderEntity();
        so.setStatus(SalesOrderStatus.SHIPPED);

        InventoryMovementEntity mov = new InventoryMovementEntity();
        mov.setMovementType(MovementType.DISPATCH);
        mov.setQtyDelta(-25);

        CycleCountPlanEntity cc = new CycleCountPlanEntity();
        cc.setStatus(CycleCountStatus.RECONCILED);
        cc.setTotalVarianceUnits(2);

        DockAppointmentEntity appt = new DockAppointmentEntity();
        appt.setStatus(DockAppointmentStatus.COMPLETED);

        QualityHoldEntity hold = new QualityHoldEntity();
        hold.setProductId(1L);
        hold.setQuantity(4);
        hold.setStatus(QualityHoldStatus.QUARANTINED);

        OperationalAlertEntity alert = new OperationalAlertEntity();
        alert.setResolved(false);

        SupplyChainKpiSnapshot snap = calc.buildSnapshot(
                List.of(so), List.of(inv), List.of(mov), List.of(cc), List.of(appt), List.of(hold), List.of(alert)
        );

        assertThat(snap.orderFillRatePercent()).isEqualTo(100.0);
        assertThat(snap.onTimeDispatchPercent()).isEqualTo(100.0);
        assertThat(snap.inventoryTurnoverRatio()).isEqualTo(3.0);
        assertThat(snap.cycleAccuracyPercent()).isEqualTo(98.0);
        assertThat(snap.dockUtilizationPercent()).isEqualTo(100.0);
        assertThat(snap.activeQualityHolds()).isEqualTo(1L);
        assertThat(snap.openOperationalAlerts()).isEqualTo(1L);
        assertThat(snap.totalQuarantinedValue()).isEqualByComparingTo("200.00");
    }

    private InventoryEntity inv(ProductEntity p, int qty, LocalDate expiry) {
        InventoryEntity inv = new InventoryEntity();
        inv.setProduct(p);
        inv.setQuantityOnHand(qty);
        inv.setQuantityReserved(0);
        inv.setExpiryDate(expiry);
        return inv;
    }
}
