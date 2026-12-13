package com.wms.controller;

import com.wms.dto.ColdChainDtos.*;
import com.wms.service.ColdChainTelemetryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST API endpoints for Cold-Chain zone monitoring, sensor telemetry ingestion,
 * thermal excursion CAPA resolution, and hazmat permit compliance.
 */
@RestController
@RequestMapping("/api/v1/cold-chain")
public class ColdChainController {

    private final ColdChainTelemetryService coldChainService;

    public ColdChainController(ColdChainTelemetryService coldChainService) {
        this.coldChainService = coldChainService;
    }

    @GetMapping("/overview")
    public Map<String, Object> getOverview() {
        return Map.of("success", true, "data", coldChainService.getOverviewMetrics());
    }

    @GetMapping("/zones")
    public Map<String, Object> listZones(@RequestParam(required = false) Long warehouseId) {
        return Map.of("success", true, "data", coldChainService.listZoneRules(warehouseId));
    }

    @PutMapping("/zones")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','INVENTORY_MANAGER')")
    public Map<String, Object> upsertZoneRule(
            @Valid @RequestBody UpsertTemperatureZoneRuleRequest req,
            Authentication auth) {
        return Map.of("success", true, "data", coldChainService.upsertZoneRule(req, auth.getName()));
    }

    @GetMapping("/zones/summaries")
    public Map<String, Object> getZoneSummaries() {
        return Map.of("success", true, "data", coldChainService.getZoneTelemetrySummaries());
    }

    @GetMapping("/readings")
    public Map<String, Object> listReadings(@RequestParam(required = false) Long zoneRuleId) {
        return Map.of("success", true, "data", coldChainService.listRecentReadings(zoneRuleId));
    }

    @PostMapping("/readings")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','INVENTORY_MANAGER','WAREHOUSE_STAFF')")
    public ResponseEntity<Map<String, Object>> ingestReading(
            @Valid @RequestBody IngestSensorReadingRequest req,
            Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("success", true, "data", coldChainService.ingestReading(req, auth.getName())));
    }

    @GetMapping("/excursions")
    public Map<String, Object> listExcursions(@RequestParam(defaultValue = "false") boolean openOnly) {
        return Map.of("success", true, "data", coldChainService.listExcursions(openOnly));
    }

    @PatchMapping("/excursions/{excursionId}/resolve")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','INVENTORY_MANAGER')")
    public Map<String, Object> resolveExcursion(
            @PathVariable Long excursionId,
            @Valid @RequestBody ResolveExcursionRequest req,
            Authentication auth) {
        return Map.of("success", true, "data", coldChainService.resolveExcursion(excursionId, req, auth.getName()));
    }

    @GetMapping("/hazmat/permits")
    public Map<String, Object> listHazmatPermits(@RequestParam(required = false) Long warehouseId) {
        return Map.of("success", true, "data", coldChainService.listHazmatPermits(warehouseId));
    }

    @PostMapping("/hazmat/permits")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER')")
    public ResponseEntity<Map<String, Object>> registerPermit(
            @Valid @RequestBody RegisterHazmatPermitRequest req,
            Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("success", true, "data", coldChainService.registerHazmatPermit(req, auth.getName())));
    }

    @PostMapping("/hazmat/compatibility-check")
    public Map<String, Object> checkHazmatCompatibility(@Valid @RequestBody HazmatCompatibilityCheckRequest req) {
        return Map.of("success", true, "data", coldChainService.evaluateHazmatCompatibility(req));
    }
}
