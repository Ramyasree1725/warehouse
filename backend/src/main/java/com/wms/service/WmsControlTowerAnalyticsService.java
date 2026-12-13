package com.wms.service;

import com.wms.dto.ColdChainDtos.ColdChainOverviewMetrics;
import com.wms.dto.CrossDockDtos.CrossDockSummaryMetrics;
import com.wms.dto.KittingDtos.KittingOverviewMetrics;
import com.wms.dto.RmaInspectionDtos.RmaOverviewMetrics;
import com.wms.dto.SlottingDtos.SlottingMatrixOverview;
import com.wms.entity.FreightPackagingEntities.CartonizationPlanEntity;
import com.wms.entity.FreightPackagingEntities.FreightQuoteEntity;
import com.wms.enums.FreightPackagingEnums.QuoteStatus;
import com.wms.repository.FreightPackagingRepositories.CartonizationPlanRepo;
import com.wms.repository.FreightPackagingRepositories.FreightQuoteRepo;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Aggregates real-time operational health scores and executive KPIs across
 * Cross-Docking, Cold-Chain Telemetry, Slotting Optimization, Cartonization/Freight,
 * Reverse Logistics RMA, and Kitting/VAS subsystems.
 */
@Service
public class WmsControlTowerAnalyticsService {

    private final CrossDockService crossDockService;
    private final ColdChainTelemetryService coldChainService;
    private final SlottingOptimizationService slottingService;
    private final RmaInspectionService rmaService;
    private final KittingAssemblyService kittingService;
    private final CartonizationPlanRepo planRepo;
    private final FreightQuoteRepo quoteRepo;

    public WmsControlTowerAnalyticsService(
            CrossDockService crossDockService,
            ColdChainTelemetryService coldChainService,
            SlottingOptimizationService slottingService,
            RmaInspectionService rmaService,
            KittingAssemblyService kittingService,
            CartonizationPlanRepo planRepo,
            FreightQuoteRepo quoteRepo) {
        this.crossDockService = crossDockService;
        this.coldChainService = coldChainService;
        this.slottingService = slottingService;
        this.rmaService = rmaService;
        this.kittingService = kittingService;
        this.planRepo = planRepo;
        this.quoteRepo = quoteRepo;
    }

    public Map<String, Object> buildExecutiveControlTowerSnapshot(Long warehouseId) {
        CrossDockSummaryMetrics cd = crossDockService.getSummaryMetrics();
        ColdChainOverviewMetrics cc = coldChainService.getOverviewMetrics();
        SlottingMatrixOverview sl = slottingService.getMatrixOverview(warehouseId);
        RmaOverviewMetrics rma = rmaService.getOverviewMetrics();
        KittingOverviewMetrics kit = kittingService.getOverview();

        List<CartonizationPlanEntity> plans = planRepo.findAll();
        List<FreightQuoteEntity> quotes = quoteRepo.findAll();

        double avgBoxFill = plans.isEmpty() ? 0.0 : plans.stream()
                .mapToDouble(p -> p.getAverageFillPct().doubleValue())
                .average()
                .orElse(0.0);

        BigDecimal totalAwardedFreight = quotes.stream()
                .filter(q -> q.getStatus() == QuoteStatus.SELECTED || q.getStatus() == QuoteStatus.BOOKED)
                .map(FreightQuoteEntity::getTotalFreightInr)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        double compositeHealthScore = computeCompositeHealthScore(cd, cc, sl, avgBoxFill);

        Map<String, Object> freightStats = new LinkedHashMap<>();
        freightStats.put("totalCartonizationPlans", plans.size());
        freightStats.put("averageVolumeFillPct", Math.round(avgBoxFill * 10.0) / 10.0);
        freightStats.put("totalQuotesGenerated", quotes.size());
        freightStats.put("awardedFreightSpendInr", totalAwardedFreight);

        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("compositeOperationalHealthScore", compositeHealthScore);
        snapshot.put("healthBand", classifyHealthBand(compositeHealthScore));
        snapshot.put("crossDock", cd);
        snapshot.put("coldChain", cc);
        snapshot.put("slotting", sl);
        snapshot.put("freightAndPackaging", freightStats);
        snapshot.put("rmaReverseLogistics", rma);
        snapshot.put("kittingAndVas", kit);
        return snapshot;
    }

    public double computeCompositeHealthScore(
            CrossDockSummaryMetrics cd,
            ColdChainOverviewMetrics cc,
            SlottingMatrixOverview sl,
            double avgBoxFillPct) {
        double crossDockScore = cd.slaCompliancePercent();
        double coldChainScore = cc.overallCompliancePercent();
        double slottingScore = sl.goldenZoneACoveragePercent();
        double packScore = avgBoxFillPct > 0 ? Math.min(100.0, avgBoxFillPct * 1.15) : 80.0;

        double weighted = (crossDockScore * 0.25)
                + (coldChainScore * 0.35)
                + (slottingScore * 0.25)
                + (packScore * 0.15);

        return Math.round(Math.max(0.0, Math.min(100.0, weighted)) * 10.0) / 10.0;
    }

    private String classifyHealthBand(double score) {
        if (score >= 90.0) return "OPTIMAL";
        if (score >= 75.0) return "HEALTHY";
        if (score >= 55.0) return "WARNING";
        return "CRITICAL";
    }
}
