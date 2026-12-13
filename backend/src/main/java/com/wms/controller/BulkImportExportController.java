package com.wms.controller;

import com.wms.service.BulkImportExportService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST endpoints for bulk CSV catalog imports and printable cycle count worksheets.
 */
@RestController
@RequestMapping("/api/v1/bulk")
public class BulkImportExportController {

    private final BulkImportExportService bulkService;

    public BulkImportExportController(BulkImportExportService bulkService) {
        this.bulkService = bulkService;
    }

    @PostMapping(value = "/products/import-csv", consumes = MediaType.TEXT_PLAIN_VALUE)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','INVENTORY_MANAGER','WAREHOUSE_MANAGER')")
    public Map<String, Object> importProductsCsv(@RequestBody String csvBody, Authentication auth) {
        return Map.of("success", true, "data", bulkService.importProductsCsv(csvBody, auth.getName()));
    }

    @GetMapping("/cycle-counts/{planId}/worksheet.csv")
    public ResponseEntity<String> exportCycleWorksheet(@PathVariable Long planId) {
        String csv = bulkService.exportCycleCountWorksheetCsv(planId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"cycle-count-" + planId + ".csv\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }
}
