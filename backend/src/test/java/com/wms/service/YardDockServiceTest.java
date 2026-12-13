package com.wms.service;

import com.wms.dto.EnterpriseDtos.CreateDockDoorRequest;
import com.wms.dto.EnterpriseDtos.CreateManifestRequest;
import com.wms.dto.EnterpriseDtos.ScheduleDockAppointmentRequest;
import com.wms.entity.IdentityEntities.WarehouseEntity;
import com.wms.entity.YardAndDockEntities.CarrierManifestEntity;
import com.wms.entity.YardAndDockEntities.DockAppointmentEntity;
import com.wms.entity.YardAndDockEntities.DockDoorEntity;
import com.wms.enums.DockAppointmentStatus;
import com.wms.exception.WmsExceptions.BadRequestException;
import com.wms.exception.WmsExceptions.ConflictException;
import com.wms.repository.EnterpriseWmsRepositories.CarrierManifestRepo;
import com.wms.repository.EnterpriseWmsRepositories.DockAppointmentRepo;
import com.wms.repository.EnterpriseWmsRepositories.DockDoorRepo;
import com.wms.repository.WmsRepositories.WarehouseRepo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class YardDockServiceTest {

    @Mock private DockDoorRepo doorRepo;
    @Mock private DockAppointmentRepo appointmentRepo;
    @Mock private CarrierManifestRepo manifestRepo;
    @Mock private WarehouseRepo warehouseRepo;
    @Mock private WmsCoreService coreService;

    private YardDockService service;

    @BeforeEach
    void setUp() {
        service = new YardDockService(doorRepo, appointmentRepo, manifestRepo, warehouseRepo, coreService);
    }

    @Test
    void rejectsDuplicateDockDoorCode() {
        when(warehouseRepo.findById(1L)).thenReturn(Optional.of(new WarehouseEntity()));
        when(doorRepo.existsByDoorCode("DOCK-1")).thenReturn(true);

        assertThatThrownBy(() -> service.createDoor(
                new CreateDockDoorRequest(1L, "dock-1", "BOTH", false), "mgr@wms.demo"))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void rejectsOverlappingOrInvalidDockAppointments() {
        DockDoorEntity door = new DockDoorEntity();
        ReflectionTestUtils.setField(door, "id", 3L);
        door.setWarehouseId(1L);
        door.setDoorCode("DOCK-3");
        door.setDoorType("INBOUND");
        door.setActive(true);

        when(doorRepo.findById(3L)).thenReturn(Optional.of(door));

        LocalDateTime start = LocalDateTime.of(2026, 12, 20, 10, 0);
        LocalDateTime end = LocalDateTime.of(2026, 12, 20, 12, 0);

        // End before start -> 400
        assertThatThrownBy(() -> service.scheduleAppointment(
                new ScheduleDockAppointmentRequest(3L, "INBOUND", "DHL", "TRL-1", "Driver", "PO-1", end, start),
                "mgr@wms.demo"
        )).isInstanceOf(BadRequestException.class);

        // Wrong direction for INBOUND-only door -> 409
        assertThatThrownBy(() -> service.scheduleAppointment(
                new ScheduleDockAppointmentRequest(3L, "OUTBOUND", "DHL", "TRL-1", "Driver", "SO-1", start, end),
                "mgr@wms.demo"
        )).isInstanceOf(ConflictException.class);

        // Overlapping booking -> 409
        when(appointmentRepo.findByDockDoorIdAndStatusNotInAndWindowStartLessThanAndWindowEndGreaterThan(
                eq(3L), anyList(), eq(end), eq(start)))
                .thenReturn(List.of(new DockAppointmentEntity()));

        assertThatThrownBy(() -> service.scheduleAppointment(
                new ScheduleDockAppointmentRequest(3L, "INBOUND", "DHL", "TRL-1", "Driver", "PO-1", start, end),
                "mgr@wms.demo"
        )).isInstanceOf(ConflictException.class);
    }

    @Test
    void transitionsAppointmentAndDispatchesManifest() {
        DockAppointmentEntity appt = new DockAppointmentEntity();
        ReflectionTestUtils.setField(appt, "id", 11L);
        appt.setAppointmentCode("DOCK-4001");
        appt.setStatus(DockAppointmentStatus.SCHEDULED);

        when(appointmentRepo.findById(11L)).thenReturn(Optional.of(appt));
        DockAppointmentEntity checkedIn = service.transitionAppointment(11L, DockAppointmentStatus.CHECKED_IN, "staff@wms.demo");
        assertThat(checkedIn.getStatus()).isEqualTo(DockAppointmentStatus.CHECKED_IN);
        assertThat(checkedIn.getCheckedInAt()).isNotNull();

        when(warehouseRepo.findById(1L)).thenReturn(Optional.of(new WarehouseEntity()));
        when(manifestRepo.save(any())).thenAnswer(a -> {
            CarrierManifestEntity m = a.getArgument(0);
            ReflectionTestUtils.setField(m, "id", 21L);
            return m;
        });

        CarrierManifestEntity man = service.createManifest(
                new CreateManifestRequest(1L, "BlueDart", "TS09AB1111", 5, new BigDecimal("180.00")),
                "staff@wms.demo"
        );
        assertThat(man.getStatus()).isEqualTo("OPEN");

        when(manifestRepo.findById(21L)).thenReturn(Optional.of(man));
        CarrierManifestEntity dispatched = service.dispatchManifest(21L, "staff@wms.demo");
        assertThat(dispatched.getStatus()).isEqualTo("DISPATCHED");
        assertThat(dispatched.getDispatchedAt()).isNotNull();
    }
}
