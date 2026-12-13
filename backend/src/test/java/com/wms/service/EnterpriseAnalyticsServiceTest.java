package com.wms.service;

import com.wms.analytics.*;
import com.wms.repository.EnterpriseWmsRepositories.*;
import com.wms.repository.WmsRepositories.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EnterpriseAnalyticsServiceTest {

    @Mock private InventoryRepo inventoryRepo;
    @Mock private BinRepo binRepo;
    @Mock private MovementRepo movementRepo;
    @Mock private SalesOrderRepo salesRepo;
    @Mock private ReorderPolicyRepo policyRepo;
    @Mock private CycleCountPlanRepo cycleRepo;
    @Mock private DockAppointmentRepo dockRepo;
    @Mock private QualityHoldRepo holdRepo;
    @Mock private OperationalAlertRepo alertRepo;

    private EnterpriseAnalyticsService service;

    @BeforeEach
    void setUp() {
        service = new EnterpriseAnalyticsService(
                new AbcAnalysisEngine(),
                new ReplenishmentForecastEngine(),
                new WarehouseSlottingOptimizer(),
                new SupplyChainKpiCalculator(),
                new InventoryValuationEngine(),
                inventoryRepo,
                binRepo,
                movementRepo,
                salesRepo,
                policyRepo,
                cycleRepo,
                dockRepo,
                holdRepo,
                alertRepo
        );
    }

    @Test
    void delegatesAllAnalyticsQueriesCleanlyOnEmptyRepositories() {
        when(inventoryRepo.findAll()).thenReturn(List.of());
        when(policyRepo.findAll()).thenReturn(List.of());
        when(binRepo.findAll()).thenReturn(List.of());
        when(salesRepo.findAll()).thenReturn(List.of());
        when(movementRepo.findAll()).thenReturn(List.of());
        when(cycleRepo.findAll()).thenReturn(List.of());
        when(dockRepo.findAll()).thenReturn(List.of());
        when(holdRepo.findAll()).thenReturn(List.of());
        when(alertRepo.findByResolvedFalseOrderByCreatedAtDesc()).thenReturn(List.of());

        assertThat(service.getAbcClassification().totalEvaluatedSkus()).isZero();
        assertThat(service.getReplenishmentRecommendations()).isEmpty();
        assertThat(service.getBinSlottingReport()).isEmpty();
        assertThat(service.getStockAgingReport()).hasSize(4);
        assertThat(service.getCategoryValuationBreakdown()).isEmpty();
        assertThat(service.getDeadStockReport(90)).isEmpty();
        assertThat(service.getSupplyChainKpis().orderFillRatePercent()).isEqualTo(100.0);
    }
}
