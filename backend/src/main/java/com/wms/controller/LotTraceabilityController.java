package com.wms.controller;

import com.wms.dto.ExtendedEnterpriseDtos.*;
import com.wms.service.LotTraceabilityService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST endpoints for lot genealogy, serial unit tracking, and product recall notices.
 */
@RestController
@RequestMapping("/api/v1")
public class LotTraceabilityController {

    private final LotTraceabilityService traceabilityService;

    public LotTraceabilityController(LotTraceabilityService traceabilityService) {
        this.traceabilityService = traceabilityService;
    }

    @GetMapping("/traceability/lots")
    public Map<String, Object> listLots() {
        return Map.of("success", true, "data", traceabilityService.listLots());
    }

    @GetMapping("/traceability/lots/{lotNumber}")
    public Map<String, Object> traceLot(@PathVariable String lotNumber) {
        return Map.of("success", true, "data", traceabilityService.traceLot(lotNumber));
    }

    @PostMapping("/traceability/lots")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','INVENTORY_MANAGER','WAREHOUSE_STAFF')")
    public ResponseEntity<Map<String, Object>> registerLot(@Valid @RequestBody RegisterLotRequest req, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("success", true, "data", traceabilityService.registerLot(req, auth.getName())));
    }

    @PostMapping("/traceability/serials/allocate")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF','SALES_MANAGER')")
    public Map<String, Object> allocateSerial(@Valid @RequestBody AllocateSerialRequest req, Authentication auth) {
        return Map.of("success", true, "data", traceabilityService.allocateSerialToOrder(req, auth.getName()));
    }

    @GetMapping("/traceability/recalls")
    public Map<String, Object> listRecalls() {
        return Map.of("success", true, "data", traceabilityService.listRecalls());
    }

    @PostMapping("/traceability/recalls")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','INVENTORY_MANAGER')")
    public ResponseEntity<Map<String, Object>> issueRecall(@Valid @RequestBody IssueRecallRequest req, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("success", true, "data", traceabilityService.issueRecall(req, auth.getName())));
    }
}
