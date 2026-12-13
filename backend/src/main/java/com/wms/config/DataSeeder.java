package com.wms.config;

import com.wms.dto.WmsDtos.*;
import com.wms.entity.CatalogInventoryEntities.*;
import com.wms.entity.IdentityEntities.*;
import com.wms.enums.MovementType;
import com.wms.enums.RoleType;
import com.wms.repository.WmsRepositories.*;
import com.wms.service.WmsCoreService;
import com.wms.service.WmsOperationsService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.*;

@Component
public class DataSeeder implements CommandLineRunner {
    private final RoleRepo roleRepo;
    private final UserRepo userRepo;
    private final WarehouseRepo warehouseRepo;
    private final ZoneRepo zoneRepo;
    private final AisleRepo aisleRepo;
    private final RackRepo rackRepo;
    private final BinRepo binRepo;
    private final CategoryRepo categoryRepo;
    private final ProductRepo productRepo;
    private final SupplierRepo supplierRepo;
    private final CustomerRepo customerRepo;
    private final PasswordEncoder passwordEncoder;
    private final WmsCoreService coreService;
    private final WmsOperationsService opsService;

    public DataSeeder(RoleRepo roleRepo, UserRepo userRepo, WarehouseRepo warehouseRepo, ZoneRepo zoneRepo,
                      AisleRepo aisleRepo, RackRepo rackRepo, BinRepo binRepo, CategoryRepo categoryRepo,
                      ProductRepo productRepo, SupplierRepo supplierRepo, CustomerRepo customerRepo,
                      PasswordEncoder passwordEncoder, WmsCoreService coreService, WmsOperationsService opsService) {
        this.roleRepo = roleRepo;
        this.userRepo = userRepo;
        this.warehouseRepo = warehouseRepo;
        this.zoneRepo = zoneRepo;
        this.aisleRepo = aisleRepo;
        this.rackRepo = rackRepo;
        this.binRepo = binRepo;
        this.categoryRepo = categoryRepo;
        this.productRepo = productRepo;
        this.supplierRepo = supplierRepo;
        this.customerRepo = customerRepo;
        this.passwordEncoder = passwordEncoder;
        this.coreService = coreService;
        this.opsService = opsService;
    }

