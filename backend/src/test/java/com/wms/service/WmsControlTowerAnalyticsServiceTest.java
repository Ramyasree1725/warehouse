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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WmsControlTowerAnalyticsServiceTest {

    @Mock private CrossDockService crossDockService;
    @Mock private ColdChainTelemetryService coldChainService;
    @Mock private SlottingOptimizationService slottingService;
    @Mock private RmaInspectionService rmaService;
    @Mock private KittingAssemblyService kittingService;
    @Mock private CartonizationPlanRepo planRepo;
    @Mock private FreightQuoteRepo quoteRepo;

    private WmsControlTowerAnalyticsService analyticsService;

    @BeforeEach
    void setUp() {
        analyticsService = new WmsControlTowerAnalyticsService(
                crossDockService,
                coldChainService,
                slottingService,
                rmaService,
                kittingService,
                planRepo,
                quoteRepo
        );
    }

    @Test
    void buildExecutiveControlTowerSnapshot_computesOptimalHealthAndFreightSpend() {
        when(crossDockService.getSummaryMetrics()).thenReturn(
                new CrossDockSummaryMetrics(10, 2, 8, 0, 5, 1, 35.0, 96.0, 1));
        when(coldChainService.getOverviewMetrics()).thenReturn(
                new ColdChainOverviewMetrics(4, 200, 0, 2, 0, 99.0));
        when(slottingService.getMatrixOverview(1L)).thenReturn(
                new SlottingMatrixOverview(25, 40, 3, 12, 92.0, 720.0, Map.of("AX", 10L)));
        when(rmaService.getOverviewMetrics()).thenReturn(
                new RmaOverviewMetrics(6, 1, 2, 0, BigDecimal.valueOf(18500), BigDecimal.valueOf(5000)));
        when(kittingService.getOverview()).thenReturn(
                new KittingOverviewMetrics(3, 1, 8, 2, BigDecimal.valueOf(6400)));

        CartonizationPlanEntity p1 = new CartonizationPlanEntity();
        p1.setAverageFillPct(BigDecimal.valueOf(84.0));
        CartonizationPlanEntity p2 = new CartonizationPlanEntity();
        p2.setAverageFillPct(BigDecimal.valueOf(78.0));
        when(planRepo.findAll()).thenReturn(List.of(p1, p2));

        FreightQuoteEntity selectedQuote = new FreightQuoteEntity();
        selectedQuote.setStatus(QuoteStatus.SELECTED);
        selectedQuote.setTotalFreightInr(BigDecimal.valueOf(1240.50));

        FreightQuoteEntity unselectedQuote = new FreightQuoteEntity();
        unselectedQuote.setStatus(QuoteStatus.QUOTED);
        unselectedQuote.setTotalFreightInr(BigDecimal.valueOf(1890.00));
        when(quoteRepo.findAll()).thenReturn(List.of(selectedQuote, unselectedQuote));

        Map<String, Object> snapshot = analyticsService.buildExecutiveControlTowerSnapshot(1L);

        double score = (double) snapshot.get("compositeOperationalHealthScore");
        assertTrue(score >= 90.0);
        assertEquals("OPTIMAL", snapshot.get("healthBand"));

        @SuppressWarnings("unchecked")
        Map<String, Object> freightStats = (Map<String, Object>) snapshot.get("freightAndPackaging");
        assertEquals(2, freightStats.get("totalCartonizationPlans"));
        assertEquals(81.0, freightStats.get("averageVolumeFillPct"));
        assertEquals(new BigDecimal("1240.50"), freightStats.get("awardedFreightSpendInr"));
    }

    @Test
    void computeCompositeHealthScore_clampsAndClassifiesLowerScores() {
        CrossDockSummaryMetrics cd = new CrossDockSummaryMetrics(5, 3, 1, 1, 2, 2, 90.0, 50.0, 4);
        ColdChainOverviewMetrics cc = new ColdChainOverviewMetrics(2, 50, 3, 1, 1, 60.0);
        SlottingMatrixOverview sl = new SlottingMatrixOverview(10, 20, 10, 0, 40.0, 900.0, Map.of());

        double score = analyticsService.computeCompositeHealthScore(cd, cc, sl, 50.0);
        assertEquals(52.1, score);
    }
}
