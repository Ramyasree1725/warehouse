package com.wms.controller;

import com.wms.dto.EnterpriseDtos.CreateDockDoorRequest;
import com.wms.dto.EnterpriseDtos.CreateManifestRequest;
import com.wms.dto.EnterpriseDtos.ScheduleDockAppointmentRequest;
import com.wms.enums.DockAppointmentStatus;
import com.wms.service.YardDockService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST endpoints for dock doors, inbound/outbound dock appointment scheduling, and carrier manifests.
 */
@RestController
@RequestMapping("/api/v1")
public class YardDockController {

    private final YardDockService yardDockService;

    public YardDockController(YardDockService yardDockService) {
        this.yardDockService = yardDockService;
    }

    @GetMapping("/dock-doors")
    public Map<String, Object> listDoors() {
        return Map.of("success", true, "data", yardDockService.listDoors());
    }

    @PostMapping("/dock-doors")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER')")
    public ResponseEntity<Map<String, Object>> createDoor(
            @Valid @RequestBody CreateDockDoorRequest req,
            Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("success", true, "data", yardDockService.createDoor(req, auth.getName())));
    }

    @GetMapping("/dock-appointments")
    public Map<String, Object> listAppointments() {
        return Map.of("success", true, "data", yardDockService.listAppointments());
    }

    @PostMapping("/dock-appointments")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','PROCUREMENT_MANAGER','SALES_MANAGER')")
    public ResponseEntity<Map<String, Object>> scheduleAppointment(
            @Valid @RequestBody ScheduleDockAppointmentRequest req,
            Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("success", true, "data", yardDockService.scheduleAppointment(req, auth.getName())));
    }

    @PatchMapping("/dock-appointments/{id}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public Map<String, Object> transitionAppointment(
            @PathVariable Long id,
            @RequestParam DockAppointmentStatus status,
            Authentication auth) {
        return Map.of("success", true, "data", yardDockService.transitionAppointment(id, status, auth.getName()));
    }

    @GetMapping("/manifests")
    public Map<String, Object> listManifests() {
        return Map.of("success", true, "data", yardDockService.listManifests());
    }

    @PostMapping("/manifests")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','SALES_MANAGER','WAREHOUSE_STAFF')")
    public ResponseEntity<Map<String, Object>> createManifest(
            @Valid @RequestBody CreateManifestRequest req,
            Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("success", true, "data", yardDockService.createManifest(req, auth.getName())));
    }

    @PatchMapping("/manifests/{id}/dispatch")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public Map<String, Object> dispatchManifest(@PathVariable Long id, Authentication auth) {
        return Map.of("success", true, "data", yardDockService.dispatchManifest(id, auth.getName()));
    }
}
