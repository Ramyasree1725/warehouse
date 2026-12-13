package com.wms.service;

import com.wms.analytics.*;
import com.wms.analytics.InventoryValuationEngine.CategoryValuationRow;
import com.wms.analytics.InventoryValuationEngine.DeadStockCandidate;
import com.wms.dto.EnterpriseDtos.*;
import com.wms.repository.EnterpriseWmsRepositories.*;
import com.wms.repository.WmsRepositories.*;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Coordinates enterprise analytics queries across inventory, replenishment,
 * bin slotting utilization, expiry aging, valuation breakdowns, and supply chain KPIs.
 */
@Service
public class EnterpriseAnalyticsService {

    private final AbcAnalysisEngine abcEngine;
    private final ReplenishmentForecastEngine forecastEngine;
    private final WarehouseSlottingOptimizer slottingOptimizer;
    private final SupplyChainKpiCalculator kpiCalculator;
    private final InventoryValuationEngine valuationEngine;
    private final InventoryRepo inventoryRepo;
    private final BinRepo binRepo;
    private final MovementRepo movementRepo;
    private final SalesOrderRepo salesRepo;
    private final ReorderPolicyRepo policyRepo;
    private final CycleCountPlanRepo cycleRepo;
    private final DockAppointmentRepo dockRepo;
    private final QualityHoldRepo holdRepo;
    private final OperationalAlertRepo alertRepo;

    public EnterpriseAnalyticsService(
            AbcAnalysisEngine abcEngine,
            ReplenishmentForecastEngine forecastEngine,
            WarehouseSlottingOptimizer slottingOptimizer,
            SupplyChainKpiCalculator kpiCalculator,
            InventoryValuationEngine valuationEngine,
            InventoryRepo inventoryRepo,
            BinRepo binRepo,
            MovementRepo movementRepo,
            SalesOrderRepo salesRepo,
            ReorderPolicyRepo policyRepo,
            CycleCountPlanRepo cycleRepo,
            DockAppointmentRepo dockRepo,
            QualityHoldRepo holdRepo,
            OperationalAlertRepo alertRepo) {
        this.abcEngine = abcEngine;
        this.forecastEngine = forecastEngine;
        this.slottingOptimizer = slottingOptimizer;
        this.kpiCalculator = kpiCalculator;
        this.valuationEngine = valuationEngine;
        this.inventoryRepo = inventoryRepo;
        this.binRepo = binRepo;
        this.movementRepo = movementRepo;
        this.salesRepo = salesRepo;
        this.policyRepo = policyRepo;
        this.cycleRepo = cycleRepo;
        this.dockRepo = dockRepo;
        this.holdRepo = holdRepo;
        this.alertRepo = alertRepo;
    }

    public AbcSummaryReport getAbcClassification() {
        return abcEngine.classifyInventory(inventoryRepo.findAll());
    }

    public List<ReplenishmentRecommendation> getReplenishmentRecommendations() {
        return forecastEngine.evaluateReplenishment(inventoryRepo.findAll(), policyRepo.findAll());
    }

    public List<BinSlottingRecommendation> getBinSlottingReport() {
        return slottingOptimizer.analyzeBinUtilization(binRepo.findAll(), inventoryRepo.findAll());
    }

    public List<StockAgingBucket> getStockAgingReport() {
        return kpiCalculator.buildExpiryAgingBuckets(inventoryRepo.findAll(), LocalDate.now());
    }

    public SupplyChainKpiSnapshot getSupplyChainKpis() {
        return kpiCalculator.buildSnapshot(
                salesRepo.findAll(),
                inventoryRepo.findAll(),
                movementRepo.findAll(),
                cycleRepo.findAll(),
                dockRepo.findAll(),
                holdRepo.findAll(),
                alertRepo.findByResolvedFalseOrderByCreatedAtDesc()
        );
    }

    public List<CategoryValuationRow> getCategoryValuationBreakdown() {
        return valuationEngine.computeCategoryValuation(inventoryRepo.findAll());
    }

    public List<DeadStockCandidate> getDeadStockReport(int inactiveDays) {
        return valuationEngine.detectDeadStock(inventoryRepo.findAll(), movementRepo.findAll(), inactiveDays, LocalDateTime.now());
    }
}
