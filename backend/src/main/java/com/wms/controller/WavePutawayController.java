package com.wms.controller;

import com.wms.dto.EnterpriseDtos.CreatePutawayRequest;
import com.wms.dto.EnterpriseDtos.CreateWaveRequest;
import com.wms.dto.EnterpriseDtos.PickLineConfirmRequest;
import com.wms.service.WaveAndPutawayService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST endpoints for wave picking orchestration and directed bin putaway tasks.
 */
@RestController
@RequestMapping("/api/v1")
public class WavePutawayController {

    private final WaveAndPutawayService waveAndPutawayService;

    public WavePutawayController(WaveAndPutawayService waveAndPutawayService) {
        this.waveAndPutawayService = waveAndPutawayService;
    }

    @GetMapping("/waves")
    public Map<String, Object> listWaves() {
        return Map.of("success", true, "data", waveAndPutawayService.listWaves());
    }

    @GetMapping("/waves/{id}")
    public Map<String, Object> getWave(@PathVariable Long id) {
        return Map.of("success", true, "data", waveAndPutawayService.getWaveDetails(id));
    }

    @PostMapping("/waves")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','SALES_MANAGER')")
    public ResponseEntity<Map<String, Object>> createWave(
            @Valid @RequestBody CreateWaveRequest req,
            Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("success", true, "data", waveAndPutawayService.createWave(req, auth.getName())));
    }

    @PatchMapping("/waves/{id}/release")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER')")
    public Map<String, Object> releaseWave(@PathVariable Long id, Authentication auth) {
        return Map.of("success", true, "data", waveAndPutawayService.releaseWave(id, auth.getName()));
    }

    @PostMapping("/waves/{id}/pick")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public Map<String, Object> confirmPick(
            @PathVariable Long id,
            @Valid @RequestBody PickLineConfirmRequest req,
            Authentication auth) {
        return Map.of("success", true, "data", waveAndPutawayService.confirmPickLine(id, req, auth.getName()));
    }

    @GetMapping("/putaway")
    public Map<String, Object> listPutawayTasks() {
        return Map.of("success", true, "data", waveAndPutawayService.listPutawayTasks());
    }

    @PostMapping("/putaway")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','INVENTORY_MANAGER','WAREHOUSE_STAFF')")
    public ResponseEntity<Map<String, Object>> createPutawayTask(
            @Valid @RequestBody CreatePutawayRequest req,
            Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("success", true, "data", waveAndPutawayService.createPutawayTask(req, auth.getName())));
    }

    @PatchMapping("/putaway/{id}/complete")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public Map<String, Object> completePutaway(@PathVariable Long id, Authentication auth) {
        return Map.of("success", true, "data", waveAndPutawayService.completePutawayTask(id, auth.getName()));
    }
}
