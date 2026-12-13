package com.wms.controller;

import com.wms.dto.RmaInspectionDtos.*;
import com.wms.service.RmaInspectionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST API endpoints for Reverse Logistics RMA Inspection, Refurbishment Work Orders,
 * and Supplier Recovery Claims.
 */
@RestController
@RequestMapping("/api/v1/rma-inspection")
public class RmaInspectionController {

    private final RmaInspectionService rmaService;

    public RmaInspectionController(RmaInspectionService rmaService) {
        this.rmaService = rmaService;
    }

    @GetMapping("/overview")
    public Map<String, Object> getOverview() {
        return Map.of("success", true, "data", rmaService.getOverviewMetrics());
    }

    @GetMapping("/orders")
    public Map<String, Object> listOrders() {
        return Map.of("success", true, "data", rmaService.listRmaOrders());
    }

    @GetMapping("/orders/{id}")
    public Map<String, Object> getOrderDetail(@PathVariable Long id) {
        return Map.of("success", true, "data", rmaService.getRmaOrderDetail(id));
    }

    @PostMapping("/orders")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','SALES_MANAGER','WAREHOUSE_STAFF')")
    public ResponseEntity<Map<String, Object>> createOrder(
            @Valid @RequestBody CreateRmaOrderRequest req,
            Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("success", true, "data", rmaService.createRmaOrder(req, auth.getName())));
    }

    @PostMapping("/orders/{id}/grade")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','INVENTORY_MANAGER','WAREHOUSE_STAFF')")
    public Map<String, Object> gradeItem(
            @PathVariable Long id,
            @Valid @RequestBody GradeRmaItemRequest req,
            Authentication auth) {
        return Map.of("success", true, "data", rmaService.gradeRmaItem(id, req, auth.getName()));
    }

    @PatchMapping("/orders/{id}/close")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','INVENTORY_MANAGER')")
    public Map<String, Object> closeOrder(@PathVariable Long id, Authentication auth) {
        return Map.of("success", true, "data", rmaService.closeRmaOrder(id, auth.getName()));
    }

    @GetMapping("/refurbishments")
    public Map<String, Object> listRefurbishments() {
        return Map.of("success", true, "data", rmaService.listRefurbishments());
    }

    @PatchMapping("/refurbishments/{workOrderId}/complete")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public Map<String, Object> completeRefurbishment(
            @PathVariable Long workOrderId,
            @Valid @RequestBody CompleteRefurbishmentRequest req,
            Authentication auth) {
        return Map.of("success", true, "data", rmaService.completeRefurbishment(workOrderId, req, auth.getName()));
    }

    @GetMapping("/claims")
    public Map<String, Object> listVendorClaims() {
        return Map.of("success", true, "data", rmaService.listVendorClaims());
    }

    @PostMapping("/claims")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','PROCUREMENT_MANAGER')")
    public ResponseEntity<Map<String, Object>> createClaim(
            @Valid @RequestBody CreateVendorClaimRequest req,
            Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("success", true, "data", rmaService.createVendorClaim(req, auth.getName())));
    }

    @PatchMapping("/claims/{claimId}/settle")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','PROCUREMENT_MANAGER')")
    public Map<String, Object> settleClaim(
            @PathVariable Long claimId,
            @Valid @RequestBody SettleVendorClaimRequest req,
            Authentication auth) {
        return Map.of("success", true, "data", rmaService.settleVendorClaim(claimId, req, auth.getName()));
    }
}