    @Override
    public void run(String... args) {
        if (roleRepo.count() > 0) return;

        Map<String, RoleEntity> roles = new HashMap<>();
        for (RoleType rt : RoleType.values()) {
            roles.put(rt.name(), roleRepo.save(new RoleEntity(rt.name())));
        }

        String[][] demoUsers = {
                {"Super Admin", "superadmin@wms.demo", "SUPER_ADMIN"},
                {"Warehouse Manager", "whmanager@wms.demo", "WAREHOUSE_MANAGER"},
                {"Inventory Manager", "inventory@wms.demo", "INVENTORY_MANAGER"},
                {"Warehouse Staff", "staff@wms.demo", "WAREHOUSE_STAFF"},
                {"Procurement Manager", "procurement@wms.demo", "PROCUREMENT_MANAGER"},
                {"Sales Manager", "sales@wms.demo", "SALES_MANAGER"}
        };
        for (String[] du : demoUsers) {
            UserEntity u = new UserEntity();
            u.setFullName(du[0]);
            u.setEmail(du[1]);
            u.setPasswordHash(passwordEncoder.encode("Wms@1234"));
            u.setRoles(Set.of(roles.get(du[2])));
            userRepo.save(u);
        }

        // 3 Warehouses, 10 Zones, 30 Storage Locations (Bins)
        String[][] whDefs = {
                {"WH-HYD", "Hyderabad Central Hub", "Patancheru Logistics Park", "Hyderabad", "25000"},
                {"WH-BLR", "Bengaluru South Fulfillment", "Bommasandra Industrial Area", "Bengaluru", "18000"},
                {"WH-MUM", "Mumbai Port Distribution", "Bhiwandi Freight Corridor", "Mumbai", "30000"}
        };
        List<WarehouseEntity> whs = new ArrayList<>();
        for (String[] wd : whDefs) {
            WarehouseEntity w = new WarehouseEntity();
            w.setCode(wd[0]);
            w.setName(wd[1]);
            w.setAddress(wd[2]);
            w.setCity(wd[3]);
            w.setCapacityUnits(Integer.parseInt(wd[4]));
            whs.add(warehouseRepo.save(w));
        }

        int binIdx = 1;
        for (int z = 0; z < 10; z++) {
            WarehouseEntity parentWh = whs.get(z % 3);
            WarehouseZoneEntity zone = new WarehouseZoneEntity();
            zone.setWarehouse(parentWh);
            zone.setCode("Z-" + (z + 1));
            zone.setName("Zone " + (z + 1) + " High-Bay");
            zoneRepo.save(zone);

            WarehouseAisleEntity aisle = new WarehouseAisleEntity();
            aisle.setZone(zone);
            aisle.setCode("A-" + (z + 1));
            aisleRepo.save(aisle);

            WarehouseRackEntity rack = new WarehouseRackEntity();
            rack.setAisle(aisle);
            rack.setCode("R-" + (z + 1));
            rackRepo.save(rack);

            for (int b = 0; b < 3; b++) {
                WarehouseBinEntity bin = new WarehouseBinEntity();
                bin.setWarehouse(parentWh);
                bin.setRack(rack);
                bin.setLocationCode(String.format("%s-Z%d-B%02d", parentWh.getCode(), z + 1, binIdx++));
                binRepo.save(bin);
            }
        }

        // 20 Product Categories (Parent + Child hierarchy)
        List<CategoryEntity> cats = new ArrayList<>();
        for (int c = 1; c <= 20; c++) {
            CategoryEntity cat = new CategoryEntity();
            cat.setName(c <= 5 ? "Master Category " + c : "Sub-Category " + c);
            if (c > 5) cat.setParentId(cats.get((c - 1) % 5).getId());
            cat.setDescription("Enterprise SKU taxonomy group " + c);
            cats.add(categoryRepo.save(cat));
        }

        // 100 Unique Products
        List<ProductEntity> products = new ArrayList<>();
        String[] brands = {"Bosch", "Honeywell", "Siemens", "3M Industrial", "Schneider", "Zebra Tech"};
        for (int p = 1; p <= 100; p++) {
            ProductEntity prod = new ProductEntity();
            prod.setSku(String.format("WMS-SKU-%04d", p));
            prod.setBarcode(String.format("890100%06d", p));
            prod.setName(brands[p % brands.length] + " Enterprise Unit #" + p);
            prod.setCategory(cats.get((p - 1) % cats.size()));
            prod.setBrand(brands[p % brands.length]);
            prod.setUnitOfMeasure(p % 4 == 0 ? "BOX" : "PCS");
            prod.setPurchasePrice(BigDecimal.valueOf(250 + (p * 15L)));
            prod.setSellingPrice(BigDecimal.valueOf(340 + (p * 20L)));
            prod.setReorderLevel(20);
            products.add(productRepo.save(prod));
        }

        // 10 Suppliers & 20 Customers
        List<SupplierEntity> suppliers = new ArrayList<>();
        for (int s = 1; s <= 10; s++) {
            SupplierEntity sup = new SupplierEntity();
            sup.setName("Global Supply Partner " + s);
            sup.setCompanyName("SupplyCorp India Pvt Ltd #" + s);
            sup.setContactPerson("Vendor Rep " + s);
            sup.setEmail("vendor" + s + "@supply.demo");
            sup.setGstin("36AABCS100" + s + "F1Z5");
            suppliers.add(supplierRepo.save(sup));
        }
        List<CustomerEntity> customers = new ArrayList<>();
        for (int c = 1; c <= 20; c++) {
            CustomerEntity cust = new CustomerEntity();
            cust.setName("Enterprise Wholesale Client " + c);
            cust.setEmail("client" + c + "@buyer.demo");
            cust.setBillingAddress("Commercial Hub Plot " + c + ", Hyderabad");
            cust.setShippingAddress("Retail DC Gate " + c + ", Hyderabad");
            customers.add(customerRepo.save(cust));
        }

        // Opening Inventory across 3 warehouses (first 30 products + low-stock item)
        for (int i = 0; i < 30; i++) {
            int qty = (i < 3) ? 8 : 85 + i;
            coreService.adjustStock(whs.get(i % 3).getId(), products.get(i).getId(), qty, MovementType.GOODS_RECEIPT,
                    "OPENING-SEED", null, "BATCH-2026", "Seeded opening warehouse balance", "superadmin@wms.demo");
        }

        // Sample PO -> Approved -> Partial GRN + Sample Sales Order
        var po = opsService.createPurchaseOrder(new CreatePoRequest(suppliers.get(0).getId(), whs.get(0).getId(),
                List.of(new PoLineRequest(products.get(0).getId(), 100))), "procurement@wms.demo");
        opsService.approvePurchaseOrder(po.getId(), "whmanager@wms.demo");
        opsService.receiveGoods(new CreateGrnRequest(po.getId(),
                List.of(new GrnLineRequest(products.get(0).getId(), 60, 2, 0, "BATCH-GRN-01", null))), "staff@wms.demo");

        opsService.createSalesOrderWithReservation(new CreateSalesOrderRequest(customers.get(0).getId(), whs.get(0).getId(),
                List.of(new PoLineRequest(products.get(0).getId(), 10))), "sales@wms.demo");

        System.out.println("[WMS Seed] Seeded 6 role accounts, 3 warehouses, 10 zones, 30 bins, 20 categories, 100 products, 10 suppliers, 20 customers.");
    }
}
