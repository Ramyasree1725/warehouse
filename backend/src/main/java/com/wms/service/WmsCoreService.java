package com.wms.service;

import com.wms.dto.WmsDtos.*;
import com.wms.entity.CatalogInventoryEntities.*;
import com.wms.entity.FulfillmentAuditEntities.AuditLogEntity;
import com.wms.entity.IdentityEntities.*;
import com.wms.enums.MovementType;
import com.wms.exception.WmsExceptions.*;
import com.wms.repository.WmsRepositories.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@Service
public class WmsCoreService {
    private final UserRepo userRepo;
    private final RoleRepo roleRepo;
    private final WarehouseRepo warehouseRepo;
    private final BinRepo binRepo;
    private final CategoryRepo categoryRepo;
    private final ProductRepo productRepo;
    private final InventoryRepo inventoryRepo;
    private final MovementRepo movementRepo;
    private final PoItemRepo poItemRepo;
    private final SalesOrderItemRepo salesItemRepo;
    private final AuditRepo auditRepo;
    private final PasswordEncoder passwordEncoder;

    public WmsCoreService(UserRepo userRepo, RoleRepo roleRepo, WarehouseRepo warehouseRepo, BinRepo binRepo,
                          CategoryRepo categoryRepo, ProductRepo productRepo, InventoryRepo inventoryRepo,
                          MovementRepo movementRepo, PoItemRepo poItemRepo, SalesOrderItemRepo salesItemRepo,
                          AuditRepo auditRepo, PasswordEncoder passwordEncoder) {
        this.userRepo = userRepo;
        this.roleRepo = roleRepo;
        this.warehouseRepo = warehouseRepo;
        this.binRepo = binRepo;
        this.categoryRepo = categoryRepo;
        this.productRepo = productRepo;
        this.inventoryRepo = inventoryRepo;
        this.movementRepo = movementRepo;
        this.poItemRepo = poItemRepo;
        this.salesItemRepo = salesItemRepo;
        this.auditRepo = auditRepo;
        this.passwordEncoder = passwordEncoder;
    }

    public void recordAudit(String actor, String action, String entityType, String entityId, String desc) {
        AuditLogEntity log = new AuditLogEntity();
        log.setActorEmail(actor);
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setDescription(desc);
        auditRepo.save(log);
    }

    @Transactional
    public AuthUserDto createUser(CreateUserRequest req, String actor) {
        if (userRepo.existsByEmail(req.email().toLowerCase())) throw new ConflictException("Email already exists");
        RoleEntity role = roleRepo.findByName(req.role().toUpperCase())
                .orElseThrow(() -> new BadRequestException("Invalid role: " + req.role()));
        UserEntity u = new UserEntity();
        u.setFullName(req.fullName());
        u.setEmail(req.email().toLowerCase());
        u.setPasswordHash(passwordEncoder.encode(req.password()));
        u.setRoles(Set.of(role));
        userRepo.save(u);
        recordAudit(actor, "USER_CREATED", "User", String.valueOf(u.getId()), u.getEmail() + " (" + role.getName() + ")");
        return new AuthUserDto(u.getId(), u.getFullName(), u.getEmail(), List.of(role.getName()));
    }

    @Transactional
    public WarehouseDto createWarehouse(WarehouseRequest req, String actor) {
        if (warehouseRepo.existsByCode(req.code().toUpperCase())) throw new ConflictException("Duplicate warehouse code");
        WarehouseEntity w = new WarehouseEntity();
        w.setCode(req.code().toUpperCase());
        w.setName(req.name());
        w.setAddress(req.address());
        w.setCity(req.city());
        w.setCapacityUnits(req.capacityUnits() != null ? req.capacityUnits() : 10000);
        warehouseRepo.save(w);
        recordAudit(actor, "WAREHOUSE_CREATED", "Warehouse", String.valueOf(w.getId()), w.getCode());
        return new WarehouseDto(w.getId(), w.getCode(), w.getName(), w.getAddress(), w.getCity(), w.getCapacityUnits(), w.getActive());
    }

