package com.wms.controller;

import com.wms.dto.EnterpriseDtos.CreateCycleCountRequest;
import com.wms.dto.EnterpriseDtos.SubmitCycleCountRequest;
import com.wms.service.CycleCountService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST endpoints for physical cycle count planning, count submission, and ledger reconciliation.
 */
@RestController
@RequestMapping("/api/v1/cycle-counts")
public class CycleCountController {

    private final CycleCountService cycleCountService;

    public CycleCountController(CycleCountService cycleCountService) {
        this.cycleCountService = cycleCountService;
    }

    @GetMapping
    public Map<String, Object> listPlans() {
        return Map.of("success", true, "data", cycleCountService.listPlans());
    }

    @GetMapping("/{id}")
    public Map<String, Object> getPlan(@PathVariable Long id) {
        return Map.of("success", true, "data", cycleCountService.getPlanDetails(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','INVENTORY_MANAGER')")
    public ResponseEntity<Map<String, Object>> createPlan(
            @Valid @RequestBody CreateCycleCountRequest req,
            Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("success", true, "data", cycleCountService.createPlan(req, auth.getName())));
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','INVENTORY_MANAGER','WAREHOUSE_STAFF')")
    public Map<String, Object> submitCounts(
            @PathVariable Long id,
            @Valid @RequestBody SubmitCycleCountRequest req,
            Authentication auth) {
        return Map.of("success", true, "data", cycleCountService.submitCounts(id, req, auth.getName()));
    }

    @PatchMapping("/{id}/reconcile")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','INVENTORY_MANAGER')")
    public Map<String, Object> reconcile(@PathVariable Long id, Authentication auth) {
        return Map.of("success", true, "data", cycleCountService.approveAndReconcile(id, auth.getName()));
    }

    @PatchMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER')")
    public Map<String, Object> cancel(@PathVariable Long id, Authentication auth) {
        return Map.of("success", true, "data", cycleCountService.cancelPlan(id, auth.getName()));
    }
}
