package com.wms.service;

import com.wms.dto.ExtendedEnterpriseDtos.AllocateSerialRequest;
import com.wms.dto.ExtendedEnterpriseDtos.IssueRecallRequest;
import com.wms.dto.ExtendedEnterpriseDtos.RegisterLotRequest;
import com.wms.entity.BatchLotAndSerialEntities.LotTraceabilityEntity;
import com.wms.entity.BatchLotAndSerialEntities.RecallNoticeEntity;
import com.wms.entity.BatchLotAndSerialEntities.SerialNumberUnitEntity;
import com.wms.entity.CatalogInventoryEntities.ProductEntity;
import com.wms.entity.IdentityEntities.WarehouseEntity;
import com.wms.exception.WmsExceptions.ConflictException;
import com.wms.repository.ExtendedWmsRepositories.LotTraceabilityRepo;
import com.wms.repository.ExtendedWmsRepositories.RecallNoticeRepo;
import com.wms.repository.ExtendedWmsRepositories.SerialNumberUnitRepo;
import com.wms.repository.WmsRepositories.ProductRepo;
import com.wms.repository.WmsRepositories.WarehouseRepo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LotTraceabilityServiceTest {

    @Mock private LotTraceabilityRepo lotRepo;
    @Mock private SerialNumberUnitRepo serialRepo;
    @Mock private RecallNoticeRepo recallRepo;
    @Mock private WarehouseRepo warehouseRepo;
    @Mock private ProductRepo productRepo;
    @Mock private WmsCoreService coreService;

    private LotTraceabilityService service;

    @BeforeEach
    void setUp() {
        service = new LotTraceabilityService(lotRepo, serialRepo, recallRepo, warehouseRepo, productRepo, coreService);
    }

    @Test
    void registersLotWithSerialUnitsAndRejectsDuplicates() {
        when(warehouseRepo.findById(1L)).thenReturn(Optional.of(new WarehouseEntity()));
        when(productRepo.findById(2L)).thenReturn(Optional.of(new ProductEntity()));
        when(lotRepo.findByLotNumber("LOT-99")).thenReturn(Optional.empty());
        when(serialRepo.findBySerialNumber("SN-1")).thenReturn(Optional.empty());
        when(lotRepo.save(any())).thenAnswer(a -> {
            LotTraceabilityEntity l = a.getArgument(0);
            ReflectionTestUtils.setField(l, "id", 30L);
            return l;
        });

        LotTraceabilityEntity lot = service.registerLot(
                new RegisterLotRequest("lot-99", 1L, 2L, 1L, LocalDate.now(), LocalDate.now().plusYears(1), 5, List.of("sn-1")),
                "staff@wms.demo"
        );
        assertThat(lot.getLotNumber()).isEqualTo("LOT-99");
        verify(serialRepo, times(1)).save(any(SerialNumberUnitEntity.class));

        when(lotRepo.findByLotNumber("LOT-99")).thenReturn(Optional.of(lot));
        assertThatThrownBy(() -> service.registerLot(
                new RegisterLotRequest("LOT-99", 1L, 2L, 1L, null, null, 1, List.of()),
                "staff@wms.demo"
        )).isInstanceOf(ConflictException.class);
    }

    @Test
    void allocatesSerialAndPropagatesRecallToAllUnits() {
        LotTraceabilityEntity lot = new LotTraceabilityEntity();
        ReflectionTestUtils.setField(lot, "id", 10L);
        lot.setLotNumber("LOT-50");
        lot.setProductId(2L);
        lot.setReceivedQty(2);
        lot.setRemainingQty(2);

        SerialNumberUnitEntity unit = new SerialNumberUnitEntity();
        ReflectionTestUtils.setField(unit, "id", 101L);
        unit.setSerialNumber("SN-50-A");
        unit.setLotNumber("LOT-50");
        unit.setState("IN_STOCK");

        when(serialRepo.findBySerialNumber("SN-50-A")).thenReturn(Optional.of(unit));
        when(lotRepo.findByLotNumber("LOT-50")).thenReturn(Optional.of(lot));

        SerialNumberUnitEntity allocated = service.allocateSerialToOrder(new AllocateSerialRequest("sn-50-a", 500L), "staff@wms.demo");
        assertThat(allocated.getState()).isEqualTo("ALLOCATED");
        assertThat(allocated.getAssignedOrderId()).isEqualTo(500L);
        assertThat(lot.getRemainingQty()).isEqualTo(1);

        when(serialRepo.findByLotNumber("LOT-50")).thenReturn(List.of(unit));
        when(recallRepo.save(any())).thenAnswer(a -> {
            RecallNoticeEntity r = a.getArgument(0);
            ReflectionTestUtils.setField(r, "id", 77L);
            return r;
        });

        RecallNoticeEntity recall = service.issueRecall(new IssueRecallRequest("lot-50", "critical", "Supplier defect"), "mgr@wms.demo");
        assertThat(recall.getSeverity()).isEqualTo("CRITICAL");
        assertThat(lot.getStatus()).isEqualTo("RECALLED");
        assertThat(unit.getState()).isEqualTo("RECALLED");
    }
}
