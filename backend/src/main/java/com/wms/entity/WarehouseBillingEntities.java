package com.wms.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Entities supporting warehouse storage billing, 3PL fee policies,
 * invoice line items, and warehouse labor shift productivity tracking.
 */
public class WarehouseBillingEntities {

    @Entity(name = "StorageFeePolicy")
    @Table(name = "storage_fee_policies")
    public static class StorageFeePolicyEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "warehouse_id", nullable = false, unique = true)
        private Long warehouseId;

        @Column(name = "daily_unit_rate", precision = 10, scale = 4, nullable = false)
        private BigDecimal dailyUnitRate = BigDecimal.valueOf(0.50);

        @Column(name = "inbound_handling_fee", precision = 10, scale = 2, nullable = false)
        private BigDecimal inboundHandlingFee = BigDecimal.valueOf(2.00);

        @Column(name = "outbound_pick_fee", precision = 10, scale = 2, nullable = false)
        private BigDecimal outboundPickFee = BigDecimal.valueOf(3.00);

        @Column(name = "tax_rate_percent", precision = 5, scale = 2, nullable = false)
        private BigDecimal taxRatePercent = BigDecimal.valueOf(18.00);

        @Column(name = "currency_code", nullable = false, length = 10)
        private String currencyCode = "INR";

        @Column(name = "updated_by", length = 150)
        private String updatedBy;

        @Column(name = "updated_at", nullable = false)
        private LocalDateTime updatedAt = LocalDateTime.now();

        public Long getId() { return id; }
        public Long getWarehouseId() { return warehouseId; }
        public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }
        public BigDecimal getDailyUnitRate() { return dailyUnitRate; }
        public void setDailyUnitRate(BigDecimal dailyUnitRate) { this.dailyUnitRate = dailyUnitRate; }
        public BigDecimal getInboundHandlingFee() { return inboundHandlingFee; }
        public void setInboundHandlingFee(BigDecimal inboundHandlingFee) { this.inboundHandlingFee = inboundHandlingFee; }
        public BigDecimal getOutboundPickFee() { return outboundPickFee; }
        public void setOutboundPickFee(BigDecimal outboundPickFee) { this.outboundPickFee = outboundPickFee; }
        public BigDecimal getTaxRatePercent() { return taxRatePercent; }
        public void setTaxRatePercent(BigDecimal taxRatePercent) { this.taxRatePercent = taxRatePercent; }
        public String getCurrencyCode() { return currencyCode; }
        public void setCurrencyCode(String currencyCode) { this.currencyCode = currencyCode; }
        public String getUpdatedBy() { return updatedBy; }
        public void setUpdatedBy(String updatedBy) { this.updatedBy = updatedBy; }
        public LocalDateTime getUpdatedAt() { return updatedAt; }
        public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    }

    @Entity(name = "WarehouseInvoice")
    @Table(name = "warehouse_invoices")
    public static class WarehouseInvoiceEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "invoice_number", nullable = false, unique = true, length = 60)
        private String invoiceNumber;

        @Column(name = "warehouse_id", nullable = false)
        private Long warehouseId;

        @Column(name = "period_start", nullable = false)
        private LocalDate periodStart;

        @Column(name = "period_end", nullable = false)
        private LocalDate periodEnd;

        @Column(name = "billable_units", nullable = false)
        private Long billableUnits = 0L;

        @Column(name = "storage_subtotal", precision = 14, scale = 2, nullable = false)
        private BigDecimal storageSubtotal = BigDecimal.ZERO;

        @Column(name = "handling_subtotal", precision = 14, scale = 2, nullable = false)
        private BigDecimal handlingSubtotal = BigDecimal.ZERO;

        @Column(name = "tax_amount", precision = 14, scale = 2, nullable = false)
        private BigDecimal taxAmount = BigDecimal.ZERO;

        @Column(name = "total_amount", precision = 14, scale = 2, nullable = false)
        private BigDecimal totalAmount = BigDecimal.ZERO;

        @Column(name = "status", nullable = false, length = 30)
        private String status = "ISSUED";

        @Column(name = "generated_by", length = 150)
        private String generatedBy;

        @Column(name = "created_at", nullable = false)
        private LocalDateTime createdAt = LocalDateTime.now();

        @Column(name = "paid_at")
        private LocalDateTime paidAt;

        public Long getId() { return id; }
        public String getInvoiceNumber() { return invoiceNumber; }
        public void setInvoiceNumber(String invoiceNumber) { this.invoiceNumber = invoiceNumber; }
        public Long getWarehouseId() { return warehouseId; }
        public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }
        public LocalDate getPeriodStart() { return periodStart; }
        public void setPeriodStart(LocalDate periodStart) { this.periodStart = periodStart; }
        public LocalDate getPeriodEnd() { return periodEnd; }
        public void setPeriodEnd(LocalDate periodEnd) { this.periodEnd = periodEnd; }
        public Long getBillableUnits() { return billableUnits; }
        public void setBillableUnits(Long billableUnits) { this.billableUnits = billableUnits; }
        public BigDecimal getStorageSubtotal() { return storageSubtotal; }
        public void setStorageSubtotal(BigDecimal storageSubtotal) { this.storageSubtotal = storageSubtotal; }
        public BigDecimal getHandlingSubtotal() { return handlingSubtotal; }
        public void setHandlingSubtotal(BigDecimal handlingSubtotal) { this.handlingSubtotal = handlingSubtotal; }
        public BigDecimal getTaxAmount() { return taxAmount; }
        public void setTaxAmount(BigDecimal taxAmount) { this.taxAmount = taxAmount; }
        public BigDecimal getTotalAmount() { return totalAmount; }
        public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getGeneratedBy() { return generatedBy; }
        public void setGeneratedBy(String generatedBy) { this.generatedBy = generatedBy; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
        public LocalDateTime getPaidAt() { return paidAt; }
        public void setPaidAt(LocalDateTime paidAt) { this.paidAt = paidAt; }
    }

    @Entity(name = "BillingLineItem")
    @Table(name = "billing_line_items")
    public static class BillingLineItemEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "invoice_id", nullable = false)
        private Long invoiceId;

        @Column(name = "charge_type", nullable = false, length = 40)
        private String chargeType;

        @Column(name = "description", nullable = false, length = 255)
        private String description;

        @Column(name = "quantity", nullable = false)
        private Long quantity;

        @Column(name = "unit_rate", precision = 10, scale = 4, nullable = false)
        private BigDecimal unitRate;

        @Column(name = "line_total", precision = 14, scale = 2, nullable = false)
        private BigDecimal lineTotal;

        public Long getId() { return id; }
        public Long getInvoiceId() { return invoiceId; }
        public void setInvoiceId(Long invoiceId) { this.invoiceId = invoiceId; }
        public String getChargeType() { return chargeType; }
        public void setChargeType(String chargeType) { this.chargeType = chargeType; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public Long getQuantity() { return quantity; }
        public void setQuantity(Long quantity) { this.quantity = quantity; }
        public BigDecimal getUnitRate() { return unitRate; }
        public void setUnitRate(BigDecimal unitRate) { this.unitRate = unitRate; }
        public BigDecimal getLineTotal() { return lineTotal; }
        public void setLineTotal(BigDecimal lineTotal) { this.lineTotal = lineTotal; }
    }

    @Entity(name = "LaborShiftLog")
    @Table(name = "labor_shift_logs")
    public static class LaborShiftLogEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "shift_code", nullable = false, unique = true, length = 60)
        private String shiftCode;

        @Column(name = "warehouse_id", nullable = false)
        private Long warehouseId;

        @Column(name = "staff_email", nullable = false, length = 150)
        private String staffEmail;

        @Column(name = "shift_date", nullable = false)
        private LocalDate shiftDate;

        @Column(name = "task_area", nullable = false, length = 40)
        private String taskArea;

        @Column(name = "hours_worked", precision = 5, scale = 2, nullable = false)
        private BigDecimal hoursWorked;

        @Column(name = "units_processed", nullable = false)
        private Integer unitsProcessed;

        @Column(name = "units_per_hour", precision = 8, scale = 2, nullable = false)
        private BigDecimal unitsPerHour;

        @Column(name = "error_count", nullable = false)
        private Integer errorCount = 0;

        @Column(name = "logged_at", nullable = false)
        private LocalDateTime loggedAt = LocalDateTime.now();

        public Long getId() { return id; }
        public String getShiftCode() { return shiftCode; }
        public void setShiftCode(String shiftCode) { this.shiftCode = shiftCode; }
        public Long getWarehouseId() { return warehouseId; }
        public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }
        public String getStaffEmail() { return staffEmail; }
        public void setStaffEmail(String staffEmail) { this.staffEmail = staffEmail; }
        public LocalDate getShiftDate() { return shiftDate; }
        public void setShiftDate(LocalDate shiftDate) { this.shiftDate = shiftDate; }
        public String getTaskArea() { return taskArea; }
        public void setTaskArea(String taskArea) { this.taskArea = taskArea; }
        public BigDecimal getHoursWorked() { return hoursWorked; }
        public void setHoursWorked(BigDecimal hoursWorked) { this.hoursWorked = hoursWorked; }
        public Integer getUnitsProcessed() { return unitsProcessed; }
        public void setUnitsProcessed(Integer unitsProcessed) { this.unitsProcessed = unitsProcessed; }
        public BigDecimal getUnitsPerHour() { return unitsPerHour; }
        public void setUnitsPerHour(BigDecimal unitsPerHour) { this.unitsPerHour = unitsPerHour; }
        public Integer getErrorCount() { return errorCount; }
        public void setErrorCount(Integer errorCount) { this.errorCount = errorCount; }
        public LocalDateTime getLoggedAt() { return loggedAt; }
        public void setLoggedAt(LocalDateTime loggedAt) { this.loggedAt = loggedAt; }
    }
}
