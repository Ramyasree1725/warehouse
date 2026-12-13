package com.wms.controller;

import com.wms.service.WmsControlTowerAnalyticsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * REST endpoint exposing aggregated executive Control Tower KPIs across all extended WMS subsystems.
 */
@RestController
@RequestMapping("/api/v1/control-tower")
public class WmsControlTowerController {

    private final WmsControlTowerAnalyticsService analyticsService;

    public WmsControlTowerController(WmsControlTowerAnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/snapshot")
    public Map<String, Object> getExecutiveSnapshot(@RequestParam(required = false) Long warehouseId) {
        return Map.of("success", true, "data", analyticsService.buildExecutiveControlTowerSnapshot(warehouseId));
    }
}
