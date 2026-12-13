package com.wms.service;

import com.wms.dto.EnterpriseDtos.*;
import com.wms.entity.YardAndDockEntities.*;
import com.wms.enums.DockAppointmentStatus;
import com.wms.exception.WmsExceptions.BadRequestException;
import com.wms.exception.WmsExceptions.ConflictException;
import com.wms.exception.WmsExceptions.ResourceNotFoundException;
import com.wms.repository.EnterpriseWmsRepositories.*;
import com.wms.repository.WmsRepositories.WarehouseRepo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Manages warehouse dock doors, conflict-checked inbound/outbound dock appointments,
 * and carrier dispatch manifests.
 */
@Service
public class YardDockService {

    private static final AtomicLong APPT_SEQ = new AtomicLong(4000);
    private static final AtomicLong MANIFEST_SEQ = new AtomicLong(5000);

    private final DockDoorRepo doorRepo;
    private final DockAppointmentRepo appointmentRepo;
    private final CarrierManifestRepo manifestRepo;
    private final WarehouseRepo warehouseRepo;
    private final WmsCoreService coreService;

    public YardDockService(
            DockDoorRepo doorRepo,
            DockAppointmentRepo appointmentRepo,
            CarrierManifestRepo manifestRepo,
            WarehouseRepo warehouseRepo,
            WmsCoreService coreService) {
        this.doorRepo = doorRepo;
        this.appointmentRepo = appointmentRepo;
        this.manifestRepo = manifestRepo;
        this.warehouseRepo = warehouseRepo;
        this.coreService = coreService;
    }

    public List<DockDoorEntity> listDoors() {
        return doorRepo.findAll();
    }

    @Transactional
    public DockDoorEntity createDoor(CreateDockDoorRequest req, String actor) {
        warehouseRepo.findById(req.warehouseId())
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found: " + req.warehouseId()));
        String code = req.doorCode().trim().toUpperCase();
        if (doorRepo.existsByDoorCode(code)) {
            throw new ConflictException("Duplicate dock door code: " + code);
        }

        DockDoorEntity door = new DockDoorEntity();
        door.setWarehouseId(req.warehouseId());
        door.setDoorCode(code);
        door.setDoorType(req.doorType() != null ? req.doorType().toUpperCase() : "BOTH");
        door.setSupportsReefer(Boolean.TRUE.equals(req.supportsReefer()));
        door.setActive(true);
        doorRepo.save(door);

        coreService.recordAudit(actor, "DOCK_DOOR_CREATED", "DockDoor", String.valueOf(door.getId()), code);
        return door;
    }

    public List<DockAppointmentEntity> listAppointments() {
        return appointmentRepo.findAllByOrderByWindowStartDesc();
    }

    @Transactional
    public DockAppointmentEntity scheduleAppointment(ScheduleDockAppointmentRequest req, String actor) {
        DockDoorEntity door = doorRepo.findById(req.dockDoorId())
                .orElseThrow(() -> new ResourceNotFoundException("Dock door not found: " + req.dockDoorId()));
        if (!Boolean.TRUE.equals(door.getActive())) {
            throw new ConflictException("Dock door is inactive: " + door.getDoorCode());
        }
        if (!req.windowEnd().isAfter(req.windowStart())) {
            throw new BadRequestException("Appointment windowEnd must be after windowStart");
        }

        String dir = req.direction().trim().toUpperCase();
        if (!"INBOUND".equals(dir) && !"OUTBOUND".equals(dir)) {
            throw new BadRequestException("Direction must be INBOUND or OUTBOUND");
        }
        if (!"BOTH".equalsIgnoreCase(door.getDoorType()) && !door.getDoorType().equalsIgnoreCase(dir)) {
            throw new ConflictException("Dock door " + door.getDoorCode() + " only supports " + door.getDoorType());
        }

        List<DockAppointmentEntity> overlaps = appointmentRepo
                .findByDockDoorIdAndStatusNotInAndWindowStartLessThanAndWindowEndGreaterThan(
                        door.getId(),
                        List.of(DockAppointmentStatus.CANCELLED, DockAppointmentStatus.NO_SHOW, DockAppointmentStatus.COMPLETED),
                        req.windowEnd(),
                        req.windowStart()
                );
        if (!overlaps.isEmpty()) {
            throw new ConflictException("Dock door " + door.getDoorCode() + " already booked for overlapping time slot");
        }

        DockAppointmentEntity appt = new DockAppointmentEntity();
        appt.setAppointmentCode("DOCK-" + APPT_SEQ.incrementAndGet());
        appt.setDockDoorId(door.getId());
        appt.setWarehouseId(door.getWarehouseId());
        appt.setDirection(dir);
        appt.setCarrierName(req.carrierName());
        appt.setTrailerNumber(req.trailerNumber());
        appt.setDriverName(req.driverName());
        appt.setReferenceNumber(req.referenceNumber());
        appt.setWindowStart(req.windowStart());
        appt.setWindowEnd(req.windowEnd());
        appt.setStatus(DockAppointmentStatus.SCHEDULED);
        appt.setCreatedBy(actor);
        appointmentRepo.save(appt);

        coreService.recordAudit(actor, "DOCK_APPOINTMENT_SCHEDULED", "DockAppointment",
                String.valueOf(appt.getId()), appt.getAppointmentCode() + " @ " + door.getDoorCode());
        return appt;
    }

