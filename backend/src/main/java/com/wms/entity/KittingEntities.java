package com.wms.entity;

import com.wms.enums.KittingEnums.*;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * JPA entities for Kit Bills of Materials (BOM), BOM component lines,
 * kitting assembly work orders, and warehouse Value-Added Services (VAS) tasks.
 */
public class KittingEntities {

    @Entity(name = "KitBomDefinition")
    @Table(name = "kit_bom_definitions")
    public static class KitBomDefinitionEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "bom_code", nullable = false, unique = true, length = 60)
        private String bomCode;

        @Column(name = "kit_product_id", nullable = false)
        private Long kitProductId;

        @Column(name = "kit_sku", nullable = false, length = 60)
        private String kitSku;

        @Column(name = "kit_name", nullable = false, length = 160)
        private String kitName;

        @Column(name = "version_tag", nullable = false, length = 20)
        private String versionTag = "v1.0";

        @Column(name = "standard_labor_minutes", nullable = false)
        private Integer standardLaborMinutes = 12;

        @Column(name = "assembly_fee_inr", precision = 10, scale = 2, nullable = false)
        private BigDecimal assemblyFeeInr = BigDecimal.valueOf(45.0);

        @Enumerated(EnumType.STRING)
        @Column(nullable = false, length = 25)
        private BomStatus status = BomStatus.ACTIVE;

        @Column(name = "created_at", nullable = false)
        private LocalDateTime createdAt = LocalDateTime.now();

        public Long getId() { return id; }
        public String getBomCode() { return bomCode; }
        public void setBomCode(String bomCode) { this.bomCode = bomCode; }
        public Long getKitProductId() { return kitProductId; }
        public void setKitProductId(Long kitProductId) { this.kitProductId = kitProductId; }
        public String getKitSku() { return kitSku; }
        public void setKitSku(String kitSku) { this.kitSku = kitSku; }
        public String getKitName() { return kitName; }
        public void setKitName(String kitName) { this.kitName = kitName; }
        public String getVersionTag() { return versionTag; }
        public void setVersionTag(String versionTag) { this.versionTag = versionTag; }
        public Integer getStandardLaborMinutes() { return standardLaborMinutes; }
        public void setStandardLaborMinutes(Integer standardLaborMinutes) { this.standardLaborMinutes = standardLaborMinutes; }
        public BigDecimal getAssemblyFeeInr() { return assemblyFeeInr; }
        public void setAssemblyFeeInr(BigDecimal assemblyFeeInr) { this.assemblyFeeInr = assemblyFeeInr; }
        public BomStatus getStatus() { return status; }
        public void setStatus(BomStatus status) { this.status = status; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }

    @Entity(name = "KitBomComponent")
    @Table(name = "kit_bom_components")
    public static class KitBomComponentEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "bom_id", nullable = false)
        private Long bomId;

        @Column(name = "component_product_id", nullable = false)
        private Long componentProductId;

        @Column(name = "component_sku", nullable = false, length = 60)
        private String componentSku;

        @Column(name = "qty_per_kit", nullable = false)
        private Integer qtyPerKit;

        @Column(name = "is_optional", nullable = false)
        private Boolean isOptional = false;

        public Long getId() { return id; }
        public Long getBomId() { return bomId; }
        public void setBomId(Long bomId) { this.bomId = bomId; }
        public Long getComponentProductId() { return componentProductId; }
        public void setComponentProductId(Long componentProductId) { this.componentProductId = componentProductId; }
        public String getComponentSku() { return componentSku; }
        public void setComponentSku(String componentSku) { this.componentSku = componentSku; }
        public Integer getQtyPerKit() { return qtyPerKit; }
        public void setQtyPerKit(Integer qtyPerKit) { this.qtyPerKit = qtyPerKit; }
        public Boolean getIsOptional() { return isOptional; }
        public void setIsOptional(Boolean isOptional) { this.isOptional = isOptional; }
    }

    @Entity(name = "KittingWorkOrder")
    @Table(name = "kit_work_orders")
    public static class KittingWorkOrderEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "work_order_code", nullable = false, unique = true, length = 60)
        private String workOrderCode;

        @Column(name = "warehouse_id", nullable = false)
        private Long warehouseId;

        @Column(name = "bom_id", nullable = false)
        private Long bomId;

        @Column(name = "kit_sku", nullable = false, length = 60)
        private String kitSku;

        @Enumerated(EnumType.STRING)
        @Column(name = "order_type", nullable = false, length = 30)
        private KittingWorkOrderType orderType = KittingWorkOrderType.BUILD_TO_STOCK_KIT;

        @Enumerated(EnumType.STRING)
        @Column(nullable = false, length = 30)
        private KittingWorkOrderStatus status = KittingWorkOrderStatus.PLANNED;

        @Column(name = "target_kit_qty", nullable = false)
        private Integer targetKitQty;

        @Column(name = "completed_kit_qty", nullable = false)
        private Integer completedKitQty = 0;

        @Column(name = "station_code", length = 40)
        private String stationCode;

        @Column(name = "assigned_lead", length = 150)
        private String assignedLead;

        @Column(name = "total_assembly_cost_inr", precision = 12, scale = 2, nullable = false)
        private BigDecimal totalAssemblyCostInr = BigDecimal.ZERO;

        @Column(name = "created_at", nullable = false)
        private LocalDateTime createdAt = LocalDateTime.now();

        @Column(name = "completed_at")
        private LocalDateTime completedAt;

        public Long getId() { return id; }
        public String getWorkOrderCode() { return workOrderCode; }
        public void setWorkOrderCode(String workOrderCode) { this.workOrderCode = workOrderCode; }
        public Long getWarehouseId() { return warehouseId; }
        public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }
        public Long getBomId() { return bomId; }
        public void setBomId(Long bomId) { this.bomId = bomId; }
        public String getKitSku() { return kitSku; }
        public void setKitSku(String kitSku) { this.kitSku = kitSku; }
        public KittingWorkOrderType getOrderType() { return orderType; }
        public void setOrderType(KittingWorkOrderType orderType) { this.orderType = orderType; }
        public KittingWorkOrderStatus getStatus() { return status; }
        public void setStatus(KittingWorkOrderStatus status) { this.status = status; }
        public Integer getTargetKitQty() { return targetKitQty; }
        public void setTargetKitQty(Integer targetKitQty) { this.targetKitQty = targetKitQty; }
        public Integer getCompletedKitQty() { return completedKitQty; }
        public void setCompletedKitQty(Integer completedKitQty) { this.completedKitQty = completedKitQty; }
        public String getStationCode() { return stationCode; }
        public void setStationCode(String stationCode) { this.stationCode = stationCode; }
        public String getAssignedLead() { return assignedLead; }
        public void setAssignedLead(String assignedLead) { this.assignedLead = assignedLead; }
        public BigDecimal getTotalAssemblyCostInr() { return totalAssemblyCostInr; }
        public void setTotalAssemblyCostInr(BigDecimal totalAssemblyCostInr) { this.totalAssemblyCostInr = totalAssemblyCostInr; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
        public LocalDateTime getCompletedAt() { return completedAt; }
        public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
    }

    @Entity(name = "VasServiceTask")
    @Table(name = "kit_vas_tasks")
    public static class VasServiceTaskEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "vas_code", nullable = false, unique = true, length = 60)
        private String vasCode;

        @Column(name = "warehouse_id", nullable = false)
        private Long warehouseId;

        @Column(name = "reference_order", nullable = false, length = 80)
        private String referenceOrder;

        @Enumerated(EnumType.STRING)
        @Column(name = "service_type", nullable = false, length = 40)
        private VasServiceType serviceType;

        @Column(name = "units_to_process", nullable = false)
        private Integer unitsToProcess;

        @Column(name = "unit_fee_inr", precision = 10, scale = 2, nullable = false)
        private BigDecimal unitFeeInr;

        @Column(name = "total_fee_inr", precision = 12, scale = 2, nullable = false)
        private BigDecimal totalFeeInr;

        @Column(name = "instructions", length = 400)
        private String instructions;

        @Enumerated(EnumType.STRING)
        @Column(nullable = false, length = 25)
        private VasTaskStatus status = VasTaskStatus.QUEUED;

        @Column(name = "created_at", nullable = false)
        private LocalDateTime createdAt = LocalDateTime.now();

        @Column(name = "completed_at")
        private LocalDateTime completedAt;

        public Long getId() { return id; }
        public String getVasCode() { return vasCode; }
        public void setVasCode(String vasCode) { this.vasCode = vasCode; }
        public Long getWarehouseId() { return warehouseId; }
        public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }
        public String getReferenceOrder() { return referenceOrder; }
        public void setReferenceOrder(String referenceOrder) { this.referenceOrder = referenceOrder; }
        public VasServiceType getServiceType() { return serviceType; }
        public void setServiceType(VasServiceType serviceType) { this.serviceType = serviceType; }
        public Integer getUnitsToProcess() { return unitsToProcess; }
        public void setUnitsToProcess(Integer unitsToProcess) { this.unitsToProcess = unitsToProcess; }
        public BigDecimal getUnitFeeInr() { return unitFeeInr; }
        public void setUnitFeeInr(BigDecimal unitFeeInr) { this.unitFeeInr = unitFeeInr; }
        public BigDecimal getTotalFeeInr() { return totalFeeInr; }
        public void setTotalFeeInr(BigDecimal totalFeeInr) { this.totalFeeInr = totalFeeInr; }
        public String getInstructions() { return instructions; }
        public void setInstructions(String instructions) { this.instructions = instructions; }
        public VasTaskStatus getStatus() { return status; }
        public void setStatus(VasTaskStatus status) { this.status = status; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
        public LocalDateTime getCompletedAt() { return completedAt; }
        public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
    }
}
