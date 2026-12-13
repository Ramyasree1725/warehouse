package com.wms.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

public class IdentityEntities {

    @Entity(name = "Role")
    @Table(name = "roles")
    public static class RoleEntity {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(nullable = false, unique = true, length = 50)
        private String name;

        public RoleEntity() {}
        public RoleEntity(String name) { this.name = name; }
        public Long getId() { return id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
    }

    @Entity(name = "User")
    @Table(name = "users")
    public static class UserEntity {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "full_name", nullable = false, length = 120)
        private String fullName;

        @Column(nullable = false, unique = true, length = 150)
        private String email;

        @Column(name = "password_hash", nullable = false)
        private String passwordHash;

        private String phone;
        private Boolean active = true;
        private LocalDateTime createdAt = LocalDateTime.now();

        @ManyToMany(fetch = FetchType.EAGER)
        @JoinTable(name = "user_roles",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id"))
        private Set<RoleEntity> roles = new HashSet<>();

        public Long getId() { return id; }
        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getPasswordHash() { return passwordHash; }
        public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
        public Boolean getActive() { return active; }
        public void setActive(Boolean active) { this.active = active; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public Set<RoleEntity> getRoles() { return roles; }
        public void setRoles(Set<RoleEntity> roles) { this.roles = roles; }
    }

    @Entity(name = "Warehouse")
    @Table(name = "warehouses")
    public static class WarehouseEntity {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(nullable = false, unique = true, length = 40)
        private String code;

        @Column(nullable = false, length = 150)
        private String name;

        @Column(nullable = false)
        private String address;

        private String city;
        @Column(name = "capacity_units")
        private Integer capacityUnits = 10000;
        private Long managerUserId;
        private Boolean active = true;
        private LocalDateTime createdAt = LocalDateTime.now();

        public Long getId() { return id; }
        public String getCode() { return code; }
        public void setCode(String code) { this.code = code; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getAddress() { return address; }
        public void setAddress(String address) { this.address = address; }
        public String getCity() { return city; }
        public void setCity(String city) { this.city = city; }
        public Integer getCapacityUnits() { return capacityUnits; }
        public void setCapacityUnits(Integer capacityUnits) { this.capacityUnits = capacityUnits; }
        public Long getManagerUserId() { return managerUserId; }
        public void setManagerUserId(Long managerUserId) { this.managerUserId = managerUserId; }
        public Boolean getActive() { return active; }
        public void setActive(Boolean active) { this.active = active; }
    }

    @Entity(name = "WarehouseZone")
    @Table(name = "warehouse_zones")
    public static class WarehouseZoneEntity {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;
        @ManyToOne @JoinColumn(name = "warehouse_id", nullable = false)
        private WarehouseEntity warehouse;
        private String code;
        private String name;

        public Long getId() { return id; }
        public WarehouseEntity getWarehouse() { return warehouse; }
        public void setWarehouse(WarehouseEntity warehouse) { this.warehouse = warehouse; }
        public String getCode() { return code; }
        public void setCode(String code) { this.code = code; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
    }

    @Entity(name = "WarehouseAisle")
    @Table(name = "warehouse_aisles")
    public static class WarehouseAisleEntity {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;
        @ManyToOne @JoinColumn(name = "zone_id", nullable = false)
        private WarehouseZoneEntity zone;
        private String code;

        public Long getId() { return id; }
        public WarehouseZoneEntity getZone() { return zone; }
        public void setZone(WarehouseZoneEntity zone) { this.zone = zone; }
        public String getCode() { return code; }
        public void setCode(String code) { this.code = code; }
    }

    @Entity(name = "WarehouseRack")
    @Table(name = "warehouse_racks")
    public static class WarehouseRackEntity {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;
        @ManyToOne @JoinColumn(name = "aisle_id", nullable = false)
        private WarehouseAisleEntity aisle;
        private String code;

        public Long getId() { return id; }
        public WarehouseAisleEntity getAisle() { return aisle; }
        public void setAisle(WarehouseAisleEntity aisle) { this.aisle = aisle; }
        public String getCode() { return code; }
        public void setCode(String code) { this.code = code; }
    }

    @Entity(name = "WarehouseBin")
    @Table(name = "warehouse_bins")
    public static class WarehouseBinEntity {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;
        @ManyToOne @JoinColumn(name = "rack_id", nullable = false)
        private WarehouseRackEntity rack;
        @ManyToOne @JoinColumn(name = "warehouse_id", nullable = false)
        private WarehouseEntity warehouse;
        @Column(name = "location_code", nullable = false, unique = true)
        private String locationCode;
        private Integer maxCapacity = 500;

        public Long getId() { return id; }
        public WarehouseRackEntity getRack() { return rack; }
        public void setRack(WarehouseRackEntity rack) { this.rack = rack; }
        public WarehouseEntity getWarehouse() { return warehouse; }
        public void setWarehouse(WarehouseEntity warehouse) { this.warehouse = warehouse; }
        public String getLocationCode() { return locationCode; }
        public void setLocationCode(String locationCode) { this.locationCode = locationCode; }
        public Integer getMaxCapacity() { return maxCapacity; }
        public void setMaxCapacity(Integer maxCapacity) { this.maxCapacity = maxCapacity; }
    }
}
