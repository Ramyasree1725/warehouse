package com.wms.controller;

import com.wms.dto.ExtendedEnterpriseDtos.*;
import com.wms.service.AutomationAndTrackingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST endpoints for shipment milestone events, compliance checklists, and automation rules.
 */
@RestController
@RequestMapping("/api/v1")
public class AutomationAndTrackingController {

    private final AutomationAndTrackingService trackingService;

    public AutomationAndTrackingController(AutomationAndTrackingService trackingService) {
        this.trackingService = trackingService;
    }

    @GetMapping("/tracking/events")
    public Map<String, Object> listTrackingEvents() {
        return Map.of("success", true, "data", trackingService.listRecentTrackingEvents());
    }

    @GetMapping("/tracking/{trackingNumber}")
    public Map<String, Object> getTrackingTimeline(@PathVariable String trackingNumber) {
        return Map.of("success", true, "data", trackingService.getTrackingTimeline(trackingNumber));
    }

    @PostMapping("/tracking/events")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF','SALES_MANAGER')")
    public ResponseEntity<Map<String, Object>> recordEvent(@Valid @RequestBody RecordTrackingEventRequest req, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("success", true, "data", trackingService.recordTrackingEvent(req, auth.getName())));
    }

    @GetMapping("/compliance/checklists")
    public Map<String, Object> listChecklists() {
        return Map.of("success", true, "data", trackingService.listChecklists());
    }

    @PostMapping("/compliance/checklists")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','INVENTORY_MANAGER')")
    public ResponseEntity<Map<String, Object>> createChecklist(@Valid @RequestBody CreateComplianceChecklistRequest req, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("success", true, "data", trackingService.createChecklist(req, auth.getName())));
    }

    @GetMapping("/automation/rules")
    public Map<String, Object> listRules() {
        return Map.of("success", true, "data", trackingService.listRules());
    }

    @PutMapping("/automation/rules")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER')")
    public Map<String, Object> upsertRule(@Valid @RequestBody UpsertAutomationRuleRequest req, Authentication auth) {
        return Map.of("success", true, "data", trackingService.upsertRule(req, auth.getName()));
    }

    @PostMapping("/automation/rules/{id}/execute")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','INVENTORY_MANAGER')")
    public Map<String, Object> executeRule(@PathVariable Long id, Authentication auth) {
        return Map.of("success", true, "data", trackingService.triggerRuleExecution(id, auth.getName()));
    }
}
