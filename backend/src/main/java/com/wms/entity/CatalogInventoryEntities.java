package com.wms.entity;

import com.wms.enums.MovementType;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class CatalogInventoryEntities {

    @Entity(name = "Category")
    @Table(name = "categories")
    public static class CategoryEntity {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;
        @Column(nullable = false, unique = true)
        private String name;
        private Long parentId;
        private String description;

        public Long getId() { return id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public Long getParentId() { return parentId; }
        public void setParentId(Long parentId) { this.parentId = parentId; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
    }

    @Entity(name = "Product")
    @Table(name = "products")
    public static class ProductEntity {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;
        @Column(nullable = false, unique = true, length = 60)
        private String sku;
        @Column(unique = true, length = 80)
        private String barcode;
        @Column(nullable = false, length = 160)
        private String name;
        private String description;
        @ManyToOne @JoinColumn(name = "category_id", nullable = false)
        private CategoryEntity category;
        private String brand;
        private String unitOfMeasure = "PCS";
        @Column(precision = 12, scale = 2, nullable = false)
        private BigDecimal purchasePrice;
        @Column(precision = 12, scale = 2, nullable = false)
        private BigDecimal sellingPrice;
        private Integer reorderLevel = 15;
        private Boolean active = true;
        private LocalDateTime createdAt = LocalDateTime.now();

        public Long getId() { return id; }
        public String getSku() { return sku; }
        public void setSku(String sku) { this.sku = sku; }
        public String getBarcode() { return barcode; }
        public void setBarcode(String barcode) { this.barcode = barcode; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public CategoryEntity getCategory() { return category; }
        public void setCategory(CategoryEntity category) { this.category = category; }
        public String getBrand() { return brand; }
        public void setBrand(String brand) { this.brand = brand; }
        public String getUnitOfMeasure() { return unitOfMeasure; }
        public void setUnitOfMeasure(String unitOfMeasure) { this.unitOfMeasure = unitOfMeasure; }
        public BigDecimal getPurchasePrice() { return purchasePrice; }
        public void setPurchasePrice(BigDecimal purchasePrice) { this.purchasePrice = purchasePrice; }
        public BigDecimal getSellingPrice() { return sellingPrice; }
        public void setSellingPrice(BigDecimal sellingPrice) { this.sellingPrice = sellingPrice; }
        public Integer getReorderLevel() { return reorderLevel; }
        public void setReorderLevel(Integer reorderLevel) { this.reorderLevel = reorderLevel; }
        public Boolean getActive() { return active; }
        public void setActive(Boolean active) { this.active = active; }
    }

    @Entity(name = "Supplier")
    @Table(name = "suppliers")
    public static class SupplierEntity {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;
        @Column(nullable = false)
        private String name;
        private String companyName;
        private String contactPerson;
        private String email;
        private String phone;
        private String address;
        private String gstin;
        private Boolean active = true;

        public Long getId() { return id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getCompanyName() { return companyName; }
        public void setCompanyName(String companyName) { this.companyName = companyName; }
        public String getContactPerson() { return contactPerson; }
        public void setContactPerson(String contactPerson) { this.contactPerson = contactPerson; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
        public String getAddress() { return address; }
        public void setAddress(String address) { this.address = address; }
        public String getGstin() { return gstin; }
        public void setGstin(String gstin) { this.gstin = gstin; }
        public Boolean getActive() { return active; }
        public void setActive(Boolean active) { this.active = active; }
    }

    @Entity(name = "Customer")
    @Table(name = "customers")
    public static class CustomerEntity {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;
        @Column(nullable = false)
        private String name;
        private String email;
        private String phone;
        private String billingAddress;
        private String shippingAddress;
        private Boolean active = true;

        public Long getId() { return id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
        public String getBillingAddress() { return billingAddress; }
        public void setBillingAddress(String billingAddress) { this.billingAddress = billingAddress; }
        public String getShippingAddress() { return shippingAddress; }
        public void setShippingAddress(String shippingAddress) { this.shippingAddress = shippingAddress; }
        public Boolean getActive() { return active; }
        public void setActive(Boolean active) { this.active = active; }
    }

    @Entity(name = "Inventory")
    @Table(name = "inventory", uniqueConstraints = @UniqueConstraint(columnNames = {"warehouse_id", "product_id"}))
    public static class InventoryEntity {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;
        @ManyToOne @JoinColumn(name = "warehouse_id", nullable = false)
        private IdentityEntities.WarehouseEntity warehouse;
        @ManyToOne @JoinColumn(name = "product_id", nullable = false)
        private ProductEntity product;
        @ManyToOne @JoinColumn(name = "bin_id")
        private IdentityEntities.WarehouseBinEntity bin;
        @Column(name = "quantity_on_hand", nullable = false)
        private Integer quantityOnHand = 0;
        @Column(name = "quantity_reserved", nullable = false)
        private Integer quantityReserved = 0;
        private String batchNumber;
        private LocalDate expiryDate;
        @Version
        private Long version = 0L;

        public Long getId() { return id; }
        public IdentityEntities.WarehouseEntity getWarehouse() { return warehouse; }
        public void setWarehouse(IdentityEntities.WarehouseEntity warehouse) { this.warehouse = warehouse; }
        public ProductEntity getProduct() { return product; }
        public void setProduct(ProductEntity product) { this.product = product; }
        public IdentityEntities.WarehouseBinEntity getBin() { return bin; }
        public void setBin(IdentityEntities.WarehouseBinEntity bin) { this.bin = bin; }
        public Integer getQuantityOnHand() { return quantityOnHand; }
        public void setQuantityOnHand(Integer quantityOnHand) { this.quantityOnHand = quantityOnHand; }
        public Integer getQuantityReserved() { return quantityReserved; }
        public void setQuantityReserved(Integer quantityReserved) { this.quantityReserved = quantityReserved; }
        public String getBatchNumber() { return batchNumber; }
        public void setBatchNumber(String batchNumber) { this.batchNumber = batchNumber; }
        public LocalDate getExpiryDate() { return expiryDate; }
        public void setExpiryDate(LocalDate expiryDate) { this.expiryDate = expiryDate; }
        public int getAvailableToPromise() { return Math.max(0, quantityOnHand - quantityReserved); }
    }

    @Entity(name = "InventoryMovement")
    @Table(name = "inventory_movements")
    public static class InventoryMovementEntity {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;
        private Long warehouseId;
        private Long productId;
        @Enumerated(EnumType.STRING)
        private MovementType movementType;
        private Integer qtyDelta;
        private Integer balanceAfter;
        private String referenceNumber;
        private String notes;
        private String actorEmail;
        private LocalDateTime createdAt = LocalDateTime.now();

        public Long getId() { return id; }
        public Long getWarehouseId() { return warehouseId; }
        public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }
        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        public MovementType getMovementType() { return movementType; }
        public void setMovementType(MovementType movementType) { this.movementType = movementType; }
        public Integer getQtyDelta() { return qtyDelta; }
        public void setQtyDelta(Integer qtyDelta) { this.qtyDelta = qtyDelta; }
        public Integer getBalanceAfter() { return balanceAfter; }
        public void setBalanceAfter(Integer balanceAfter) { this.balanceAfter = balanceAfter; }
        public String getReferenceNumber() { return referenceNumber; }
        public void setReferenceNumber(String referenceNumber) { this.referenceNumber = referenceNumber; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
        public String getActorEmail() { return actorEmail; }
        public void setActorEmail(String actorEmail) { this.actorEmail = actorEmail; }
        public LocalDateTime getCreatedAt() { return createdAt; }
    }
}
