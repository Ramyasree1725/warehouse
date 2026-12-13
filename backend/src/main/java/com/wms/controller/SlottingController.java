package com.wms.controller;

import com.wms.dto.SlottingDtos.*;
import com.wms.service.SlottingOptimizationService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST API endpoints for Warehouse Slotting Optimization, ABC-XYZ velocity profiling,
 * physical bin specs, and relocation recommendation execution.
 */
@RestController
@RequestMapping("/api/v1/slotting")
public class SlottingController {

    private final SlottingOptimizationService slottingService;

    public SlottingController(SlottingOptimizationService slottingService) {
        this.slottingService = slottingService;
    }

    @GetMapping("/overview")
    public Map<String, Object> getOverview(@RequestParam(required = false) Long warehouseId) {
        return Map.of("success", true, "data", slottingService.getMatrixOverview(warehouseId));
    }

    @GetMapping("/bins")
    public Map<String, Object> listBinSpecs(@RequestParam(required = false) Long warehouseId) {
        return Map.of("success", true, "data", slottingService.listBinSpecs(warehouseId));
    }

    @PutMapping("/bins")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','INVENTORY_MANAGER')")
    public Map<String, Object> upsertBinSpec(
            @Valid @RequestBody UpsertBinDimensionSpecRequest req,
            Authentication auth) {
        return Map.of("success", true, "data", slottingService.upsertBinSpec(req, auth.getName()));
    }

    @GetMapping("/profiles")
    public Map<String, Object> listProfiles(@RequestParam(required = false) Long warehouseId) {
        return Map.of("success", true, "data", slottingService.listProfiles(warehouseId));
    }

    @PutMapping("/profiles")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','INVENTORY_MANAGER')")
    public Map<String, Object> upsertProfile(
            @Valid @RequestBody UpsertSlottingProfileRequest req,
            Authentication auth) {
        return Map.of("success", true, "data", slottingService.upsertProfile(req, auth.getName()));
    }

    @PostMapping("/optimize")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','INVENTORY_MANAGER')")
    public Map<String, Object> runOptimization(
            @Valid @RequestBody RunSlottingOptimizationRequest req,
            Authentication auth) {
        return Map.of("success", true, "data", slottingService.generateRecommendations(req, auth.getName()));
    }

    @GetMapping("/recommendations")
    public Map<String, Object> listRecommendations(@RequestParam(required = false) Long warehouseId) {
        return Map.of("success", true, "data", slottingService.listRecommendations(warehouseId));
    }

    @PatchMapping("/recommendations/{id}/apply")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public Map<String, Object> applyRecommendation(@PathVariable Long id, Authentication auth) {
        return Map.of("success", true, "data", slottingService.applyRecommendation(id, auth.getName()));
    }

    @PatchMapping("/recommendations/{id}/reject")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','INVENTORY_MANAGER')")
    public Map<String, Object> rejectRecommendation(@PathVariable Long id, Authentication auth) {
        return Map.of("success", true, "data", slottingService.rejectRecommendation(id, auth.getName()));
    }

    @GetMapping("/snapshots")
    public Map<String, Object> listSnapshots(@RequestParam(required = false) Long warehouseId) {
        return Map.of("success", true, "data", slottingService.listSnapshots(warehouseId));
    }
}
