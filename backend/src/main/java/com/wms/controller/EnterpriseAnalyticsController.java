package com.wms.controller;

import com.wms.service.EnterpriseAnalyticsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * REST endpoints exposing ABC classification, replenishment forecasts,
 * bin slotting utilization, stock aging, and supply chain KPIs.
 */
@RestController
@RequestMapping("/api/v1/analytics")
public class EnterpriseAnalyticsController {

    private final EnterpriseAnalyticsService analyticsService;

    public EnterpriseAnalyticsController(EnterpriseAnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/abc")
    public Map<String, Object> getAbcReport() {
        return Map.of("success", true, "data", analyticsService.getAbcClassification());
    }

    @GetMapping("/replenishment")
    public Map<String, Object> getReplenishmentRecommendations() {
        return Map.of("success", true, "data", analyticsService.getReplenishmentRecommendations());
    }

    @GetMapping("/bin-slotting")
    public Map<String, Object> getBinSlottingReport() {
        return Map.of("success", true, "data", analyticsService.getBinSlottingReport());
    }

    @GetMapping("/stock-aging")
    public Map<String, Object> getStockAgingReport() {
        return Map.of("success", true, "data", analyticsService.getStockAgingReport());
    }

    @GetMapping("/supply-chain-kpis")
    public Map<String, Object> getSupplyChainKpis() {
        return Map.of("success", true, "data", analyticsService.getSupplyChainKpis());
    }

    @GetMapping("/valuation-breakdown")
    public Map<String, Object> getValuationBreakdown() {
        return Map.of("success", true, "data", analyticsService.getCategoryValuationBreakdown());
    }

    @GetMapping("/dead-stock")
    public Map<String, Object> getDeadStock(@RequestParam(defaultValue = "90") int inactiveDays) {
        return Map.of("success", true, "data", analyticsService.getDeadStockReport(inactiveDays));
    }
}