    @Transactional
    public DockAppointmentEntity transitionAppointment(Long appointmentId, DockAppointmentStatus nextStatus, String actor) {
        DockAppointmentEntity appt = appointmentRepo.findById(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Dock appointment not found: " + appointmentId));

        if (appt.getStatus() == DockAppointmentStatus.COMPLETED || appt.getStatus() == DockAppointmentStatus.CANCELLED) {
            throw new ConflictException("Appointment already finalized: " + appt.getStatus());
        }

        appt.setStatus(nextStatus);
        if (nextStatus == DockAppointmentStatus.CHECKED_IN && appt.getCheckedInAt() == null) {
            appt.setCheckedInAt(LocalDateTime.now());
        } else if (nextStatus == DockAppointmentStatus.COMPLETED) {
            appt.setCompletedAt(LocalDateTime.now());
        }
        appointmentRepo.save(appt);

        coreService.recordAudit(actor, "DOCK_APPOINTMENT_UPDATED", "DockAppointment",
                String.valueOf(appointmentId), appt.getAppointmentCode() + " -> " + nextStatus);
        return appt;
    }

    public List<CarrierManifestEntity> listManifests() {
        return manifestRepo.findAllByOrderByCreatedAtDesc();
    }

    @Transactional
    public CarrierManifestEntity createManifest(CreateManifestRequest req, String actor) {
        warehouseRepo.findById(req.warehouseId())
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found: " + req.warehouseId()));

        CarrierManifestEntity manifest = new CarrierManifestEntity();
        manifest.setManifestNumber("MAN-" + MANIFEST_SEQ.incrementAndGet());
        manifest.setWarehouseId(req.warehouseId());
        manifest.setCarrierName(req.carrierName());
        manifest.setVehicleNumber(req.vehicleNumber());
        manifest.setShipmentCount(req.shipmentCount());
        manifest.setTotalWeightKg(req.totalWeightKg());
        manifest.setStatus("OPEN");
        manifestRepo.save(manifest);

        coreService.recordAudit(actor, "MANIFEST_CREATED", "CarrierManifest",
                String.valueOf(manifest.getId()), manifest.getManifestNumber());
        return manifest;
    }

    @Transactional
    public CarrierManifestEntity dispatchManifest(Long manifestId, String actor) {
        CarrierManifestEntity manifest = manifestRepo.findById(manifestId)
                .orElseThrow(() -> new ResourceNotFoundException("Carrier manifest not found: " + manifestId));
        if ("DISPATCHED".equalsIgnoreCase(manifest.getStatus())) {
            throw new ConflictException("Manifest already dispatched");
        }
        manifest.setStatus("DISPATCHED");
        manifest.setDispatchedBy(actor);
        manifest.setDispatchedAt(LocalDateTime.now());
        manifestRepo.save(manifest);

        coreService.recordAudit(actor, "MANIFEST_DISPATCHED", "CarrierManifest",
                String.valueOf(manifestId), manifest.getManifestNumber());
        return manifest;
    }
}
