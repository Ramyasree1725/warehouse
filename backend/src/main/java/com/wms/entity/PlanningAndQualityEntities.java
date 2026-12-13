package com.wms.entity;

import com.wms.enums.AlertCategory;
import com.wms.enums.AlertSeverity;
import com.wms.enums.QualityHoldStatus;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Entities for replenishment reorder policies, QA quarantine holds,
 * automated operational alerts, and supplier SLA scorecards.
 */
public class PlanningAndQualityEntities {

    @Entity(name = "ReorderPolicy")
    @Table(name = "reorder_policies", uniqueConstraints = @UniqueConstraint(columnNames = {"warehouse_id", "product_id"}))
    public static class ReorderPolicyEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "warehouse_id", nullable = false)
        private Long warehouseId;

        @Column(name = "product_id", nullable = false)
        private Long productId;

        @Column(name = "safety_stock", nullable = false)
        private Integer safetyStock = 10;

        @Column(name = "reorder_point", nullable = false)
        private Integer reorderPoint = 20;

        @Column(name = "max_stock_level", nullable = false)
        private Integer maxStockLevel = 200;

        @Column(name = "lead_time_days", nullable = false)
        private Integer leadTimeDays = 5;

        @Column(name = "avg_daily_demand", precision = 10, scale = 2, nullable = false)
        private BigDecimal avgDailyDemand = BigDecimal.valueOf(3.0);

        @Column(name = "preferred_supplier_id")
        private Long preferredSupplierId;

        @Column(name = "auto_replenish", nullable = false)
        private Boolean autoReplenish = false;

        @Column(name = "updated_at", nullable = false)
        private LocalDateTime updatedAt = LocalDateTime.now();

        public Long getId() { return id; }
        public Long getWarehouseId() { return warehouseId; }
        public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }
        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        public Integer getSafetyStock() { return safetyStock; }
        public void setSafetyStock(Integer safetyStock) { this.safetyStock = safetyStock; }
        public Integer getReorderPoint() { return reorderPoint; }
        public void setReorderPoint(Integer reorderPoint) { this.reorderPoint = reorderPoint; }
        public Integer getMaxStockLevel() { return maxStockLevel; }
        public void setMaxStockLevel(Integer maxStockLevel) { this.maxStockLevel = maxStockLevel; }
        public Integer getLeadTimeDays() { return leadTimeDays; }
        public void setLeadTimeDays(Integer leadTimeDays) { this.leadTimeDays = leadTimeDays; }
        public BigDecimal getAvgDailyDemand() { return avgDailyDemand; }
        public void setAvgDailyDemand(BigDecimal avgDailyDemand) { this.avgDailyDemand = avgDailyDemand; }
        public Long getPreferredSupplierId() { return preferredSupplierId; }
        public void setPreferredSupplierId(Long preferredSupplierId) { this.preferredSupplierId = preferredSupplierId; }
        public Boolean getAutoReplenish() { return autoReplenish; }
        public void setAutoReplenish(Boolean autoReplenish) { this.autoReplenish = autoReplenish; }
        public LocalDateTime getUpdatedAt() { return updatedAt; }
        public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    }

    @Entity(name = "QualityHold")
    @Table(name = "quality_holds")
    public static class QualityHoldEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "hold_code", nullable = false, unique = true, length = 60)
        private String holdCode;

        @Column(name = "warehouse_id", nullable = false)
        private Long warehouseId;

        @Column(name = "product_id", nullable = false)
        private Long productId;

        @Column(name = "batch_number", length = 80)
        private String batchNumber;

        @Column(name = "quantity", nullable = false)
        private Integer quantity;

        @Enumerated(EnumType.STRING)
        @Column(nullable = false, length = 30)
        private QualityHoldStatus status = QualityHoldStatus.QUARANTINED;

        @Column(name = "reason", nullable = false, length = 255)
        private String reason;

        @Column(name = "inspector_notes", length = 400)
        private String inspectorNotes;

        @Column(name = "created_by", length = 150)
        private String createdBy;

        @Column(name = "resolved_by", length = 150)
        private String resolvedBy;

        @Column(name = "created_at", nullable = false)
        private LocalDateTime createdAt = LocalDateTime.now();

        @Column(name = "resolved_at")
        private LocalDateTime resolvedAt;

        public Long getId() { return id; }
        public String getHoldCode() { return holdCode; }
        public void setHoldCode(String holdCode) { this.holdCode = holdCode; }
        public Long getWarehouseId() { return warehouseId; }
        public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }
        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        public String getBatchNumber() { return batchNumber; }
        public void setBatchNumber(String batchNumber) { this.batchNumber = batchNumber; }
        public Integer getQuantity() { return quantity; }
        public void setQuantity(Integer quantity) { this.quantity = quantity; }
        public QualityHoldStatus getStatus() { return status; }
        public void setStatus(QualityHoldStatus status) { this.status = status; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
        public String getInspectorNotes() { return inspectorNotes; }
        public void setInspectorNotes(String inspectorNotes) { this.inspectorNotes = inspectorNotes; }
        public String getCreatedBy() { return createdBy; }
        public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
        public String getResolvedBy() { return resolvedBy; }
        public void setResolvedBy(String resolvedBy) { this.resolvedBy = resolvedBy; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
        public LocalDateTime getResolvedAt() { return resolvedAt; }
        public void setResolvedAt(LocalDateTime resolvedAt) { this.resolvedAt = resolvedAt; }
    }

    @Entity(name = "OperationalAlert")
    @Table(name = "operational_alerts")
    public static class OperationalAlertEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "alert_code", nullable = false, unique = true, length = 80)
        private String alertCode;

        @Enumerated(EnumType.STRING)
        @Column(nullable = false, length = 30)
        private AlertCategory category;

        @Enumerated(EnumType.STRING)
        @Column(nullable = false, length = 20)
        private AlertSeverity severity;

        @Column(name = "warehouse_id")
        private Long warehouseId;

        @Column(name = "product_id")
        private Long productId;

        @Column(name = "title", nullable = false, length = 180)
        private String title;

        @Column(name = "message", nullable = false, length = 500)
        private String message;

        @Column(name = "acknowledged", nullable = false)
        private Boolean acknowledged = false;

        @Column(name = "resolved", nullable = false)
        private Boolean resolved = false;

        @Column(name = "acknowledged_by", length = 150)
        private String acknowledgedBy;

        @Column(name = "created_at", nullable = false)
        private LocalDateTime createdAt = LocalDateTime.now();

        @Column(name = "resolved_at")
        private LocalDateTime resolvedAt;

        public Long getId() { return id; }
        public String getAlertCode() { return alertCode; }
        public void setAlertCode(String alertCode) { this.alertCode = alertCode; }
        public AlertCategory getCategory() { return category; }
        public void setCategory(AlertCategory category) { this.category = category; }
        public AlertSeverity getSeverity() { return severity; }
        public void setSeverity(AlertSeverity severity) { this.severity = severity; }
        public Long getWarehouseId() { return warehouseId; }
        public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }
        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public Boolean getAcknowledged() { return acknowledged; }
        public void setAcknowledged(Boolean acknowledged) { this.acknowledged = acknowledged; }
        public Boolean getResolved() { return resolved; }
        public void setResolved(Boolean resolved) { this.resolved = resolved; }
        public String getAcknowledgedBy() { return acknowledgedBy; }
        public void setAcknowledgedBy(String acknowledgedBy) { this.acknowledgedBy = acknowledgedBy; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
        public LocalDateTime getResolvedAt() { return resolvedAt; }
        public void setResolvedAt(LocalDateTime resolvedAt) { this.resolvedAt = resolvedAt; }
    }

    @Entity(name = "SupplierScorecard")
    @Table(name = "supplier_scorecards")
    public static class SupplierScorecardEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "supplier_id", nullable = false, unique = true)
        private Long supplierId;

        @Column(name = "supplier_name", nullable = false, length = 150)
        private String supplierName;

        @Column(name = "total_orders", nullable = false)
        private Integer totalOrders = 0;

        @Column(name = "on_time_rate", precision = 5, scale = 2, nullable = false)
        private BigDecimal onTimeRate = BigDecimal.valueOf(95.00);

        @Column(name = "quality_acceptance_rate", precision = 5, scale = 2, nullable = false)
        private BigDecimal qualityAcceptanceRate = BigDecimal.valueOf(98.00);

        @Column(name = "fill_rate", precision = 5, scale = 2, nullable = false)
        private BigDecimal fillRate = BigDecimal.valueOf(96.00);

        @Column(name = "composite_score", precision = 5, scale = 2, nullable = false)
        private BigDecimal compositeScore = BigDecimal.valueOf(96.30);

        @Column(name = "tier", nullable = false, length = 20)
        private String tier = "GOLD";

        @Column(name = "evaluated_at", nullable = false)
        private LocalDateTime evaluatedAt = LocalDateTime.now();

        public Long getId() { return id; }
        public Long getSupplierId() { return supplierId; }
        public void setSupplierId(Long supplierId) { this.supplierId = supplierId; }
        public String getSupplierName() { return supplierName; }
        public void setSupplierName(String supplierName) { this.supplierName = supplierName; }
        public Integer getTotalOrders() { return totalOrders; }
        public void setTotalOrders(Integer totalOrders) { this.totalOrders = totalOrders; }
        public BigDecimal getOnTimeRate() { return onTimeRate; }
        public void setOnTimeRate(BigDecimal onTimeRate) { this.onTimeRate = onTimeRate; }
        public BigDecimal getQualityAcceptanceRate() { return qualityAcceptanceRate; }
        public void setQualityAcceptanceRate(BigDecimal qualityAcceptanceRate) { this.qualityAcceptanceRate = qualityAcceptanceRate; }
        public BigDecimal getFillRate() { return fillRate; }
        public void setFillRate(BigDecimal fillRate) { this.fillRate = fillRate; }
        public BigDecimal getCompositeScore() { return compositeScore; }
        public void setCompositeScore(BigDecimal compositeScore) { this.compositeScore = compositeScore; }
        public String getTier() { return tier; }
        public void setTier(String tier) { this.tier = tier; }
        public LocalDateTime getEvaluatedAt() { return evaluatedAt; }
        public void setEvaluatedAt(LocalDateTime evaluatedAt) { this.evaluatedAt = evaluatedAt; }
    }
}
