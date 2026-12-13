package com.wms.controller;

import com.wms.dto.FreightPackagingDtos.*;
import com.wms.service.FreightCartonizationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST API endpoints for carton definitions, automated 3D bin-packing cartonization,
 * carrier rate cards, and multi-carrier freight quote comparison.
 */
@RestController
@RequestMapping("/api/v1/freight-cartonization")
public class FreightCartonizationController {

    private final FreightCartonizationService freightService;

    public FreightCartonizationController(FreightCartonizationService freightService) {
        this.freightService = freightService;
    }

    @GetMapping("/cartons")
    public Map<String, Object> listCartons() {
        return Map.of("success", true, "data", freightService.listCartons());
    }

    @PutMapping("/cartons")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public Map<String, Object> upsertCarton(
            @Valid @RequestBody UpsertCartonDefinitionRequest req,
            Authentication auth) {
        return Map.of("success", true, "data", freightService.upsertCarton(req, auth.getName()));
    }

    @GetMapping("/plans")
    public Map<String, Object> listPlans() {
        return Map.of("success", true, "data", freightService.listPlans());
    }

    @GetMapping("/plans/{planId}")
    public Map<String, Object> getPlanDetail(@PathVariable Long planId) {
        return Map.of("success", true, "data", freightService.getPlanDetail(planId));
    }

    @PostMapping("/plans/compute")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','SALES_MANAGER','WAREHOUSE_STAFF')")
    public ResponseEntity<Map<String, Object>> computePlan(
            @Valid @RequestBody RunCartonizationRequest req,
            Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("success", true, "data", freightService.computeCartonizationPlan(req, auth.getName())));
    }

    @GetMapping("/rate-cards")
    public Map<String, Object> listRateCards() {
        return Map.of("success", true, "data", freightService.listRateCards());
    }

    @PostMapping("/rate-cards")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','SALES_MANAGER')")
    public ResponseEntity<Map<String, Object>> createRateCard(
            @Valid @RequestBody CreateRateCardRequest req,
            Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("success", true, "data", freightService.createRateCard(req, auth.getName())));
    }

    @PostMapping("/rate-shop")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','SALES_MANAGER','WAREHOUSE_STAFF')")
    public Map<String, Object> rateShop(@Valid @RequestBody RateShopRequest req, Authentication auth) {
        return Map.of("success", true, "data", freightService.rateShopForPlan(req, auth.getName()));
    }

    @PatchMapping("/quotes/{quoteId}/select")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','SALES_MANAGER','WAREHOUSE_STAFF')")
    public Map<String, Object> selectQuote(@PathVariable Long quoteId, Authentication auth) {
        return Map.of("success", true, "data", freightService.selectFreightQuote(quoteId, auth.getName()));
    }
}
