package com.wms.controller;

import com.wms.dto.WmsDtos.*;
import com.wms.entity.CatalogInventoryEntities.*;
import com.wms.entity.IdentityEntities.*;
import com.wms.entity.OrderProcurementEntities.PurchaseOrderEntity;
import com.wms.entity.OrderProcurementEntities.SalesOrderEntity;
import com.wms.enums.PurchaseOrderStatus;
import com.wms.enums.SalesOrderStatus;
import com.wms.exception.WmsExceptions.*;
import com.wms.repository.WmsRepositories.*;
import com.wms.security.JwtTokenProvider;
import com.wms.service.WmsCoreService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;

@RestController
@RequestMapping("/api/v1")
public class AuthCatalogController {
    private final UserRepo userRepo;
    private final WarehouseRepo warehouseRepo;
    private final BinRepo binRepo;
    private final CategoryRepo categoryRepo;
    private final ProductRepo productRepo;
    private final SupplierRepo supplierRepo;
    private final CustomerRepo customerRepo;
    private final InventoryRepo inventoryRepo;
    private final PoRepo poRepo;
    private final SalesOrderRepo salesRepo;
    private final MovementRepo movementRepo;
    private final AuditRepo auditRepo;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final WmsCoreService coreService;

    public AuthCatalogController(UserRepo userRepo, WarehouseRepo warehouseRepo, BinRepo binRepo, CategoryRepo categoryRepo,
                                 ProductRepo productRepo, SupplierRepo supplierRepo, CustomerRepo customerRepo,
                                 InventoryRepo inventoryRepo, PoRepo poRepo, SalesOrderRepo salesRepo,
                                 MovementRepo movementRepo, AuditRepo auditRepo, PasswordEncoder passwordEncoder,
                                 JwtTokenProvider jwtTokenProvider, WmsCoreService coreService) {
        this.userRepo = userRepo;
        this.warehouseRepo = warehouseRepo;
        this.binRepo = binRepo;
        this.categoryRepo = categoryRepo;
        this.productRepo = productRepo;
        this.supplierRepo = supplierRepo;
        this.customerRepo = customerRepo;
        this.inventoryRepo = inventoryRepo;
        this.poRepo = poRepo;
        this.salesRepo = salesRepo;
        this.movementRepo = movementRepo;
        this.auditRepo = auditRepo;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.coreService = coreService;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of("success", true, "service", "Enterprise WMS Spring Boot 3 API", "status", "UP");
    }

    @PostMapping("/auth/login")
    public Map<String, Object> login(@Valid @RequestBody LoginRequest req) {
        UserEntity user = userRepo.findByEmail(req.email().toLowerCase().trim())
                .orElseThrow(() -> new BadRequestException("Invalid email or password"));
        if (!Boolean.TRUE.equals(user.getActive()) || !passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw new BadRequestException("Invalid email or password");
        }
        List<String> roles = user.getRoles().stream().map(RoleEntity::getName).toList();
        String token = jwtTokenProvider.generateToken(user.getEmail(), roles);
        coreService.recordAudit(user.getEmail(), "USER_LOGIN", "User", String.valueOf(user.getId()), "JWT login");
        return Map.of("success", true, "data", new AuthResponse(token, new AuthUserDto(user.getId(), user.getFullName(), user.getEmail(), roles)));
    }

    @GetMapping("/users")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER')")
    public Map<String, Object> listUsers() {
        var list = userRepo.findAll().stream().map(u -> new AuthUserDto(u.getId(), u.getFullName(), u.getEmail(), u.getRoles().stream().map(RoleEntity::getName).toList())).toList();
        return Map.of("success", true, "data", list);
    }

