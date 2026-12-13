package com.wms.service;

import com.wms.dto.ExtendedEnterpriseDtos.*;
import com.wms.entity.CatalogInventoryEntities.InventoryEntity;
import com.wms.entity.WarehouseBillingEntities.*;
import com.wms.exception.WmsExceptions.BadRequestException;
import com.wms.exception.WmsExceptions.ConflictException;
import com.wms.exception.WmsExceptions.ResourceNotFoundException;
import com.wms.repository.ExtendedWmsRepositories.*;
import com.wms.repository.WmsRepositories.InventoryRepo;
import com.wms.repository.WmsRepositories.WarehouseRepo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Handles 3PL warehouse storage fee policies, periodic billing invoice generation,
 * and staff labor shift productivity metrics.
 */
@Service
public class BillingAndLaborService {

    private static final AtomicLong INV_SEQ = new AtomicLong(8000);
    private static final AtomicLong SHIFT_SEQ = new AtomicLong(9000);

    private final StorageFeePolicyRepo feePolicyRepo;
    private final WarehouseInvoiceRepo invoiceRepo;
    private final BillingLineItemRepo lineItemRepo;
    private final LaborShiftLogRepo laborRepo;
    private final WarehouseRepo warehouseRepo;
    private final InventoryRepo inventoryRepo;
    private final WmsCoreService coreService;

    public BillingAndLaborService(
            StorageFeePolicyRepo feePolicyRepo,
            WarehouseInvoiceRepo invoiceRepo,
            BillingLineItemRepo lineItemRepo,
            LaborShiftLogRepo laborRepo,
            WarehouseRepo warehouseRepo,
            InventoryRepo inventoryRepo,
            WmsCoreService coreService) {
        this.feePolicyRepo = feePolicyRepo;
        this.invoiceRepo = invoiceRepo;
        this.lineItemRepo = lineItemRepo;
        this.laborRepo = laborRepo;
        this.warehouseRepo = warehouseRepo;
        this.inventoryRepo = inventoryRepo;
        this.coreService = coreService;
    }

    public List<StorageFeePolicyEntity> listFeePolicies() {
        return feePolicyRepo.findAll();
    }

    @Transactional
    public StorageFeePolicyEntity upsertFeePolicy(UpsertFeePolicyRequest req, String actor) {
        warehouseRepo.findById(req.warehouseId())
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found: " + req.warehouseId()));
        StorageFeePolicyEntity policy = feePolicyRepo.findByWarehouseId(req.warehouseId())
                .orElseGet(StorageFeePolicyEntity::new);
        policy.setWarehouseId(req.warehouseId());
        policy.setDailyUnitRate(req.dailyUnitRate());
        policy.setInboundHandlingFee(req.inboundHandlingFee());
        policy.setOutboundPickFee(req.outboundPickFee());
        policy.setTaxRatePercent(req.taxRatePercent());
        policy.setUpdatedBy(actor);
        policy.setUpdatedAt(LocalDateTime.now());
        feePolicyRepo.save(policy);

        coreService.recordAudit(actor, "FEE_POLICY_SAVED", "StorageFeePolicy",
                String.valueOf(policy.getId()), "WH=" + req.warehouseId());
        return policy;
    }

    public List<WarehouseInvoiceEntity> listInvoices() {
        return invoiceRepo.findAllByOrderByCreatedAtDesc();
    }

