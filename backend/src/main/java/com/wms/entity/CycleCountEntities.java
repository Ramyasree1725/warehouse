package com.wms.entity;

import com.wms.enums.CycleCountStatus;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Entities supporting physical cycle counting, blind count recording,
 * variance calculation, and inventory ledger reconciliation.
 */
public class CycleCountEntities {

    @Entity(name = "CycleCountPlan")
    @Table(name = "cycle_count_plans")
    public static class CycleCountPlanEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "plan_code", nullable = false, unique = true, length = 60)
        private String planCode;

        @Column(name = "warehouse_id", nullable = false)
        private Long warehouseId;

        @Column(name = "zone_code", length = 50)
        private String zoneCode;

        @Column(name = "scheduled_date", nullable = false)
        private LocalDate scheduledDate;

        @Enumerated(EnumType.STRING)
        @Column(nullable = false, length = 30)
        private CycleCountStatus status = CycleCountStatus.PLANNED;

        @Column(name = "assigned_counter", length = 150)
        private String assignedCounter;

        @Column(name = "blind_count", nullable = false)
        private Boolean blindCount = true;

        @Column(name = "total_variance_units", nullable = false)
        private Integer totalVarianceUnits = 0;

        @Column(name = "total_variance_value", precision = 14, scale = 2, nullable = false)
        private BigDecimal totalVarianceValue = BigDecimal.ZERO;

        @Column(name = "notes", length = 400)
        private String notes;

        @Column(name = "created_by", length = 150)
        private String createdBy;

        @Column(name = "approved_by", length = 150)
        private String approvedBy;

        @Column(name = "created_at", nullable = false)
        private LocalDateTime createdAt = LocalDateTime.now();

        @Column(name = "reconciled_at")
        private LocalDateTime reconciledAt;

        public Long getId() { return id; }
        public String getPlanCode() { return planCode; }
        public void setPlanCode(String planCode) { this.planCode = planCode; }
        public Long getWarehouseId() { return warehouseId; }
        public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }
        public String getZoneCode() { return zoneCode; }
        public void setZoneCode(String zoneCode) { this.zoneCode = zoneCode; }
        public LocalDate getScheduledDate() { return scheduledDate; }
        public void setScheduledDate(LocalDate scheduledDate) { this.scheduledDate = scheduledDate; }
        public CycleCountStatus getStatus() { return status; }
        public void setStatus(CycleCountStatus status) { this.status = status; }
        public String getAssignedCounter() { return assignedCounter; }
        public void setAssignedCounter(String assignedCounter) { this.assignedCounter = assignedCounter; }
        public Boolean getBlindCount() { return blindCount; }
        public void setBlindCount(Boolean blindCount) { this.blindCount = blindCount; }
        public Integer getTotalVarianceUnits() { return totalVarianceUnits; }
        public void setTotalVarianceUnits(Integer totalVarianceUnits) { this.totalVarianceUnits = totalVarianceUnits; }
        public BigDecimal getTotalVarianceValue() { return totalVarianceValue; }
        public void setTotalVarianceValue(BigDecimal totalVarianceValue) { this.totalVarianceValue = totalVarianceValue; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
        public String getCreatedBy() { return createdBy; }
        public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
        public String getApprovedBy() { return approvedBy; }
        public void setApprovedBy(String approvedBy) { this.approvedBy = approvedBy; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
        public LocalDateTime getReconciledAt() { return reconciledAt; }
        public void setReconciledAt(LocalDateTime reconciledAt) { this.reconciledAt = reconciledAt; }
    }

    @Entity(name = "CycleCountLine")
    @Table(name = "cycle_count_lines")
    public static class CycleCountLineEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "plan_id", nullable = false)
        private Long planId;

        @Column(name = "product_id", nullable = false)
        private Long productId;

        @Column(name = "sku", nullable = false, length = 60)
        private String sku;

        @Column(name = "bin_code", length = 80)
        private String binCode;

        @Column(name = "expected_qty", nullable = false)
        private Integer expectedQty = 0;

        @Column(name = "counted_qty")
        private Integer countedQty;

        @Column(name = "variance_qty", nullable = false)
        private Integer varianceQty = 0;

        @Column(name = "unit_cost", precision = 12, scale = 2, nullable = false)
        private BigDecimal unitCost = BigDecimal.ZERO;

        @Column(name = "variance_value", precision = 14, scale = 2, nullable = false)
        private BigDecimal varianceValue = BigDecimal.ZERO;

        @Column(name = "recount_required", nullable = false)
        private Boolean recountRequired = false;

        @Column(name = "counted_by", length = 150)
        private String countedBy;

        @Column(name = "counted_at")
        private LocalDateTime countedAt;

        @Column(name = "discrepancy_reason", length = 255)
        private String discrepancyReason;

        public Long getId() { return id; }
        public Long getPlanId() { return planId; }
        public void setPlanId(Long planId) { this.planId = planId; }
        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        public String getSku() { return sku; }
        public void setSku(String sku) { this.sku = sku; }
        public String getBinCode() { return binCode; }
        public void setBinCode(String binCode) { this.binCode = binCode; }
        public Integer getExpectedQty() { return expectedQty; }
        public void setExpectedQty(Integer expectedQty) { this.expectedQty = expectedQty; }
        public Integer getCountedQty() { return countedQty; }
        public void setCountedQty(Integer countedQty) { this.countedQty = countedQty; }
        public Integer getVarianceQty() { return varianceQty; }
        public void setVarianceQty(Integer varianceQty) { this.varianceQty = varianceQty; }
        public BigDecimal getUnitCost() { return unitCost; }
        public void setUnitCost(BigDecimal unitCost) { this.unitCost = unitCost; }
        public BigDecimal getVarianceValue() { return varianceValue; }
        public void setVarianceValue(BigDecimal varianceValue) { this.varianceValue = varianceValue; }
        public Boolean getRecountRequired() { return recountRequired; }
        public void setRecountRequired(Boolean recountRequired) { this.recountRequired = recountRequired; }
        public String getCountedBy() { return countedBy; }
        public void setCountedBy(String countedBy) { this.countedBy = countedBy; }
        public LocalDateTime getCountedAt() { return countedAt; }
        public void setCountedAt(LocalDateTime countedAt) { this.countedAt = countedAt; }
        public String getDiscrepancyReason() { return discrepancyReason; }
        public void setDiscrepancyReason(String discrepancyReason) { this.discrepancyReason = discrepancyReason; }
    }
}
