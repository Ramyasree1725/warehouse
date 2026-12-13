package com.wms.service;

import com.wms.dto.ExtendedEnterpriseDtos.GenerateInvoiceRequest;
import com.wms.dto.ExtendedEnterpriseDtos.LogLaborShiftRequest;
import com.wms.entity.CatalogInventoryEntities.InventoryEntity;
import com.wms.entity.IdentityEntities.WarehouseEntity;
import com.wms.entity.WarehouseBillingEntities.LaborShiftLogEntity;
import com.wms.entity.WarehouseBillingEntities.StorageFeePolicyEntity;
import com.wms.entity.WarehouseBillingEntities.WarehouseInvoiceEntity;
import com.wms.exception.WmsExceptions.BadRequestException;
import com.wms.repository.ExtendedWmsRepositories.*;
import com.wms.repository.WmsRepositories.InventoryRepo;
import com.wms.repository.WmsRepositories.WarehouseRepo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BillingAndLaborServiceTest {

    @Mock private StorageFeePolicyRepo feePolicyRepo;
    @Mock private WarehouseInvoiceRepo invoiceRepo;
    @Mock private BillingLineItemRepo lineItemRepo;
    @Mock private LaborShiftLogRepo laborRepo;
    @Mock private WarehouseRepo warehouseRepo;
    @Mock private InventoryRepo inventoryRepo;
    @Mock private WmsCoreService coreService;

    private BillingAndLaborService service;

    @BeforeEach
    void setUp() {
        service = new BillingAndLaborService(
                feePolicyRepo, invoiceRepo, lineItemRepo, laborRepo, warehouseRepo, inventoryRepo, coreService);
    }

    @Test
    void generatesInvoiceWithStorageHandlingAndGstTax() {
        when(warehouseRepo.findById(1L)).thenReturn(Optional.of(new WarehouseEntity()));

        StorageFeePolicyEntity policy = new StorageFeePolicyEntity();
        policy.setWarehouseId(1L);
        policy.setDailyUnitRate(new BigDecimal("1.00"));
        policy.setInboundHandlingFee(new BigDecimal("10.00"));
        policy.setOutboundPickFee(new BigDecimal("20.00"));
        policy.setTaxRatePercent(new BigDecimal("18.00"));
        when(feePolicyRepo.findByWarehouseId(1L)).thenReturn(Optional.of(policy));

        InventoryEntity inv = new InventoryEntity();
        inv.setQuantityOnHand(100);
        when(inventoryRepo.findByWarehouseId(1L)).thenReturn(List.of(inv));
        when(invoiceRepo.save(any())).thenAnswer(a -> {
            WarehouseInvoiceEntity w = a.getArgument(0);
            ReflectionTestUtils.setField(w, "id", 44L);
            return w;
        });

        // 2 days * 100 units * 1.00 = 200.00 storage; 2*10 + 1*20 = 40.00 handling; tax = 18% of 240 = 43.20; total = 283.20
        WarehouseInvoiceEntity invoice = service.generateInvoice(
                new GenerateInvoiceRequest(1L, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 2), 2, 1),
                "mgr@wms.demo"
        );

        assertThat(invoice.getStorageSubtotal()).isEqualByComparingTo("200.00");
        assertThat(invoice.getHandlingSubtotal()).isEqualByComparingTo("40.00");
        assertThat(invoice.getTaxAmount()).isEqualByComparingTo("43.20");
        assertThat(invoice.getTotalAmount()).isEqualByComparingTo("283.20");
        verify(lineItemRepo, times(3)).save(any());
    }

    @Test
    void logsLaborShiftAndComputesUnitsPerHour() {
        when(warehouseRepo.findById(1L)).thenReturn(Optional.of(new WarehouseEntity()));
        when(laborRepo.save(any())).thenAnswer(a -> {
            LaborShiftLogEntity l = a.getArgument(0);
            ReflectionTestUtils.setField(l, "id", 12L);
            return l;
        });

        LaborShiftLogEntity shift = service.logLaborShift(
                new LogLaborShiftRequest(1L, "STAFF@WMS.DEMO", LocalDate.now(), "packing", new BigDecimal("4.00"), 140, 1),
                "mgr@wms.demo"
        );

        assertThat(shift.getStaffEmail()).isEqualTo("staff@wms.demo");
        assertThat(shift.getTaskArea()).isEqualTo("PACKING");
        assertThat(shift.getUnitsPerHour()).isEqualByComparingTo("35.00");

        when(laborRepo.findAll()).thenReturn(List.of(shift));
        Map<String, Object> summary = service.summarizeLaborProductivity();
        assertThat(summary.get("totalShifts")).isEqualTo(1);
        assertThat(summary.get("avgUnitsPerHour")).isEqualTo(35.0);
    }

    @Test
    void rejectsZeroHoursWorked() {
        when(warehouseRepo.findById(1L)).thenReturn(Optional.of(new WarehouseEntity()));
        assertThatThrownBy(() -> service.logLaborShift(
                new LogLaborShiftRequest(1L, "staff@wms.demo", LocalDate.now(), "PICKING", BigDecimal.ZERO, 10, 0),
                "mgr@wms.demo"
        )).isInstanceOf(BadRequestException.class);
    }
}
