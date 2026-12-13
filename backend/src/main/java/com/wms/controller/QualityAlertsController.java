package com.wms.controller;

import com.wms.dto.EnterpriseDtos.CreateQualityHoldRequest;
import com.wms.dto.EnterpriseDtos.ResolveQualityHoldRequest;
import com.wms.dto.EnterpriseDtos.UpsertReorderPolicyRequest;
import com.wms.service.QualityAndAlertsService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST endpoints for quality quarantine holds, reorder policies, operational alerts, and supplier scorecards.
 */
@RestController
@RequestMapping("/api/v1")
public class QualityAlertsController {

    private final QualityAndAlertsService qaService;

    public QualityAlertsController(QualityAndAlertsService qaService) {
        this.qaService = qaService;
    }

    @GetMapping("/quality-holds")
    public Map<String, Object> listQualityHolds() {
        return Map.of("success", true, "data", qaService.listQualityHolds());
    }

    @PostMapping("/quality-holds")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','INVENTORY_MANAGER','WAREHOUSE_STAFF')")
    public ResponseEntity<Map<String, Object>> createQualityHold(
            @Valid @RequestBody CreateQualityHoldRequest req,
            Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("success", true, "data", qaService.createQualityHold(req, auth.getName())));
    }

    @PatchMapping("/quality-holds/{id}/resolve")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','INVENTORY_MANAGER')")
    public Map<String, Object> resolveQualityHold(
            @PathVariable Long id,
            @Valid @RequestBody ResolveQualityHoldRequest req,
            Authentication auth) {
        return Map.of("success", true, "data", qaService.resolveQualityHold(id, req, auth.getName()));
    }

    @GetMapping("/reorder-policies")
    public Map<String, Object> listReorderPolicies() {
        return Map.of("success", true, "data", qaService.listReorderPolicies());
    }

    @PutMapping("/reorder-policies")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','INVENTORY_MANAGER','PROCUREMENT_MANAGER','WAREHOUSE_MANAGER')")
    public Map<String, Object> upsertReorderPolicy(
            @Valid @RequestBody UpsertReorderPolicyRequest req,
            Authentication auth) {
        return Map.of("success", true, "data", qaService.upsertReorderPolicy(req, auth.getName()));
    }

    @GetMapping("/alerts")
    public Map<String, Object> listAlerts(@RequestParam(defaultValue = "false") boolean unresolvedOnly) {
        return Map.of("success", true, "data", qaService.listAlerts(unresolvedOnly));
    }

    @PostMapping("/alerts/scan")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','INVENTORY_MANAGER')")
    public Map<String, Object> scanAlerts(Authentication auth) {
        return Map.of("success", true, "data", qaService.scanAndGenerateAlerts(auth.getName()));
    }

    @PatchMapping("/alerts/{id}/acknowledge")
    public Map<String, Object> acknowledgeAlert(@PathVariable Long id, Authentication auth) {
        return Map.of("success", true, "data", qaService.acknowledgeAlert(id, auth.getName()));
    }

    @PatchMapping("/alerts/{id}/resolve")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','INVENTORY_MANAGER')")
    public Map<String, Object> resolveAlert(@PathVariable Long id, Authentication auth) {
        return Map.of("success", true, "data", qaService.resolveAlert(id, auth.getName()));
    }

    @GetMapping("/supplier-scorecards")
    public Map<String, Object> listScorecards() {
        return Map.of("success", true, "data", qaService.listScorecards());
    }

    @PostMapping("/supplier-scorecards/refresh")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','PROCUREMENT_MANAGER','WAREHOUSE_MANAGER')")
    public Map<String, Object> refreshScorecards(Authentication auth) {
        return Map.of("success", true, "data", qaService.refreshSupplierScorecards(auth.getName()));
    }
}
