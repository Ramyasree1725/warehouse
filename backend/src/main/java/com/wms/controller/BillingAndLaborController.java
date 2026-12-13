package com.wms.controller;

import com.wms.dto.ExtendedEnterpriseDtos.*;
import com.wms.service.BillingAndLaborService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST endpoints for 3PL storage fee policies, billing invoices, and labor productivity logs.
 */
@RestController
@RequestMapping("/api/v1")
public class BillingAndLaborController {

    private final BillingAndLaborService billingAndLaborService;

    public BillingAndLaborController(BillingAndLaborService billingAndLaborService) {
        this.billingAndLaborService = billingAndLaborService;
    }

    @GetMapping("/billing/fee-policies")
    public Map<String, Object> listFeePolicies() {
        return Map.of("success", true, "data", billingAndLaborService.listFeePolicies());
    }

    @PutMapping("/billing/fee-policies")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER')")
    public Map<String, Object> upsertFeePolicy(@Valid @RequestBody UpsertFeePolicyRequest req, Authentication auth) {
        return Map.of("success", true, "data", billingAndLaborService.upsertFeePolicy(req, auth.getName()));
    }

    @GetMapping("/billing/invoices")
    public Map<String, Object> listInvoices() {
        return Map.of("success", true, "data", billingAndLaborService.listInvoices());
    }

    @GetMapping("/billing/invoices/{id}")
    public Map<String, Object> getInvoice(@PathVariable Long id) {
        return Map.of("success", true, "data", billingAndLaborService.getInvoiceDetails(id));
    }

    @PostMapping("/billing/invoices")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','SALES_MANAGER')")
    public ResponseEntity<Map<String, Object>> generateInvoice(@Valid @RequestBody GenerateInvoiceRequest req, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("success", true, "data", billingAndLaborService.generateInvoice(req, auth.getName())));
    }

    @PatchMapping("/billing/invoices/{id}/pay")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER')")
    public Map<String, Object> payInvoice(@PathVariable Long id, Authentication auth) {
        return Map.of("success", true, "data", billingAndLaborService.markInvoicePaid(id, auth.getName()));
    }

    @GetMapping("/labor/shifts")
    public Map<String, Object> listLaborShifts() {
        return Map.of("success", true, "data", billingAndLaborService.listLaborShifts());
    }

    @PostMapping("/labor/shifts")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public ResponseEntity<Map<String, Object>> logLaborShift(@Valid @RequestBody LogLaborShiftRequest req, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("success", true, "data", billingAndLaborService.logLaborShift(req, auth.getName())));
    }

    @GetMapping("/labor/summary")
    public Map<String, Object> laborSummary() {
        return Map.of("success", true, "data", billingAndLaborService.summarizeLaborProductivity());
    }
}
