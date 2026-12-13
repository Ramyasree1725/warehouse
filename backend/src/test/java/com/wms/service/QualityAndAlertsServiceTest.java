package com.wms.service;

import com.wms.analytics.SupplyChainKpiCalculator;
import com.wms.dto.EnterpriseDtos.CreateQualityHoldRequest;
import com.wms.dto.EnterpriseDtos.ResolveQualityHoldRequest;
import com.wms.dto.EnterpriseDtos.UpsertReorderPolicyRequest;
import com.wms.entity.CatalogInventoryEntities.InventoryEntity;
import com.wms.entity.CatalogInventoryEntities.ProductEntity;
import com.wms.entity.IdentityEntities.WarehouseEntity;
import com.wms.entity.PlanningAndQualityEntities.OperationalAlertEntity;
import com.wms.entity.PlanningAndQualityEntities.QualityHoldEntity;
import com.wms.entity.PlanningAndQualityEntities.ReorderPolicyEntity;
import com.wms.enums.MovementType;
import com.wms.enums.QualityHoldStatus;
import com.wms.exception.WmsExceptions.BadRequestException;
import com.wms.exception.WmsExceptions.ConflictException;
import com.wms.repository.EnterpriseWmsRepositories.*;
import com.wms.repository.WmsRepositories.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class QualityAndAlertsServiceTest {

    @Mock private QualityHoldRepo holdRepo;
    @Mock private ReorderPolicyRepo policyRepo;
    @Mock private OperationalAlertRepo alertRepo;
    @Mock private SupplierScorecardRepo scorecardRepo;
    @Mock private InventoryRepo inventoryRepo;
    @Mock private WarehouseRepo warehouseRepo;
    @Mock private ProductRepo productRepo;
    @Mock private SupplierRepo supplierRepo;
    @Mock private PoRepo poRepo;
    @Mock private GrnItemRepo grnItemRepo;
    @Mock private WmsCoreService coreService;

    private QualityAndAlertsService service;

    @BeforeEach
    void setUp() {
        service = new QualityAndAlertsService(
                holdRepo, policyRepo, alertRepo, scorecardRepo, inventoryRepo, warehouseRepo,
                productRepo, supplierRepo, poRepo, grnItemRepo, new SupplyChainKpiCalculator(), coreService
        );
    }

    @Test
    void createsQualityHoldReservesAtpAndScrapsInventory() {
        InventoryEntity inv = new InventoryEntity();
        inv.setQuantityOnHand(50);
        inv.setQuantityReserved(10);

        when(inventoryRepo.findByWarehouseIdAndProductId(1L, 2L)).thenReturn(Optional.of(inv));
        when(holdRepo.save(any())).thenAnswer(a -> {
            QualityHoldEntity h = a.getArgument(0);
            ReflectionTestUtils.setField(h, "id", 15L);
            return h;
        });

        QualityHoldEntity hold = service.createQualityHold(
                new CreateQualityHoldRequest(1L, 2L, "B-10", 15, "Damaged cartons"), "staff@wms.demo");
        assertThat(inv.getQuantityReserved()).isEqualTo(25);
        assertThat(hold.getStatus()).isEqualTo(QualityHoldStatus.QUARANTINED);

        when(holdRepo.findById(15L)).thenReturn(Optional.of(hold));
        QualityHoldEntity scrapped = service.resolveQualityHold(
                15L, new ResolveQualityHoldRequest(QualityHoldStatus.SCRAPPED, "Failed inspection"), "inv@wms.demo");
        assertThat(scrapped.getStatus()).isEqualTo(QualityHoldStatus.SCRAPPED);
        assertThat(inv.getQuantityReserved()).isEqualTo(10);

        verify(coreService).adjustStock(
                eq(1L), eq(2L), eq(-15), eq(MovementType.RETURN_DAMAGED),
                eq(hold.getHoldCode()), isNull(), eq("B-10"), contains("QA scrapped"), eq("inv@wms.demo")
        );
    }

    @Test
    void rejectsHoldExceedingAtpAndValidatesReorderMax() {
        InventoryEntity inv = new InventoryEntity();
        inv.setQuantityOnHand(10);
        inv.setQuantityReserved(8); // ATP = 2
        when(inventoryRepo.findByWarehouseIdAndProductId(1L, 2L)).thenReturn(Optional.of(inv));

        assertThatThrownBy(() -> service.createQualityHold(
                new CreateQualityHoldRequest(1L, 2L, null, 5, "Check"), "staff@wms.demo"))
                .isInstanceOf(ConflictException.class);

        when(warehouseRepo.findById(1L)).thenReturn(Optional.of(new WarehouseEntity()));
        when(productRepo.findById(2L)).thenReturn(Optional.of(new ProductEntity()));

        assertThatThrownBy(() -> service.upsertReorderPolicy(
                new UpsertReorderPolicyRequest(1L, 2L, 10, 50, 40, 5, BigDecimal.ONE, null, false), "inv@wms.demo"))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void scansInventoryAndGeneratesLowStockAndExpiryAlerts() {
        WarehouseEntity wh = new WarehouseEntity();
        ReflectionTestUtils.setField(wh, "id", 1L);
        wh.setCode("WH-HYD");

        ProductEntity prod = new ProductEntity();
        ReflectionTestUtils.setField(prod, "id", 3L);
        prod.setSku("WMS-SKU-0003");
        prod.setReorderLevel(20);

        InventoryEntity inv = new InventoryEntity();
        inv.setWarehouse(wh);
        inv.setProduct(prod);
        inv.setQuantityOnHand(5);
        inv.setQuantityReserved(0);
        inv.setBatchNumber("B-EXP");
        inv.setExpiryDate(LocalDate.now().plusDays(10));

        when(inventoryRepo.findAll()).thenReturn(List.of(inv));
        when(alertRepo.findByAlertCode(anyString())).thenReturn(Optional.empty());
        when(alertRepo.save(any())).thenAnswer(a -> a.getArgument(0));

        List<OperationalAlertEntity> generated = service.scanAndGenerateAlerts("admin@wms.demo");
        assertThat(generated).hasSize(2);
    }
}
