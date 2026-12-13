package com.wms.analytics;

import com.wms.dto.EnterpriseDtos.StockAgingBucket;
import com.wms.dto.EnterpriseDtos.SupplyChainKpiSnapshot;
import com.wms.entity.CatalogInventoryEntities.InventoryEntity;
import com.wms.entity.CatalogInventoryEntities.InventoryMovementEntity;
import com.wms.entity.CycleCountEntities.CycleCountPlanEntity;
import com.wms.entity.OrderProcurementEntities.SalesOrderEntity;
import com.wms.entity.PlanningAndQualityEntities.OperationalAlertEntity;
import com.wms.entity.PlanningAndQualityEntities.QualityHoldEntity;
import com.wms.entity.YardAndDockEntities.DockAppointmentEntity;
import com.wms.enums.CycleCountStatus;
import com.wms.enums.DockAppointmentStatus;
import com.wms.enums.MovementType;
import com.wms.enums.QualityHoldStatus;
import com.wms.enums.SalesOrderStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Aggregates end-to-end supply chain operational KPIs including fill rate,
 * inventory turnover, cycle count accuracy, dock utilization, and expiry aging buckets.
 */
@Component
public class SupplyChainKpiCalculator {

    public SupplyChainKpiSnapshot buildSnapshot(
            List<SalesOrderEntity> salesOrders,
            List<InventoryEntity> inventoryRows,
            List<InventoryMovementEntity> movements,
            List<CycleCountPlanEntity> cyclePlans,
            List<DockAppointmentEntity> dockAppointments,
            List<QualityHoldEntity> qualityHolds,
            List<OperationalAlertEntity> openAlerts) {

        double fillRate = computeOrderFillRate(salesOrders);
        double onTimeDispatch = computeOnTimeDispatch(salesOrders);
        double turnover = computeTurnoverRatio(inventoryRows, movements);
        double cycleAccuracy = computeCycleAccuracy(cyclePlans, inventoryRows);
        double dockUtil = computeDockCompletionRate(dockAppointments);

        long activeHolds = qualityHolds == null ? 0 : qualityHolds.stream()
                .filter(h -> h.getStatus() == QualityHoldStatus.QUARANTINED || h.getStatus() == QualityHoldStatus.UNDER_INSPECTION)
                .count();

        BigDecimal quarantinedValue = computeQuarantinedValue(qualityHolds, inventoryRows);
        long openAlertCount = openAlerts == null ? 0 : openAlerts.stream()
                .filter(a -> !Boolean.TRUE.equals(a.getResolved()))
                .count();

        return new SupplyChainKpiSnapshot(
                fillRate,
                onTimeDispatch,
                turnover,
                cycleAccuracy,
                dockUtil,
                activeHolds,
                openAlertCount,
                quarantinedValue
        );
    }

    public List<StockAgingBucket> buildExpiryAgingBuckets(List<InventoryEntity> inventoryRows, LocalDate referenceDate) {
        LocalDate today = referenceDate != null ? referenceDate : LocalDate.now();
        BucketAcc expired = new BucketAcc("Expired / Past Due");
        BucketAcc under30 = new BucketAcc("0-30 Days to Expiry");
        BucketAcc days31to90 = new BucketAcc("31-90 Days to Expiry");
        BucketAcc over90 = new BucketAcc("90+ Days / Non-Perishable");

        if (inventoryRows != null) {
            for (InventoryEntity inv : inventoryRows) {
                int qty = Math.max(0, inv.getQuantityOnHand() != null ? inv.getQuantityOnHand() : 0);
                if (qty == 0 || inv.getProduct() == null) {
                    continue;
                }
                BigDecimal val = inv.getProduct().getPurchasePrice().multiply(BigDecimal.valueOf(qty));
                if (inv.getExpiryDate() == null) {
                    over90.add(qty, val);
                } else {
                    long daysLeft = ChronoUnit.DAYS.between(today, inv.getExpiryDate());
                    if (daysLeft < 0) {
                        expired.add(qty, val);
                    } else if (daysLeft <= 30) {
                        under30.add(qty, val);
                    } else if (daysLeft <= 90) {
                        days31to90.add(qty, val);
                    } else {
                        over90.add(qty, val);
                    }
                }
            }
        }

        List<StockAgingBucket> list = new ArrayList<>(4);
        list.add(expired.toDto());
        list.add(under30.toDto());
        list.add(days31to90.toDto());
        list.add(over90.toDto());
        return list;
    }

    public BigDecimal computeSupplierCompositeScore(BigDecimal onTimeRate, BigDecimal qualityRate, BigDecimal fillRate) {
        BigDecimal ot = safePercent(onTimeRate);
        BigDecimal qr = safePercent(qualityRate);
        BigDecimal fr = safePercent(fillRate);
        return ot.multiply(BigDecimal.valueOf(0.40))
                .add(qr.multiply(BigDecimal.valueOf(0.35)))
                .add(fr.multiply(BigDecimal.valueOf(0.25)))
                .setScale(2, RoundingMode.HALF_UP);
    }