    @Transactional
    public ProductDto createProduct(ProductRequest req, String actor) {
        String skuUp = req.sku().trim().toUpperCase();
        if (productRepo.existsBySku(skuUp)) throw new ConflictException("Duplicate SKU: " + skuUp);
        if (req.barcode() != null && !req.barcode().isBlank() && productRepo.existsByBarcode(req.barcode().trim())) {
            throw new ConflictException("Duplicate Barcode: " + req.barcode());
        }
        CategoryEntity cat = categoryRepo.findById(req.categoryId()).orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        ProductEntity p = new ProductEntity();
        p.setSku(skuUp);
        p.setBarcode(req.barcode() != null && !req.barcode().isBlank() ? req.barcode().trim() : null);
        p.setName(req.name());
        p.setCategory(cat);
        p.setBrand(req.brand());
        p.setUnitOfMeasure(req.unitOfMeasure() != null ? req.unitOfMeasure() : "PCS");
        p.setPurchasePrice(req.purchasePrice());
        p.setSellingPrice(req.sellingPrice());
        p.setReorderLevel(req.reorderLevel() != null ? req.reorderLevel() : 15);
        productRepo.save(p);
        recordAudit(actor, "PRODUCT_CREATED", "Product", String.valueOf(p.getId()), skuUp);
        return toProductDto(p);
    }

    @Transactional
    public void deleteProduct(Long productId, String actor) {
        ProductEntity p = productRepo.findById(productId).orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        if (movementRepo.existsByProductId(productId) || poItemRepo.existsByProductId(productId) || salesItemRepo.existsByProductId(productId)) {
            throw new ConflictException("Cannot delete product referenced by historical inventory movements or orders");
        }
        productRepo.delete(p);
        recordAudit(actor, "PRODUCT_DELETED", "Product", String.valueOf(productId), p.getSku());
    }

    @Transactional
    public InventoryViewDto adjustStock(Long warehouseId, Long productId, int qtyDelta, MovementType type,
                                        String refNo, LocalDate expiry, String batch, String notes, String actor) {
        WarehouseEntity wh = warehouseRepo.findById(warehouseId).orElseThrow(() -> new ResourceNotFoundException("Warehouse not found"));
        ProductEntity prod = productRepo.findById(productId).orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        InventoryEntity inv = inventoryRepo.findByWarehouseIdAndProductId(warehouseId, productId).orElseGet(() -> {
            InventoryEntity created = new InventoryEntity();
            created.setWarehouse(wh);
            created.setProduct(prod);
            List<WarehouseBinEntity> bins = binRepo.findByWarehouseId(warehouseId);
            if (!bins.isEmpty()) created.setBin(bins.get(0));
            return created;
        });

        int nextOnHand = inv.getQuantityOnHand() + qtyDelta;
        if (nextOnHand < 0 || nextOnHand < inv.getQuantityReserved()) {
            throw new BadRequestException("Negative or under-reserved inventory blocked (Current onHand=" + inv.getQuantityOnHand() + ", delta=" + qtyDelta + ")");
        }
        inv.setQuantityOnHand(nextOnHand);
        if (batch != null) inv.setBatchNumber(batch);
        if (expiry != null) inv.setExpiryDate(expiry);
        inventoryRepo.save(inv);

        InventoryMovementEntity mov = new InventoryMovementEntity();
        mov.setWarehouseId(warehouseId);
        mov.setProductId(productId);
        mov.setMovementType(type);
        mov.setQtyDelta(qtyDelta);
        mov.setBalanceAfter(nextOnHand);
        mov.setReferenceNumber(refNo);
        mov.setNotes(notes);
        mov.setActorEmail(actor);
        movementRepo.save(mov);

        return toInvDto(inv);
    }

    public List<InventoryViewDto> listInventory() {
        return inventoryRepo.findAll().stream().map(this::toInvDto).toList();
    }

    public ProductDto toProductDto(ProductEntity p) {
        return new ProductDto(p.getId(), p.getSku(), p.getBarcode(), p.getName(),
                p.getCategory() != null ? p.getCategory().getName() : "-",
                p.getBrand(), p.getUnitOfMeasure(), p.getPurchasePrice(), p.getSellingPrice(), p.getReorderLevel(), p.getActive());
    }

    public InventoryViewDto toInvDto(InventoryEntity inv) {
        BigDecimal val = inv.getProduct().getPurchasePrice().multiply(BigDecimal.valueOf(inv.getQuantityOnHand()));
        return new InventoryViewDto(
                inv.getId(),
                inv.getWarehouse().getId(),
                inv.getWarehouse().getCode(),
                inv.getProduct().getId(),
                inv.getProduct().getSku(),
                inv.getProduct().getName(),
                inv.getBin() != null ? inv.getBin().getLocationCode() : "UNASSIGNED",
                inv.getQuantityOnHand(),
                inv.getQuantityReserved(),
                inv.getAvailableToPromise(),
                inv.getProduct().getReorderLevel(),
                val
        );
    }
}
