package com.wms.controller;

import com.wms.dto.ColdChainDtos.ColdChainOverviewMetrics;
import com.wms.dto.CrossDockDtos.CrossDockSummaryMetrics;
import com.wms.dto.KittingDtos.KittingOverviewMetrics;
import com.wms.dto.RmaInspectionDtos.RmaOverviewMetrics;
import com.wms.dto.SlottingDtos.SlottingMatrixOverview;
import com.wms.entity.ColdChainEntities.TemperatureZoneRuleEntity;
import com.wms.entity.CrossDockEntities.StagingLaneEntity;
import com.wms.entity.FreightPackagingEntities.CartonDefinitionEntity;
import com.wms.entity.KittingEntities.KitBomDefinitionEntity;
import com.wms.entity.RmaInspectionEntities.RmaInspectionOrderEntity;
import com.wms.entity.SlottingEntities.BinDimensionSpecEntity;
import com.wms.enums.ColdChainEnums.ThermalZoneBand;
import com.wms.enums.CrossDockEnums.StagingLaneStatus;
import com.wms.enums.CrossDockEnums.StagingLaneType;
import com.wms.enums.FreightPackagingEnums.CartonType;
import com.wms.enums.KittingEnums.BomStatus;
import com.wms.enums.RmaInspectionEnums.RmaOrderStatus;
import com.wms.enums.SlottingEnums.ErgonomicTier;
import com.wms.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ExtendedWmsControllersTest {

    @Mock private CrossDockService crossDockService;
    @Mock private ColdChainTelemetryService coldChainService;
    @Mock private SlottingOptimizationService slottingService;
    @Mock private FreightCartonizationService freightService;
    @Mock private RmaInspectionService rmaService;
    @Mock private KittingAssemblyService kittingService;
    @Mock private WmsControlTowerAnalyticsService controlTowerService;

    private MockMvc mockMvc;
    private Authentication auth;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(
                new CrossDockController(crossDockService),
                new ColdChainController(coldChainService),
                new SlottingController(slottingService),
                new FreightCartonizationController(freightService),
                new RmaInspectionController(rmaService),
                new KittingAssemblyController(kittingService),
                new WmsControlTowerController(controlTowerService)
        ).build();
        auth = new UsernamePasswordAuthenticationToken("superadmin@wms.demo", "n/a");
    }

    @Test
    void crossDockSummaryAndCreateLaneEndpointsReturnSuccess() throws Exception {
        when(crossDockService.getSummaryMetrics()).thenReturn(
                new CrossDockSummaryMetrics(12, 4, 7, 1, 6, 2, 42.5, 95.0, 3));

        mockMvc.perform(get("/api/v1/cross-dock/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.totalOrders").value(12))
                .andExpect(jsonPath("$.data.slaCompliancePercent").value(95.0));

        StagingLaneEntity lane = new StagingLaneEntity();
        lane.setLaneCode("CD-LANE-01");
        lane.setZoneCode("FLOW-1");
        lane.setLaneType(StagingLaneType.FLOW_THROUGH_DIRECT);
        lane.setStatus(StagingLaneStatus.AVAILABLE);
        when(crossDockService.createStagingLane(any(), eq("superadmin@wms.demo"))).thenReturn(lane);

        String laneBody = """
                {
                  "warehouseId": 1,
                  "laneCode": "CD-LANE-01",
                  "zoneCode": "FLOW-1",
                  "laneType": "FLOW_THROUGH_DIRECT",
                  "maxPalletCapacity": 20,
                  "maxWeightKg": 15000,
                  "supportsColdChain": false
                }
                """;

        mockMvc.perform(post("/api/v1/cross-dock/lanes")
                        .principal(auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(laneBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.laneCode").value("CD-LANE-01"));
    }

    @Test
    void coldChainOverviewAndZonesEndpointsReturnExpectedPayloads() throws Exception {
        when(coldChainService.getOverviewMetrics()).thenReturn(
                new ColdChainOverviewMetrics(4, 120, 1, 3, 1, 98.5));

        mockMvc.perform(get("/api/v1/cold-chain/overview"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.monitoredZones").value(4))
                .andExpect(jsonPath("$.data.overallCompliancePercent").value(98.5));

        TemperatureZoneRuleEntity zone = new TemperatureZoneRuleEntity();
        zone.setZoneCode("PHARMA-01");
        zone.setThermalBand(ThermalZoneBand.CHILLED_PHARMA);
        when(coldChainService.listZoneRules(1L)).thenReturn(List.of(zone));

        mockMvc.perform(get("/api/v1/cold-chain/zones").param("warehouseId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].zoneCode").value("PHARMA-01"));
    }

    @Test
    void slottingOverviewAndBinUpsertEndpointsWork() throws Exception {
        when(slottingService.getMatrixOverview(1L)).thenReturn(
                new SlottingMatrixOverview(30, 50, 8, 12, 82.5, 1450.0, Map.of("AX", 10L)));

        mockMvc.perform(get("/api/v1/slotting/overview").param("warehouseId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalBins").value(30))
                .andExpect(jsonPath("$.data.goldenZoneACoveragePercent").value(82.5));

        BinDimensionSpecEntity spec = new BinDimensionSpecEntity();
        spec.setBinCode("A-01-GZ");
        spec.setErgonomicTier(ErgonomicTier.GOLDEN_ZONE_WAIST);
        when(slottingService.upsertBinSpec(any(), eq("superadmin@wms.demo"))).thenReturn(spec);

        String binJson = """
                {
                  "warehouseId": 1,
                  "binCode": "A-01-GZ",
                  "zoneCode": "PICK",
                  "ergonomicTier": "GOLDEN_ZONE_WAIST",
                  "distanceFromPackMeters": 8,
                  "lengthCm": 120,
                  "widthCm": 100,
                  "heightCm": 140,
                  "maxWeightKg": 500
                }
                """;

        mockMvc.perform(put("/api/v1/slotting/bins")
                        .principal(auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(binJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.binCode").value("A-01-GZ"));
    }

    @Test
    void freightCartonsEndpointReturnsCatalog() throws Exception {
        CartonDefinitionEntity carton = new CartonDefinitionEntity();
        carton.setCartonCode("BOX-40");
        carton.setCartonType(CartonType.CORRUGATED_SINGLE_WALL);
        carton.setUnitCostInr(BigDecimal.valueOf(38));
        when(freightService.listCartons()).thenReturn(List.of(carton));

        mockMvc.perform(get("/api/v1/freight-cartonization/cartons"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].cartonCode").value("BOX-40"));
    }

    @Test
    void rmaAndKittingEndpointsReturnMetricsAndOrders() throws Exception {
        when(rmaService.getOverviewMetrics()).thenReturn(
                new RmaOverviewMetrics(9, 2, 3, 1, BigDecimal.valueOf(45000), BigDecimal.valueOf(12000)));
        RmaInspectionOrderEntity rmaOrder = new RmaInspectionOrderEntity();
        rmaOrder.setRmaCode("RMA-4001");
        rmaOrder.setStatus(RmaOrderStatus.IN_INSPECTION);
        when(rmaService.listRmaOrders()).thenReturn(List.of(rmaOrder));

        mockMvc.perform(get("/api/v1/rma-inspection/overview"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalRmaOrders").value(9));

        mockMvc.perform(get("/api/v1/rma-inspection/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].rmaCode").value("RMA-4001"));

        when(kittingService.getOverview()).thenReturn(
                new KittingOverviewMetrics(4, 2, 10, 5, BigDecimal.valueOf(8400)));
        KitBomDefinitionEntity bom = new KitBomDefinitionEntity();
        bom.setBomCode("BOM-BUNDLE-1");
        bom.setStatus(BomStatus.ACTIVE);
        when(kittingService.listBoms()).thenReturn(List.of(bom));

        mockMvc.perform(get("/api/v1/kitting/overview"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.activeBoms").value(4));

        mockMvc.perform(get("/api/v1/kitting/boms"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].bomCode").value("BOM-BUNDLE-1"));
    }

    @Test
    void controlTowerSnapshotReturnsAggregatedHealthScore() throws Exception {
        when(controlTowerService.buildExecutiveControlTowerSnapshot(null)).thenReturn(
                Map.of("compositeOperationalHealthScore", 92.4, "healthBand", "OPTIMAL"));

        mockMvc.perform(get("/api/v1/control-tower/snapshot"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.compositeOperationalHealthScore").value(92.4))
                .andExpect(jsonPath("$.data.healthBand").value("OPTIMAL"));
    }
}