    public String resolveSupplierTier(BigDecimal compositeScore) {
        if (compositeScore == null) {
            return "BRONZE";
        }
        double score = compositeScore.doubleValue();
        if (score >= 95.0) return "PLATINUM";
        if (score >= 88.0) return "GOLD";
        if (score >= 75.0) return "SILVER";
        return "BRONZE";
    }

    private double computeOrderFillRate(List<SalesOrderEntity> orders) {
        if (orders == null || orders.isEmpty()) return 100.0;
        long eligible = orders.stream().filter(o -> o.getStatus() != SalesOrderStatus.DRAFT).count();
        if (eligible == 0) return 100.0;
        long fulfilledOrActive = orders.stream()
                .filter(o -> o.getStatus() != SalesOrderStatus.DRAFT && o.getStatus() != SalesOrderStatus.CANCELLED)
                .count();
        return round2((fulfilledOrActive * 100.0) / eligible);
    }

    private double computeOnTimeDispatch(List<SalesOrderEntity> orders) {
        if (orders == null || orders.isEmpty()) return 100.0;
        long active = orders.stream().filter(o -> o.getStatus() != SalesOrderStatus.CANCELLED).count();
        if (active == 0) return 100.0;
        long shipped = orders.stream()
                .filter(o -> o.getStatus() == SalesOrderStatus.SHIPPED || o.getStatus() == SalesOrderStatus.DELIVERED || o.getStatus() == SalesOrderStatus.CONFIRMED)
                .count();
        return round2((shipped * 100.0) / active);
    }

    private double computeTurnoverRatio(List<InventoryEntity> inventoryRows, List<InventoryMovementEntity> movements) {
        long onHand = inventoryRows == null ? 0 : inventoryRows.stream().mapToLong(i -> Math.max(0, i.getQuantityOnHand())).sum();
        if (onHand == 0 || movements == null || movements.isEmpty()) return 0.0;
        long outbound = movements.stream()
                .filter(m -> m.getMovementType() == MovementType.DISPATCH || m.getMovementType() == MovementType.TRANSFER_OUT)
                .mapToLong(m -> Math.abs(m.getQtyDelta() != null ? m.getQtyDelta() : 0))
                .sum();
        return round2((outbound * 12.0) / onHand);
    }

    private double computeCycleAccuracy(List<CycleCountPlanEntity> plans, List<InventoryEntity> inventoryRows) {
        if (plans == null || plans.isEmpty()) return 100.0;
        long reconciledCount = plans.stream().filter(p -> p.getStatus() == CycleCountStatus.RECONCILED).count();
        if (reconciledCount == 0) return 100.0;
        long absVariance = plans.stream()
                .filter(p -> p.getStatus() == CycleCountStatus.RECONCILED)
                .mapToLong(p -> Math.abs(p.getTotalVarianceUnits() != null ? p.getTotalVarianceUnits() : 0))
                .sum();
        long onHand = inventoryRows == null ? 0 : inventoryRows.stream().mapToLong(i -> Math.max(0, i.getQuantityOnHand())).sum();
        if (onHand == 0) return absVariance == 0 ? 100.0 : 95.0;
        return Math.max(0.0, round2(100.0 - ((absVariance * 100.0) / Math.max(onHand, absVariance))));
    }

    private double computeDockCompletionRate(List<DockAppointmentEntity> appointments) {
        if (appointments == null || appointments.isEmpty()) return 0.0;
        long completed = appointments.stream().filter(a -> a.getStatus() == DockAppointmentStatus.COMPLETED).count();
        return round2((completed * 100.0) / appointments.size());
    }

    private BigDecimal computeQuarantinedValue(List<QualityHoldEntity> holds, List<InventoryEntity> inventoryRows) {
        if (holds == null || holds.isEmpty() || inventoryRows == null) return BigDecimal.ZERO;
        BigDecimal total = BigDecimal.ZERO;
        for (QualityHoldEntity h : holds) {
            if (h.getStatus() == QualityHoldStatus.QUARANTINED || h.getStatus() == QualityHoldStatus.UNDER_INSPECTION) {
                BigDecimal unitPrice = inventoryRows.stream()
                        .filter(i -> i.getProduct() != null && i.getProduct().getId().equals(h.getProductId()))
                        .map(i -> i.getProduct().getPurchasePrice())
                        .findFirst()
                        .orElse(BigDecimal.ZERO);
                total = total.add(unitPrice.multiply(BigDecimal.valueOf(Math.max(0, h.getQuantity()))));
            }
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal safePercent(BigDecimal v) {
        if (v == null) return BigDecimal.ZERO;
        if (v.compareTo(BigDecimal.ZERO) < 0) return BigDecimal.ZERO;
        if (v.compareTo(BigDecimal.valueOf(100)) > 0) return BigDecimal.valueOf(100);
        return v;
    }

    private double round2(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    private static class BucketAcc {
        private final String label;
        private int skuCount = 0;
        private long totalUnits = 0;
        private BigDecimal valuation = BigDecimal.ZERO;

        BucketAcc(String label) { this.label = label; }

        void add(int qty, BigDecimal value) {
            skuCount++;
            totalUnits += qty;
            valuation = valuation.add(value);
        }

        StockAgingBucket toDto() {
            return new StockAgingBucket(label, skuCount, totalUnits, valuation.setScale(2, RoundingMode.HALF_UP));
        }
    }
}
