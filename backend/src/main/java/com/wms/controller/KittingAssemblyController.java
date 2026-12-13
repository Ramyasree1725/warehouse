package com.wms.controller;

import com.wms.dto.KittingDtos.*;
import com.wms.service.KittingAssemblyService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST API endpoints for Kitting BOMs, Assembly/De-Kitting Work Orders,
 * and Value-Added Services (VAS) fulfillment tasks.
 */
@RestController
@RequestMapping("/api/v1/kitting")
public class KittingAssemblyController {

    private final KittingAssemblyService kittingService;

    public KittingAssemblyController(KittingAssemblyService kittingService) {
        this.kittingService = kittingService;
    }

    @GetMapping("/overview")
    public Map<String, Object> getOverview() {
        return Map.of("success", true, "data", kittingService.getOverview());
    }

    @GetMapping("/boms")
    public Map<String, Object> listBoms() {
        return Map.of("success", true, "data", kittingService.listBoms());
    }

    @GetMapping("/boms/{bomId}")
    public Map<String, Object> getBomDetail(@PathVariable Long bomId) {
        return Map.of("success", true, "data", kittingService.getBomDetail(bomId));
    }

    @PostMapping("/boms")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','INVENTORY_MANAGER')")
    public ResponseEntity<Map<String, Object>> createBom(
            @Valid @RequestBody CreateKitBomRequest req,
            Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("success", true, "data", kittingService.createBom(req, auth.getName())));
    }

    @GetMapping("/work-orders")
    public Map<String, Object> listWorkOrders() {
        return Map.of("success", true, "data", kittingService.listWorkOrders());
    }

    @PostMapping("/work-orders")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','INVENTORY_MANAGER','WAREHOUSE_STAFF')")
    public ResponseEntity<Map<String, Object>> createWorkOrder(
            @Valid @RequestBody CreateKittingWorkOrderRequest req,
            Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("success", true, "data", kittingService.createWorkOrder(req, auth.getName())));
    }

    @PatchMapping("/work-orders/{workOrderId}/complete")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public Map<String, Object> completeWorkOrder(
            @PathVariable Long workOrderId,
            @Valid @RequestBody CompleteKittingWorkOrderRequest req,
            Authentication auth) {
        return Map.of("success", true, "data", kittingService.completeWorkOrder(workOrderId, req, auth.getName()));
    }

    @GetMapping("/vas-tasks")
    public Map<String, Object> listVasTasks() {
        return Map.of("success", true, "data", kittingService.listVasTasks());
    }

    @PostMapping("/vas-tasks")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','SALES_MANAGER','WAREHOUSE_STAFF')")
    public ResponseEntity<Map<String, Object>> createVasTask(
            @Valid @RequestBody CreateVasTaskRequest req,
            Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("success", true, "data", kittingService.createVasTask(req, auth.getName())));
    }

    @PatchMapping("/vas-tasks/{vasTaskId}/complete")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public Map<String, Object> completeVasTask(@PathVariable Long vasTaskId, Authentication auth) {
        return Map.of("success", true, "data", kittingService.completeVasTask(vasTaskId, auth.getName()));
    }
}
