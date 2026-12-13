package com.wms.service;

import com.wms.dto.EnterpriseDtos.*;
import com.wms.entity.CatalogInventoryEntities.InventoryEntity;
import com.wms.entity.CatalogInventoryEntities.ProductEntity;
import com.wms.entity.CycleCountEntities.CycleCountLineEntity;
import com.wms.entity.CycleCountEntities.CycleCountPlanEntity;
import com.wms.entity.IdentityEntities.WarehouseEntity;
import com.wms.enums.CycleCountStatus;
import com.wms.enums.MovementType;
import com.wms.exception.WmsExceptions.BadRequestException;
import com.wms.exception.WmsExceptions.ConflictException;
import com.wms.repository.EnterpriseWmsRepositories.CycleCountLineRepo;
import com.wms.repository.EnterpriseWmsRepositories.CycleCountPlanRepo;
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
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CycleCountServiceTest {

    @Mock private CycleCountPlanRepo planRepo;
    @Mock private CycleCountLineRepo lineRepo;
    @Mock private WarehouseRepo warehouseRepo;
    @Mock private InventoryRepo inventoryRepo;
    @Mock private WmsCoreService coreService;

    private CycleCountService service;

    @BeforeEach
    void setUp() {
        service = new CycleCountService(planRepo, lineRepo, warehouseRepo, inventoryRepo, coreService);
    }

    @Test
    void createsPlanAndCapturesLinesForWarehouseInventory() {
        WarehouseEntity wh = new WarehouseEntity();
        ReflectionTestUtils.setField(wh, "id", 1L);

        ProductEntity prod = new ProductEntity();
        ReflectionTestUtils.setField(prod, "id", 10L);
        prod.setSku("WMS-SKU-0010");
        prod.setPurchasePrice(new BigDecimal("120.00"));

        InventoryEntity inv = new InventoryEntity();
        inv.setWarehouse(wh);
        inv.setProduct(prod);
        inv.setQuantityOnHand(50);

        when(warehouseRepo.findById(1L)).thenReturn(Optional.of(wh));
        when(inventoryRepo.findByWarehouseId(1L)).thenReturn(List.of(inv));
        when(planRepo.save(any())).thenAnswer(a -> {
            CycleCountPlanEntity p = a.getArgument(0);
            ReflectionTestUtils.setField(p, "id", 5L);
            return p;
        });
        when(lineRepo.findByPlanId(5L)).thenReturn(List.of());

        CycleCountPlanSummary summary = service.createPlan(
                new CreateCycleCountRequest(1L, "Z-1", LocalDate.now(), "staff@wms.demo", true, null, "Weekly check"),
                "whmanager@wms.demo"
        );

        assertThat(summary.id()).isEqualTo(5L);
        assertThat(summary.status()).isEqualTo(CycleCountStatus.PLANNED);
        verify(lineRepo, times(1)).save(any(CycleCountLineEntity.class));
        verify(coreService).recordAudit(eq("whmanager@wms.demo"), eq("CYCLE_COUNT_CREATED"), eq("CycleCountPlan"), eq("5"), anyString());
    }

    @Test
    void rejectsEmptyInventoryWhenCreatingPlan() {
        when(warehouseRepo.findById(1L)).thenReturn(Optional.of(new WarehouseEntity()));
        when(inventoryRepo.findByWarehouseId(1L)).thenReturn(List.of());

        assertThatThrownBy(() -> service.createPlan(
                new CreateCycleCountRequest(1L, "Z-1", null, null, true, null, null),
                "admin@wms.demo"
        )).isInstanceOf(BadRequestException.class);
    }

    @Test
    void submitsCountsAndReconcilesNonZeroVarianceAtomically() {
        CycleCountPlanEntity plan = new CycleCountPlanEntity();
        ReflectionTestUtils.setField(plan, "id", 7L);
        plan.setPlanCode("CC-700");
        plan.setWarehouseId(1L);
        plan.setStatus(CycleCountStatus.PLANNED);

        CycleCountLineEntity line = new CycleCountLineEntity();
        ReflectionTestUtils.setField(line, "id", 77L);
        line.setPlanId(7L);
        line.setProductId(3L);
        line.setSku("SKU-3");
        line.setExpectedQty(40);
        line.setUnitCost(new BigDecimal("100.00"));

        when(planRepo.findById(7L)).thenReturn(Optional.of(plan));
        when(lineRepo.findByPlanId(7L)).thenReturn(List.of(line));

        CycleCountPlanSummary submitted = service.submitCounts(
                7L,
                new SubmitCycleCountRequest(List.of(new CycleCountLineInput(77L, 35, "Shrinkage"))),
                "staff@wms.demo"
        );

        assertThat(submitted.status()).isEqualTo(CycleCountStatus.PENDING_APPROVAL);
        assertThat(submitted.totalVarianceUnits()).isEqualTo(-5);
        assertThat(submitted.totalVarianceValue()).isEqualByComparingTo("-500.00");

        CycleCountPlanSummary reconciled = service.approveAndReconcile(7L, "whmanager@wms.demo");
        assertThat(reconciled.status()).isEqualTo(CycleCountStatus.RECONCILED);

        verify(coreService).adjustStock(
                eq(1L), eq(3L), eq(-5), eq(MovementType.ADJUSTMENT),
                eq("CC-700"), isNull(), isNull(), contains("SKU-3"), eq("whmanager@wms.demo")
        );
    }

    @Test
    void preventsReconcilingAlreadyReconciledPlan() {
        CycleCountPlanEntity plan = new CycleCountPlanEntity();
        ReflectionTestUtils.setField(plan, "id", 9L);
        plan.setStatus(CycleCountStatus.RECONCILED);
        when(planRepo.findById(9L)).thenReturn(Optional.of(plan));

        assertThatThrownBy(() -> service.approveAndReconcile(9L, "admin@wms.demo"))
                .isInstanceOf(ConflictException.class);
    }
}
