package com.wms.controller;

import com.wms.dto.WmsDtos.*;
import com.wms.enums.MovementType;
import com.wms.repository.WmsRepositories.*;
import com.wms.service.WmsCoreService;
import com.wms.service.WmsOperationsService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class OperationsController {
    private final WmsCoreService coreService;
    private final WmsOperationsService opsService;
    private final PoRepo poRepo;
    private final GrnRepo grnRepo;
    private final TransferRepo transferRepo;
    private final SalesOrderRepo salesRepo;
    private final PickingRepo pickingRepo;
    private final ShipmentRepo shipmentRepo;
    private final ReturnRepo returnRepo;
    private final MovementRepo movementRepo;

    public OperationsController(WmsCoreService coreService, WmsOperationsService opsService, PoRepo poRepo,
                                GrnRepo grnRepo, TransferRepo transferRepo, SalesOrderRepo salesRepo,
                                PickingRepo pickingRepo, ShipmentRepo shipmentRepo, ReturnRepo returnRepo, MovementRepo movementRepo) {
        this.coreService = coreService;
        this.opsService = opsService;
        this.poRepo = poRepo;
        this.grnRepo = grnRepo;
        this.transferRepo = transferRepo;
        this.salesRepo = salesRepo;
        this.pickingRepo = pickingRepo;
        this.shipmentRepo = shipmentRepo;
        this.returnRepo = returnRepo;
        this.movementRepo = movementRepo;
    }

    @GetMapping("/inventory")
    public Map<String, Object> listInventory() {
        return Map.of("success", true, "data", Map.of("items", coreService.listInventory(), "movements", movementRepo.findTop30ByOrderByCreatedAtDesc()));
    }

    @PostMapping("/inventory/adjust")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','INVENTORY_MANAGER')")
    public Map<String, Object> adjustStock(@Valid @RequestBody StockAdjustRequest req, Authentication auth) {
        var res = coreService.adjustStock(req.warehouseId(), req.productId(), req.qtyDelta(), MovementType.ADJUSTMENT,
                "ADJ-" + System.currentTimeMillis() % 100000, req.expiryDate(), req.batchNumber(), req.notes(), auth.getName());
        return Map.of("success", true, "data", res);
    }

    @GetMapping("/purchase-orders")
    public Map<String, Object> listPurchaseOrders() {
        return Map.of("success", true, "data", poRepo.findAllByOrderByCreatedAtDesc());
    }

    @PostMapping("/purchase-orders")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','PROCUREMENT_MANAGER','WAREHOUSE_MANAGER')")
    public ResponseEntity<Map<String, Object>> createPo(@Valid @RequestBody CreatePoRequest req, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("success", true, "data", opsService.createPurchaseOrder(req, auth.getName())));
    }

    @PatchMapping("/purchase-orders/{id}/approve")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER')")
    public Map<String, Object> approvePo(@PathVariable Long id, Authentication auth) {
        return Map.of("success", true, "data", opsService.approvePurchaseOrder(id, auth.getName()));
    }

    @GetMapping("/goods-receipts")
    public Map<String, Object> listGrns() {
        return Map.of("success", true, "data", grnRepo.findAll());
    }

    @PostMapping("/goods-receipts")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF','INVENTORY_MANAGER')")
    public ResponseEntity<Map<String, Object>> receiveGoods(@Valid @RequestBody CreateGrnRequest req, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("success", true, "data", opsService.receiveGoods(req, auth.getName())));
    }

    @GetMapping("/transfers")
    public Map<String, Object> listTransfers() {
        return Map.of("success", true, "data", transferRepo.findAllByOrderByCreatedAtDesc());
    }

    @PostMapping("/transfers")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','INVENTORY_MANAGER','WAREHOUSE_MANAGER')")
    public ResponseEntity<Map<String, Object>> transferStock(@Valid @RequestBody CreateTransferRequest req, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("success", true, "data", opsService.executeStockTransfer(req, auth.getName())));
    }

    @GetMapping("/sales-orders")
    public Map<String, Object> listSalesOrders() {
        return Map.of("success", true, "data", Map.of("orders", salesRepo.findAllByOrderByCreatedAtDesc(), "pickingTasks", pickingRepo.findAll(), "shipments", shipmentRepo.findAll()));
    }

    @PostMapping("/sales-orders")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SALES_MANAGER','WAREHOUSE_MANAGER')")
    public ResponseEntity<Map<String, Object>> createSalesOrder(@Valid @RequestBody CreateSalesOrderRequest req, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("success", true, "data", opsService.createSalesOrderWithReservation(req, auth.getName())));
    }

    @PostMapping("/packing/ship")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_STAFF','WAREHOUSE_MANAGER','SALES_MANAGER')")
    public Map<String, Object> packAndShip(@Valid @RequestBody PackingRequest req, Authentication auth) {
        return Map.of("success", true, "data", opsService.packAndShipOrder(req, auth.getName()));
    }

    @PatchMapping("/sales-orders/{id}/cancel")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SALES_MANAGER','WAREHOUSE_MANAGER')")
    public Map<String, Object> cancelSalesOrder(@PathVariable Long id, Authentication auth) {
        return Map.of("success", true, "data", opsService.cancelSalesOrder(id, auth.getName()));
    }

    @GetMapping("/returns")
    public Map<String, Object> listReturns() {
        return Map.of("success", true, "data", returnRepo.findAll());
    }

    @PostMapping("/returns")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER','INVENTORY_MANAGER','WAREHOUSE_STAFF')")
    public ResponseEntity<Map<String, Object>> createReturn(@Valid @RequestBody ReturnRequest req, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("success", true, "data", opsService.processReturn(req, auth.getName())));
    }
}
