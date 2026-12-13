package com.wms.controller;

import com.wms.dto.CrossDockDtos.*;
import com.wms.service.CrossDockService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST API endpoints for Cross-Docking staging lanes, flow-through orders,
 * inbound scan allocation, outbound loading, and dispatch reconciliation.
 */
@RestController
@RequestMapping("/api/v1/cross-dock")
public class CrossDockController {

    private final CrossDockService crossDockService;

    public CrossDockController(CrossDockService crossDockService) {
        this.crossDockService = crossDockService;
    }

    @GetMapping("/summary")
    public Map<String, Object> getSummary() {
        return Map.of("success", true, "data", crossDockService.getSummaryMetrics());
    }

    @GetMapping("/lanes")
    public Map<String, Object> listLanes(@RequestParam(required = false) Long warehouseId) {
        return Map.of("success", true, "data", crossDockService.listLanes(warehouseId));
    }

    @PostMapping("/lanes")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER')")
    public ResponseEntity<Map<String, Object>> createLane(
            @Valid @RequestBody CreateStagingLaneRequest req,
            Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("success", true, "data", crossDockService.createStagingLane(req, auth.getName())));
    }

    @PatchMapping("/lanes/{laneId}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public Map<String, Object> updateLaneStatus(
            @PathVariable Long laneId,
            @Valid @RequestBody UpdateLaneStatusRequest req,
            Authentication auth) {
        return Map.of("success", true, "data", crossDockService.updateLaneStatus(laneId, req, auth.getName()));
    }

    @GetMapping("/orders")
    public Map<String, Object> listOrders(@RequestParam(required = false) Long warehouseId) {
        return Map.of("success", true, "data", crossDockService.listOrders(warehouseId));
    }

    @GetMapping("/orders/{orderId}")
    public Map<String, Object> getOrderDetail(@PathVariable Long orderId) {
        return Map.of("success", true, "data", crossDockService.getOrderDetail(orderId));
    }

    @PostMapping("/orders")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','PROCUREMENT_MANAGER','SALES_MANAGER')")
    public ResponseEntity<Map<String, Object>> createOrder(
            @Valid @RequestBody CreateCrossDockOrderRequest req,
            Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("success", true, "data", crossDockService.createOrder(req, auth.getName())));
    }

    @PostMapping("/orders/{orderId}/assign-lane")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public Map<String, Object> assignLane(
            @PathVariable Long orderId,
            @Valid @RequestBody AssignStagingLaneRequest req,
            Authentication auth) {
        return Map.of("success", true, "data", crossDockService.assignStagingLane(orderId, req, auth.getName()));
    }

    @PostMapping("/orders/{orderId}/receive-scan")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public Map<String, Object> recordInboundScan(
            @PathVariable Long orderId,
            @Valid @RequestBody ReceiveLineScanRequest req,
            Authentication auth) {
        return Map.of("success", true, "data", crossDockService.recordInboundScan(orderId, req, auth.getName()));
    }

    @PostMapping("/orders/{orderId}/load-outbound")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public Map<String, Object> loadOutboundLine(
            @PathVariable Long orderId,
            @Valid @RequestBody LoadOutboundLineRequest req,
            Authentication auth) {
        return Map.of("success", true, "data", crossDockService.loadOutboundLine(orderId, req, auth.getName()));
    }

    @PatchMapping("/orders/{orderId}/dispatch")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public Map<String, Object> dispatchOrder(@PathVariable Long orderId, Authentication auth) {
        return Map.of("success", true, "data", crossDockService.dispatchOrder(orderId, auth.getName()));
    }

    @PostMapping("/orders/{orderId}/exception")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public Map<String, Object> flagException(
            @PathVariable Long orderId,
            @Valid @RequestBody FlagCrossDockExceptionRequest req,
            Authentication auth) {
        return Map.of("success", true, "data", crossDockService.flagException(orderId, req, auth.getName()));
    }
}