    public Map<String, Object> getInvoiceDetails(Long invoiceId) {
        WarehouseInvoiceEntity inv = invoiceRepo.findById(invoiceId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found: " + invoiceId));
        return Map.of("invoice", inv, "items", lineItemRepo.findByInvoiceId(invoiceId));
    }

    @Transactional
    public WarehouseInvoiceEntity generateInvoice(GenerateInvoiceRequest req, String actor) {
        warehouseRepo.findById(req.warehouseId())
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found: " + req.warehouseId()));
        if (req.periodEnd().isBefore(req.periodStart())) {
            throw new BadRequestException("periodEnd must be on or after periodStart");
        }

        long days = Math.max(1L, ChronoUnit.DAYS.between(req.periodStart(), req.periodEnd()) + 1L);
        StorageFeePolicyEntity policy = feePolicyRepo.findByWarehouseId(req.warehouseId())
                .orElseGet(() -> {
                    StorageFeePolicyEntity def = new StorageFeePolicyEntity();
                    def.setWarehouseId(req.warehouseId());
                    return feePolicyRepo.save(def);
                });

        long totalUnits = inventoryRepo.findByWarehouseId(req.warehouseId()).stream()
                .mapToLong(InventoryEntity::getQuantityOnHand)
                .sum();
        long unitDays = totalUnits * days;

        BigDecimal storageSub = policy.getDailyUnitRate()
                .multiply(BigDecimal.valueOf(unitDays))
                .setScale(2, RoundingMode.HALF_UP);

        int inboundCount = req.inboundTransactions() != null ? req.inboundTransactions() : 0;
        int outboundCount = req.outboundTransactions() != null ? req.outboundTransactions() : 0;
        BigDecimal inboundTotal = policy.getInboundHandlingFee().multiply(BigDecimal.valueOf(inboundCount));
        BigDecimal outboundTotal = policy.getOutboundPickFee().multiply(BigDecimal.valueOf(outboundCount));
        BigDecimal handlingSub = inboundTotal.add(outboundTotal).setScale(2, RoundingMode.HALF_UP);

        BigDecimal preTax = storageSub.add(handlingSub);
        BigDecimal tax = preTax.multiply(policy.getTaxRatePercent())
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

        WarehouseInvoiceEntity invoice = new WarehouseInvoiceEntity();
        invoice.setInvoiceNumber("INV-" + INV_SEQ.incrementAndGet());
        invoice.setWarehouseId(req.warehouseId());
        invoice.setPeriodStart(req.periodStart());
        invoice.setPeriodEnd(req.periodEnd());
        invoice.setBillableUnits(totalUnits);
        invoice.setStorageSubtotal(storageSub);
        invoice.setHandlingSubtotal(handlingSub);
        invoice.setTaxAmount(tax);
        invoice.setTotalAmount(preTax.add(tax).setScale(2, RoundingMode.HALF_UP));
        invoice.setStatus("ISSUED");
        invoice.setGeneratedBy(actor);
        invoiceRepo.save(invoice);

        saveLine(invoice.getId(), "STORAGE", "Daily storage charge (" + days + " days x " + totalUnits + " units)",
                unitDays, policy.getDailyUnitRate(), storageSub);
        if (inboundCount > 0) {
            saveLine(invoice.getId(), "INBOUND_HANDLING", "Inbound dock receiving & putaway handling",
                    inboundCount, policy.getInboundHandlingFee(), inboundTotal.setScale(2, RoundingMode.HALF_UP));
        }
        if (outboundCount > 0) {
            saveLine(invoice.getId(), "OUTBOUND_PICK", "Outbound pick, pack & dispatch handling",
                    outboundCount, policy.getOutboundPickFee(), outboundTotal.setScale(2, RoundingMode.HALF_UP));
        }

        coreService.recordAudit(actor, "INVOICE_GENERATED", "WarehouseInvoice",
                String.valueOf(invoice.getId()), invoice.getInvoiceNumber() + " total=" + invoice.getTotalAmount());
        return invoice;
    }

    @Transactional
    public WarehouseInvoiceEntity markInvoicePaid(Long invoiceId, String actor) {
        WarehouseInvoiceEntity invoice = invoiceRepo.findById(invoiceId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found: " + invoiceId));
        if ("PAID".equalsIgnoreCase(invoice.getStatus())) {
            throw new ConflictException("Invoice already marked PAID");
        }
        invoice.setStatus("PAID");
        invoice.setPaidAt(LocalDateTime.now());
        invoiceRepo.save(invoice);
        coreService.recordAudit(actor, "INVOICE_PAID", "WarehouseInvoice",
                String.valueOf(invoiceId), invoice.getInvoiceNumber());
        return invoice;
    }

    public List<LaborShiftLogEntity> listLaborShifts() {
        return laborRepo.findAllByOrderByShiftDateDesc();
    }

    @Transactional
    public LaborShiftLogEntity logLaborShift(LogLaborShiftRequest req, String actor) {
        warehouseRepo.findById(req.warehouseId())
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found: " + req.warehouseId()));
        if (req.hoursWorked().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("hoursWorked must be positive");
        }

        BigDecimal uph = BigDecimal.valueOf(req.unitsProcessed())
                .divide(req.hoursWorked(), 2, RoundingMode.HALF_UP);

        LaborShiftLogEntity log = new LaborShiftLogEntity();
        log.setShiftCode("SHF-" + SHIFT_SEQ.incrementAndGet());
        log.setWarehouseId(req.warehouseId());
        log.setStaffEmail(req.staffEmail().trim().toLowerCase());
        log.setShiftDate(req.shiftDate() != null ? req.shiftDate() : LocalDate.now());
        log.setTaskArea(req.taskArea().trim().toUpperCase());
        log.setHoursWorked(req.hoursWorked());
        log.setUnitsProcessed(req.unitsProcessed());
        log.setUnitsPerHour(uph);
        log.setErrorCount(req.errorCount() != null ? req.errorCount() : 0);
        laborRepo.save(log);

        coreService.recordAudit(actor, "LABOR_SHIFT_LOGGED", "LaborShiftLog",
                String.valueOf(log.getId()), log.getShiftCode() + " UPH=" + uph);
        return log;
    }

    public Map<String, Object> summarizeLaborProductivity() {
        List<LaborShiftLogEntity> logs = laborRepo.findAll();
        if (logs.isEmpty()) {
            return Map.of("totalShifts", 0, "totalUnitsProcessed", 0, "avgUnitsPerHour", 0.0, "totalErrors", 0);
        }
        long units = logs.stream().mapToLong(LaborShiftLogEntity::getUnitsProcessed).sum();
        long errors = logs.stream().mapToLong(LaborShiftLogEntity::getErrorCount).sum();
        double avgUph = logs.stream().mapToDouble(l -> l.getUnitsPerHour().doubleValue()).average().orElse(0.0);
        return Map.of(
                "totalShifts", logs.size(),
                "totalUnitsProcessed", units,
                "avgUnitsPerHour", BigDecimal.valueOf(avgUph).setScale(2, RoundingMode.HALF_UP).doubleValue(),
                "totalErrors", errors
        );
    }

    private void saveLine(Long invoiceId, String type, String desc, long qty, BigDecimal rate, BigDecimal total) {
        BillingLineItemEntity item = new BillingLineItemEntity();
        item.setInvoiceId(invoiceId);
        item.setChargeType(type);
        item.setDescription(desc);
        item.setQuantity(qty);
        item.setUnitRate(rate);
        item.setLineTotal(total);
        lineItemRepo.save(item);
    }
}
