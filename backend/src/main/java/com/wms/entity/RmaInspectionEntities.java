package com.wms.entity;

import com.wms.enums.RmaInspectionEnums.*;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * JPA entities for reverse logistics RMA inspection orders, item grading,
 * refurbishment repair work orders, and vendor recovery credit claims.
 */
public class RmaInspectionEntities {

    @Entity(name = "RmaInspectionOrder")
    @Table(name = "rma_inspection_orders")
    public static class RmaInspectionOrderEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "rma_code", nullable = false, unique = true, length = 60)
        private String rmaCode;

        @Column(name = "warehouse_id", nullable = false)
        private Long warehouseId;

        @Column(name = "customer_reference", nullable = false, length = 120)
        private String customerReference;

        @Column(name = "sales_order_reference", length = 80)
        private String salesOrderReference;

        @Column(name = "return_reason", nullable = false, length = 250)
        private String returnReason;

        @Enumerated(EnumType.STRING)
        @Column(nullable = false, length = 30)
        private RmaOrderStatus status = RmaOrderStatus.RECEIVED_AT_DOCK;

        @Column(name = "total_units_expected", nullable = false)
        private Integer totalUnitsExpected = 0;

        @Column(name = "total_units_inspected", nullable = false)
        private Integer totalUnitsInspected = 0;

        @Column(name = "total_recovery_value_inr", precision = 12, scale = 2, nullable = false)
        private BigDecimal totalRecoveryValueInr = BigDecimal.ZERO;

        @Column(name = "created_by", length = 150)
        private String createdBy;

        @Column(name = "created_at", nullable = false)
        private LocalDateTime createdAt = LocalDateTime.now();

        @Column(name = "closed_at")
        private LocalDateTime closedAt;

        public Long getId() { return id; }
        public String getRmaCode() { return rmaCode; }
        public void setRmaCode(String rmaCode) { this.rmaCode = rmaCode; }
        public Long getWarehouseId() { return warehouseId; }
        public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }
        public String getCustomerReference() { return customerReference; }
        public void setCustomerReference(String customerReference) { this.customerReference = customerReference; }
        public String getSalesOrderReference() { return salesOrderReference; }
        public void setSalesOrderReference(String salesOrderReference) { this.salesOrderReference = salesOrderReference; }
        public String getReturnReason() { return returnReason; }
        public void setReturnReason(String returnReason) { this.returnReason = returnReason; }
        public RmaOrderStatus getStatus() { return status; }
        public void setStatus(RmaOrderStatus status) { this.status = status; }
        public Integer getTotalUnitsExpected() { return totalUnitsExpected; }
        public void setTotalUnitsExpected(Integer totalUnitsExpected) { this.totalUnitsExpected = totalUnitsExpected; }
        public Integer getTotalUnitsInspected() { return totalUnitsInspected; }
        public void setTotalUnitsInspected(Integer totalUnitsInspected) { this.totalUnitsInspected = totalUnitsInspected; }
        public BigDecimal getTotalRecoveryValueInr() { return totalRecoveryValueInr; }
        public void setTotalRecoveryValueInr(BigDecimal totalRecoveryValueInr) { this.totalRecoveryValueInr = totalRecoveryValueInr; }
        public String getCreatedBy() { return createdBy; }
        public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
        public LocalDateTime getClosedAt() { return closedAt; }
        public void setClosedAt(LocalDateTime closedAt) { this.closedAt = closedAt; }
    }

    @Entity(name = "RmaInspectionItem")
    @Table(name = "rma_inspection_items")
    public static class RmaInspectionItemEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "rma_order_id", nullable = false)
        private Long rmaOrderId;

        @Column(name = "product_id", nullable = false)
        private Long productId;

        @Column(name = "sku", nullable = false, length = 60)
        private String sku;

        @Column(name = "serial_number", length = 80)
        private String serialNumber;

        @Column(name = "quantity", nullable = false)
        private Integer quantity;

        @Enumerated(EnumType.STRING)
        @Column(name = "grade", length = 35)
        private InspectionGrade grade;

        @Enumerated(EnumType.STRING)
        @Column(name = "disposition", nullable = false, length = 35)
        private DispositionAction disposition = DispositionAction.PENDING;

        @Column(name = "defect_notes", length = 400)
        private String defectNotes;

        @Column(name = "estimated_recovery_inr", precision = 12, scale = 2, nullable = false)
        private BigDecimal estimatedRecoveryInr = BigDecimal.ZERO;

        @Column(name = "inspected_by", length = 150)
        private String inspectedBy;

        @Column(name = "inspected_at")
        private LocalDateTime inspectedAt;

        public Long getId() { return id; }
        public Long getRmaOrderId() { return rmaOrderId; }
        public void setRmaOrderId(Long rmaOrderId) { this.rmaOrderId = rmaOrderId; }
        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        public String getSku() { return sku; }
        public void setSku(String sku) { this.sku = sku; }
        public String getSerialNumber() { return serialNumber; }
        public void setSerialNumber(String serialNumber) { this.serialNumber = serialNumber; }
        public Integer getQuantity() { return quantity; }
        public void setQuantity(Integer quantity) { this.quantity = quantity; }
        public InspectionGrade getGrade() { return grade; }
        public void setGrade(InspectionGrade grade) { this.grade = grade; }
        public DispositionAction getDisposition() { return disposition; }
        public void setDisposition(DispositionAction disposition) { this.disposition = disposition; }
        public String getDefectNotes() { return defectNotes; }
        public void setDefectNotes(String defectNotes) { this.defectNotes = defectNotes; }
        public BigDecimal getEstimatedRecoveryInr() { return estimatedRecoveryInr; }
        public void setEstimatedRecoveryInr(BigDecimal estimatedRecoveryInr) { this.estimatedRecoveryInr = estimatedRecoveryInr; }
        public String getInspectedBy() { return inspectedBy; }
        public void setInspectedBy(String inspectedBy) { this.inspectedBy = inspectedBy; }
        public LocalDateTime getInspectedAt() { return inspectedAt; }
        public void setInspectedAt(LocalDateTime inspectedAt) { this.inspectedAt = inspectedAt; }
    }

    @Entity(name = "RefurbishmentWorkOrder")
    @Table(name = "rma_refurbishment_orders")
    public static class RefurbishmentWorkOrderEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "work_order_code", nullable = false, unique = true, length = 60)
        private String workOrderCode;

        @Column(name = "rma_order_id", nullable = false)
        private Long rmaOrderId;

        @Column(name = "rma_item_id", nullable = false)
        private Long rmaItemId;

        @Column(name = "product_id", nullable = false)
        private Long productId;

        @Column(name = "sku", nullable = false, length = 60)
        private String sku;

        @Column(name = "quantity", nullable = false)
        private Integer quantity;

        @Column(name = "repair_checklist", nullable = false, length = 400)
        private String repairChecklist;

        @Column(name = "estimated_repair_cost_inr", precision = 10, scale = 2, nullable = false)
        private BigDecimal estimatedRepairCostInr = BigDecimal.ZERO;

        @Column(name = "actual_repair_cost_inr", precision = 10, scale = 2, nullable = false)
        private BigDecimal actualRepairCostInr = BigDecimal.ZERO;

        @Enumerated(EnumType.STRING)
        @Column(nullable = false, length = 30)
        private RefurbishmentStatus status = RefurbishmentStatus.OPEN;

        @Column(name = "technician_email", length = 150)
        private String technicianEmail;

        @Column(name = "created_at", nullable = false)
        private LocalDateTime createdAt = LocalDateTime.now();

        @Column(name = "completed_at")
        private LocalDateTime completedAt;

        public Long getId() { return id; }
        public String getWorkOrderCode() { return workOrderCode; }
        public void setWorkOrderCode(String workOrderCode) { this.workOrderCode = workOrderCode; }
        public Long getRmaOrderId() { return rmaOrderId; }
        public void setRmaOrderId(Long rmaOrderId) { this.rmaOrderId = rmaOrderId; }
        public Long getRmaItemId() { return rmaItemId; }
        public void setRmaItemId(Long rmaItemId) { this.rmaItemId = rmaItemId; }
        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        public String getSku() { return sku; }
        public void setSku(String sku) { this.sku = sku; }
        public Integer getQuantity() { return quantity; }
        public void setQuantity(Integer quantity) { this.quantity = quantity; }
        public String getRepairChecklist() { return repairChecklist; }
        public void setRepairChecklist(String repairChecklist) { this.repairChecklist = repairChecklist; }
        public BigDecimal getEstimatedRepairCostInr() { return estimatedRepairCostInr; }
        public void setEstimatedRepairCostInr(BigDecimal estimatedRepairCostInr) { this.estimatedRepairCostInr = estimatedRepairCostInr; }
        public BigDecimal getActualRepairCostInr() { return actualRepairCostInr; }
        public void setActualRepairCostInr(BigDecimal actualRepairCostInr) { this.actualRepairCostInr = actualRepairCostInr; }
        public RefurbishmentStatus getStatus() { return status; }
        public void setStatus(RefurbishmentStatus status) { this.status = status; }
        public String getTechnicianEmail() { return technicianEmail; }
        public void setTechnicianEmail(String technicianEmail) { this.technicianEmail = technicianEmail; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
        public LocalDateTime getCompletedAt() { return completedAt; }
        public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
    }

    @Entity(name = "VendorRecoveryClaim")
    @Table(name = "rma_vendor_claims")
    public static class VendorRecoveryClaimEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "claim_code", nullable = false, unique = true, length = 60)
        private String claimCode;

        @Column(name = "supplier_id", nullable = false)
        private Long supplierId;

        @Column(name = "rma_order_id", nullable = false)
        private Long rmaOrderId;

        @Column(name = "rma_item_id", nullable = false)
        private Long rmaItemId;

        @Column(name = "claimed_amount_inr", precision = 12, scale = 2, nullable = false)
        private BigDecimal claimedAmountInr;

        @Column(name = "approved_amount_inr", precision = 12, scale = 2, nullable = false)
        private BigDecimal approvedAmountInr = BigDecimal.ZERO;

        @Enumerated(EnumType.STRING)
        @Column(nullable = false, length = 30)
        private VendorClaimStatus status = VendorClaimStatus.SUBMITTED_TO_VENDOR;

        @Column(name = "credit_note_reference", length = 80)
        private String creditNoteReference;

        @Column(name = "created_at", nullable = false)
        private LocalDateTime createdAt = LocalDateTime.now();

        @Column(name = "settled_at")
        private LocalDateTime settledAt;

        public Long getId() { return id; }
        public String getClaimCode() { return claimCode; }
        public void setClaimCode(String claimCode) { this.claimCode = claimCode; }
        public Long getSupplierId() { return supplierId; }
        public void setSupplierId(Long supplierId) { this.supplierId = supplierId; }
        public Long getRmaOrderId() { return rmaOrderId; }
        public void setRmaOrderId(Long rmaOrderId) { this.rmaOrderId = rmaOrderId; }
        public Long getRmaItemId() { return rmaItemId; }
        public void setRmaItemId(Long rmaItemId) { this.rmaItemId = rmaItemId; }
        public BigDecimal getClaimedAmountInr() { return claimedAmountInr; }
        public void setClaimedAmountInr(BigDecimal claimedAmountInr) { this.claimedAmountInr = claimedAmountInr; }
        public BigDecimal getApprovedAmountInr() { return approvedAmountInr; }
        public void setApprovedAmountInr(BigDecimal approvedAmountInr) { this.approvedAmountInr = approvedAmountInr; }
        public VendorClaimStatus getStatus() { return status; }
        public void setStatus(VendorClaimStatus status) { this.status = status; }
        public String getCreditNoteReference() { return creditNoteReference; }
        public void setCreditNoteReference(String creditNoteReference) { this.creditNoteReference = creditNoteReference; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
        public LocalDateTime getSettledAt() { return settledAt; }
        public void setSettledAt(LocalDateTime settledAt) { this.settledAt = settledAt; }
    }
}
