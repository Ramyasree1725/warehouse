package com.wms.service;

import com.wms.analytics.WarehouseSlottingOptimizer;
import com.wms.dto.EnterpriseDtos.CreatePutawayRequest;
import com.wms.dto.EnterpriseDtos.CreateWaveRequest;
import com.wms.dto.EnterpriseDtos.PickLineConfirmRequest;
import com.wms.entity.CatalogInventoryEntities.ProductEntity;
import com.wms.entity.IdentityEntities.WarehouseBinEntity;
import com.wms.entity.IdentityEntities.WarehouseEntity;
import com.wms.entity.OrderProcurementEntities.SalesOrderEntity;
import com.wms.entity.OrderProcurementEntities.SalesOrderItemEntity;
import com.wms.entity.WaveFulfillmentEntities.PickWaveEntity;
import com.wms.entity.WaveFulfillmentEntities.PickWaveLineEntity;
import com.wms.entity.WaveFulfillmentEntities.PutawayTaskEntity;
import com.wms.enums.PutawayStatus;
import com.wms.enums.SalesOrderStatus;
import com.wms.enums.WaveStatus;
import com.wms.exception.WmsExceptions.BadRequestException;
import com.wms.exception.WmsExceptions.ConflictException;
import com.wms.repository.EnterpriseWmsRepositories.PickWaveLineRepo;
import com.wms.repository.EnterpriseWmsRepositories.PickWaveRepo;
import com.wms.repository.EnterpriseWmsRepositories.PutawayTaskRepo;
import com.wms.repository.WmsRepositories.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WaveAndPutawayServiceTest {

    @Mock private PickWaveRepo waveRepo;
    @Mock private PickWaveLineRepo waveLineRepo;
    @Mock private PutawayTaskRepo putawayRepo;
    @Mock private SalesOrderRepo salesOrderRepo;
    @Mock private SalesOrderItemRepo salesItemRepo;
    @Mock private InventoryRepo inventoryRepo;
    @Mock private ProductRepo productRepo;
    @Mock private WarehouseRepo warehouseRepo;
    @Mock private BinRepo binRepo;
    @Mock private WmsCoreService coreService;

    private WaveAndPutawayService service;

    @BeforeEach
    void setUp() {
        service = new WaveAndPutawayService(
                waveRepo, waveLineRepo, putawayRepo, salesOrderRepo, salesItemRepo,
                inventoryRepo, productRepo, warehouseRepo, binRepo,
                new WarehouseSlottingOptimizer(), coreService
        );
    }

    @Test
    void createsReleasesAndCompletesPickWave() {
        when(warehouseRepo.findById(1L)).thenReturn(Optional.of(new WarehouseEntity()));

        SalesOrderEntity so = new SalesOrderEntity();
        ReflectionTestUtils.setField(so, "id", 10L);
        so.setOrderNumber("SO-10");
        so.setWarehouseId(1L);
        so.setStatus(SalesOrderStatus.CONFIRMED);
        when(salesOrderRepo.findById(10L)).thenReturn(Optional.of(so));

        SalesOrderItemEntity item = new SalesOrderItemEntity();
        item.setSalesOrderId(10L);
        item.setProductId(5L);
        item.setQuantity(12);
        when(salesItemRepo.findBySalesOrderId(10L)).thenReturn(List.of(item));

        ProductEntity prod = new ProductEntity();
        ReflectionTestUtils.setField(prod, "id", 5L);
        prod.setSku("WMS-SKU-0005");
        when(productRepo.findById(5L)).thenReturn(Optional.of(prod));
        when(inventoryRepo.findByWarehouseIdAndProductId(1L, 5L)).thenReturn(Optional.empty());
        when(waveRepo.save(any())).thenAnswer(a -> {
            PickWaveEntity w = a.getArgument(0);
            ReflectionTestUtils.setField(w, "id", 99L);
            return w;
        });

        PickWaveEntity wave = service.createWave(
                new CreateWaveRequest(1L, List.of(10L), "high", "staff@wms.demo"), "mgr@wms.demo");
        assertThat(wave.getTotalUnits()).isEqualTo(12);
        assertThat(wave.getPriorityLevel()).isEqualTo("HIGH");

        when(waveRepo.findById(99L)).thenReturn(Optional.of(wave));
        PickWaveEntity released = service.releaseWave(99L, "mgr@wms.demo");
        assertThat(released.getStatus()).isEqualTo(WaveStatus.RELEASED);

        PickWaveLineEntity line = new PickWaveLineEntity();
        ReflectionTestUtils.setField(line, "id", 501L);
        line.setWaveId(99L);
        line.setSku("WMS-SKU-0005");
        line.setRequestedQty(12);

        when(waveLineRepo.findById(501L)).thenReturn(Optional.of(line));
        when(waveLineRepo.findByWaveId(99L)).thenReturn(List.of(line));

        PickWaveEntity completed = service.confirmPickLine(99L, new PickLineConfirmRequest(501L, 12), "staff@wms.demo");
        assertThat(completed.getStatus()).isEqualTo(WaveStatus.COMPLETED);
        assertThat(completed.getPickedUnits()).isEqualTo(12);
    }

    @Test
    void rejectsOverPickingAndAutoSlotsPutaway() {
        PickWaveEntity wave = new PickWaveEntity();
        ReflectionTestUtils.setField(wave, "id", 3L);
        wave.setStatus(WaveStatus.RELEASED);
        when(waveRepo.findById(3L)).thenReturn(Optional.of(wave));

        PickWaveLineEntity line = new PickWaveLineEntity();
        ReflectionTestUtils.setField(line, "id", 4L);
        line.setWaveId(3L);
        line.setRequestedQty(5);
        when(waveLineRepo.findById(4L)).thenReturn(Optional.of(line));

        assertThatThrownBy(() -> service.confirmPickLine(3L, new PickLineConfirmRequest(4L, 8), "staff@wms.demo"))
                .isInstanceOf(BadRequestException.class);

        WarehouseEntity wh = new WarehouseEntity();
        ReflectionTestUtils.setField(wh, "id", 1L);
        when(warehouseRepo.findById(1L)).thenReturn(Optional.of(wh));
        when(productRepo.findById(2L)).thenReturn(Optional.of(new ProductEntity()));

        WarehouseBinEntity bin = new WarehouseBinEntity();
        ReflectionTestUtils.setField(bin, "id", 7L);
        bin.setWarehouse(wh);
        bin.setLocationCode("WH-HYD-Z1-B01");
        bin.setMaxCapacity(500);
        when(binRepo.findByWarehouseId(1L)).thenReturn(List.of(bin));
        when(inventoryRepo.findByWarehouseId(1L)).thenReturn(List.of());
        when(putawayRepo.save(any())).thenAnswer(a -> {
            PutawayTaskEntity t = a.getArgument(0);
            ReflectionTestUtils.setField(t, "id", 88L);
            return t;
        });

        PutawayTaskEntity task = service.createPutawayTask(
                new CreatePutawayRequest(1L, 2L, null, 40, "GRN-1", null), "staff@wms.demo");
        assertThat(task.getTargetBinCode()).isEqualTo("WH-HYD-Z1-B01");
        assertThat(task.getStatus()).isEqualTo(PutawayStatus.ASSIGNED);

        when(putawayRepo.findById(88L)).thenReturn(Optional.of(task));
        PutawayTaskEntity done = service.completePutawayTask(88L, "staff@wms.demo");
        assertThat(done.getStatus()).isEqualTo(PutawayStatus.COMPLETED);

        assertThatThrownBy(() -> service.completePutawayTask(88L, "staff@wms.demo"))
                .isInstanceOf(ConflictException.class);
    }
}