    @PostMapping("/users")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<Map<String, Object>> createUser(@Valid @RequestBody CreateUserRequest req, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("success", true, "data", coreService.createUser(req, auth.getName())));
    }

    @GetMapping("/warehouses")
    public Map<String, Object> listWarehouses() {
        var whs = warehouseRepo.findAll().stream().map(w -> new WarehouseDto(w.getId(), w.getCode(), w.getName(), w.getAddress(), w.getCity(), w.getCapacityUnits(), w.getActive())).toList();
        var bins = binRepo.findAll().stream().map(b -> Map.of("id", b.getId(), "warehouseId", b.getWarehouse().getId(), "locationCode", b.getLocationCode(), "maxCapacity", b.getMaxCapacity())).toList();
        return Map.of("success", true, "data", Map.of("warehouses", whs, "bins", bins));
    }

    @PostMapping("/warehouses")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER')")
    public ResponseEntity<Map<String, Object>> createWarehouse(@Valid @RequestBody WarehouseRequest req, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("success", true, "data", coreService.createWarehouse(req, auth.getName())));
    }

    @GetMapping("/categories")
    public Map<String, Object> listCategories() {
        return Map.of("success", true, "data", categoryRepo.findAll());
    }

    @GetMapping("/products")
    public Map<String, Object> listProducts(@RequestParam(required = false) String q, @RequestParam(required = false) Long categoryId) {
        var list = productRepo.findAll().stream()
                .filter(p -> categoryId == null || Objects.equals(p.getCategory().getId(), categoryId))
                .filter(p -> q == null || q.isBlank() || p.getName().toLowerCase().contains(q.toLowerCase()) || p.getSku().toLowerCase().contains(q.toLowerCase()))
                .map(coreService::toProductDto)
                .toList();
        return Map.of("success", true, "data", list);
    }

    @PostMapping("/products")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','INVENTORY_MANAGER','WAREHOUSE_MANAGER')")
    public ResponseEntity<Map<String, Object>> createProduct(@Valid @RequestBody ProductRequest req, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("success", true, "data", coreService.createProduct(req, auth.getName())));
    }

    @DeleteMapping("/products/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','INVENTORY_MANAGER')")
    public Map<String, Object> deleteProduct(@PathVariable Long id, Authentication auth) {
        coreService.deleteProduct(id, auth.getName());
        return Map.of("success", true, "message", "Product deleted");
    }

    @GetMapping("/suppliers")
    public Map<String, Object> listSuppliers() {
        return Map.of("success", true, "data", supplierRepo.findAll());
    }

    @GetMapping("/customers")
    public Map<String, Object> listCustomers() {
        return Map.of("success", true, "data", customerRepo.findAll());
    }

    @GetMapping("/reports/dashboard")
    public Map<String, Object> dashboard() {
        List<InventoryEntity> allInv = inventoryRepo.findAll();
        long totalQty = allInv.stream().mapToLong(InventoryEntity::getQuantityOnHand).sum();
        BigDecimal valuation = allInv.stream()
                .map(i -> i.getProduct().getPurchasePrice().multiply(BigDecimal.valueOf(i.getQuantityOnHand())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long lowStockCount = allInv.stream().filter(i -> i.getQuantityOnHand() > 0 && i.getQuantityOnHand() <= i.getProduct().getReorderLevel()).count();
        long outOfStockCount = allInv.stream().filter(i -> i.getQuantityOnHand() == 0).count();
        long pendingPos = poRepo.findAll().stream().filter(p -> p.getStatus() == PurchaseOrderStatus.SUBMITTED || p.getStatus() == PurchaseOrderStatus.APPROVED || p.getStatus() == PurchaseOrderStatus.PARTIALLY_RECEIVED).count();
        long pendingSales = salesRepo.findAll().stream().filter(s -> s.getStatus() != SalesOrderStatus.DELIVERED && s.getStatus() != SalesOrderStatus.CANCELLED).count();

        Map<String, Object> kpis = new LinkedHashMap<>();
        kpis.put("totalWarehouses", warehouseRepo.count());
        kpis.put("totalProducts", productRepo.count());
        kpis.put("totalInventoryQty", totalQty);
        kpis.put("totalValuation", valuation);
        kpis.put("pendingPurchaseOrders", pendingPos);
        kpis.put("pendingSalesOrders", pendingSales);
        kpis.put("lowStockCount", lowStockCount);
        kpis.put("outOfStockCount", outOfStockCount);
        kpis.put("suppliersCount", supplierRepo.count());
        kpis.put("customersCount", customerRepo.count());

        List<Map<String, Object>> whPerf = warehouseRepo.findAll().stream().map(w -> {
            long whQty = allInv.stream().filter(i -> Objects.equals(i.getWarehouse().getId(), w.getId())).mapToLong(InventoryEntity::getQuantityOnHand).sum();
            return Map.<String, Object>of("warehouse", w.getCode(), "units", whQty, "capacity", w.getCapacityUnits());
        }).toList();

        return Map.of("success", true, "data", Map.of("kpis", kpis, "warehousePerformance", whPerf, "recentMovements", movementRepo.findTop30ByOrderByCreatedAtDesc()));
    }

    @GetMapping("/reports/export-csv")
    public ResponseEntity<String> exportInventoryCsv() {
        StringBuilder sb = new StringBuilder("Warehouse,SKU,Product,Bin,OnHand,Reserved,ATP,ValuationINR\n");
        for (InventoryViewDto row : coreService.listInventory()) {
            sb.append(row.warehouseCode()).append(',').append(row.sku()).append(",\"")
              .append(row.productName()).append("\",").append(row.binCode()).append(',')
              .append(row.quantityOnHand()).append(',').append(row.quantityReserved()).append(',')
              .append(row.availableToPromise()).append(',').append(row.valuation()).append('\n');
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"wms-inventory-report.csv\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(sb.toString());
    }

    @GetMapping("/audit-logs")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','WAREHOUSE_MANAGER')")
    public Map<String, Object> auditLogs() {
        return Map.of("success", true, "data", auditRepo.findTop40ByOrderByCreatedAtDesc());
    }
}
