package com.wms.service;

import com.wms.dto.CrossDockDtos.*;
import com.wms.dto.SlottingDtos.*;
import com.wms.entity.CatalogInventoryEntities.ProductEntity;
import com.wms.entity.CrossDockEntities.*;
import com.wms.entity.IdentityEntities.WarehouseEntity;
import com.wms.entity.SlottingEntities.*;
import com.wms.enums.CrossDockEnums.*;
import com.wms.enums.SlottingEnums.*;
import com.wms.exception.WmsExceptions.BadRequestException;
import com.wms.exception.WmsExceptions.ConflictException;
import com.wms.repository.CrossDockRepositories.*;
import com.wms.repository.SlottingRepositories.*;
import com.wms.repository.WmsRepositories.ProductRepo;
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
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CrossDockAndSlottingServiceTest {

    @Mock private StagingLaneRepo laneRepo;
    @Mock private CrossDockOrderRepo orderRepo;
    @Mock private CrossDockLineRepo lineRepo;
    @Mock private CrossDockTransferTaskRepo taskRepo;
    @Mock private BinDimensionSpecRepo binSpecRepo;
    @Mock private SlottingProfileRepo profileRepo;
    @Mock private SlottingRecommendationRepo recommendationRepo;
    @Mock private VelocitySnapshotRepo snapshotRepo;
    @Mock private WarehouseRepo warehouseRepo;
    @Mock private ProductRepo productRepo;
    @Mock private WmsCoreService coreService;

    private CrossDockService crossDockService;
    private SlottingOptimizationService slottingService;

    private WarehouseEntity warehouse;
    private ProductEntity fastProduct;
    private ProductEntity slowProduct;

    @BeforeEach
    void setUp() {
        crossDockService = new CrossDockService(
                laneRepo, orderRepo, lineRepo, taskRepo, warehouseRepo, productRepo, coreService);
        slottingService = new SlottingOptimizationService(
                binSpecRepo, profileRepo, recommendationRepo, snapshotRepo, warehouseRepo, productRepo, coreService);

        warehouse = new WarehouseEntity();
        ReflectionTestUtils.setField(warehouse, "id", 1L);
        warehouse.setCode("WH-HYD-01");
        warehouse.setName("Hyderabad Mega DC");

        fastProduct = new ProductEntity();
        ReflectionTestUtils.setField(fastProduct, "id", 10L);
        fastProduct.setSku("SKU-FAST-100");
        fastProduct.setName("High Velocity Scanner");

        slowProduct = new ProductEntity();
        ReflectionTestUtils.setField(slowProduct, "id", 11L);
        slowProduct.setSku("SKU-SLOW-200");
        slowProduct.setName("Seasonal Spare Battery");
    }

    @Test
    void createStagingLane_normalizesCodesAndPersists() {
        when(warehouseRepo.findById(1L)).thenReturn(Optional.of(warehouse));
        when(laneRepo.existsByLaneCode("CD-LANE-A1")).thenReturn(false);
        when(laneRepo.save(any(StagingLaneEntity.class))).thenAnswer(inv -> {
            StagingLaneEntity entity = inv.getArgument(0);
            ReflectionTestUtils.setField(entity, "id", 5L);
            return entity;
        });

        StagingLaneEntity saved = crossDockService.createStagingLane(
                new CreateStagingLaneRequest(
                        1L, " cd-lane-a1 ", "z1", StagingLaneType.FLOW_THROUGH_DIRECT,
                        20, BigDecimal.valueOf(15000), true, "d-in-1", "d-out-2"
                ),
                "manager@wms.demo"
        );

        assertEquals("CD-LANE-A1", saved.getLaneCode());
        assertEquals("Z1", saved.getZoneCode());
        assertEquals("D-IN-1", saved.getLinkedInboundDoor());
        assertEquals("D-OUT-2", saved.getLinkedOutboundDoor());
        assertTrue(saved.getSupportsColdChain());
        verify(coreService).recordAudit(eq("manager@wms.demo"), eq("CD_LANE_CREATED"), anyString(), anyString(), eq("CD-LANE-A1"));
    }

    @Test
    void createStagingLane_rejectsDuplicateLaneCode() {
        when(warehouseRepo.findById(1L)).thenReturn(Optional.of(warehouse));
        when(laneRepo.existsByLaneCode("CD-DUP")).thenReturn(true);

        assertThrows(ConflictException.class, () -> crossDockService.createStagingLane(
                new CreateStagingLaneRequest(
                        1L, "CD-DUP", "Z1", StagingLaneType.INBOUND_BREAKDOWN,
                        10, BigDecimal.valueOf(8000), false, null, null
                ),
                "manager@wms.demo"
        ));
    }

    @Test
    void updateLaneStatus_blocksAvailableWhenPalletsOccupied() {
        StagingLaneEntity lane = new StagingLaneEntity();
        ReflectionTestUtils.setField(lane, "id", 9L);
        lane.setLaneCode("CD-L9");
        lane.setOccupiedPallets(4);
        when(laneRepo.findById(9L)).thenReturn(Optional.of(lane));

        assertThrows(ConflictException.class, () -> crossDockService.updateLaneStatus(
                9L, new UpdateLaneStatusRequest(StagingLaneStatus.AVAILABLE), "staff@wms.demo"));
    }

    @Test
    void crossDockOrderLifecycle_assignsLaneScansLoadsAndDispatches() {
        when(warehouseRepo.findById(1L)).thenReturn(Optional.of(warehouse));
        when(productRepo.findById(10L)).thenReturn(Optional.of(fastProduct));

        AtomicLong orderIdSeq = new AtomicLong(100);
        when(orderRepo.save(any(CrossDockOrderEntity.class))).thenAnswer(inv -> {
            CrossDockOrderEntity o = inv.getArgument(0);
            if (o.getId() == null) ReflectionTestUtils.setField(o, "id", orderIdSeq.incrementAndGet());
            return o;
        });
        AtomicLong lineIdSeq = new AtomicLong(200);
        when(lineRepo.save(any(CrossDockLineEntity.class))).thenAnswer(inv -> {
            CrossDockLineEntity l = inv.getArgument(0);
            if (l.getId() == null) ReflectionTestUtils.setField(l, "id", lineIdSeq.incrementAndGet());
            return l;
        });

        LocalDateTime arr = LocalDateTime.now().plusHours(1);
        LocalDateTime dep = arr.plusHours(3);
        CrossDockOrderDetailResponse created = crossDockService.createOrder(
                new CreateCrossDockOrderRequest(
                        1L, "asn-900", "load-900", "d1", "d2", "BlueDart",
                        CrossDockPriority.EXPEDITED, arr, dep, "Priority retail",
                        List.of(new CrossDockLineInput(10L, 40, 2, BigDecimal.valueOf(3.0), "CUST-1", "LOT-A"))
                ),
                "whmanager@wms.demo"
        );

        assertEquals(2, created.totalPallets());
        assertEquals(0, BigDecimal.valueOf(120.0).compareTo(created.totalWeightKg()));
        assertEquals(CrossDockOrderStatus.PLANNED, created.status());

        CrossDockOrderEntity persistedOrder = new CrossDockOrderEntity();
        ReflectionTestUtils.setField(persistedOrder, "id", created.id());
        persistedOrder.setOrderCode(created.orderCode());
        persistedOrder.setWarehouseId(1L);
        persistedOrder.setPriority(CrossDockPriority.EXPEDITED);
        persistedOrder.setStatus(CrossDockOrderStatus.PLANNED);
        persistedOrder.setTotalPallets(2);
        persistedOrder.setTotalWeightKg(BigDecimal.valueOf(120));
        persistedOrder.setInboundDoorCode("D1");
        persistedOrder.setOutboundDoorCode("D2");
        persistedOrder.setTargetDispatchAt(dep);

        CrossDockLineEntity persistedLine = new CrossDockLineEntity();
        ReflectionTestUtils.setField(persistedLine, "id", 201L);
        persistedLine.setCrossDockOrderId(created.id());
        persistedLine.setProductId(10L);
        persistedLine.setSku("SKU-FAST-100");
        persistedLine.setExpectedQty(40);

        StagingLaneEntity lane = new StagingLaneEntity();
        ReflectionTestUtils.setField(lane, "id", 55L);
        lane.setWarehouseId(1L);
        lane.setLaneCode("CD-STG-55");
        lane.setMaxPalletCapacity(10);
        lane.setMaxWeightKg(BigDecimal.valueOf(10000));
        lane.setSupportsColdChain(false);

        when(orderRepo.findById(created.id())).thenReturn(Optional.of(persistedOrder));
        when(laneRepo.findById(55L)).thenReturn(Optional.of(lane));
        when(lineRepo.findById(201L)).thenReturn(Optional.of(persistedLine));
        when(lineRepo.findByCrossDockOrderId(created.id())).thenReturn(List.of(persistedLine));
        when(taskRepo.findByCrossDockOrderIdOrderByCreatedAtAsc(created.id())).thenReturn(List.of());

        CrossDockOrderDetailResponse assigned = crossDockService.assignStagingLane(
                created.id(), new AssignStagingLaneRequest(55L), "staff@wms.demo");
        assertEquals(CrossDockOrderStatus.STAGING_ASSIGNED, assigned.status());
        assertEquals(2, lane.getOccupiedPallets());

        CrossDockOrderDetailResponse scanned = crossDockService.recordInboundScan(
                created.id(), new ReceiveLineScanRequest(201L, 40, 0, "LPN-100", "op@wms.demo"), "op@wms.demo");
        assertEquals(CrossDockOrderStatus.ALLOCATED, scanned.status());
        verify(taskRepo).save(any(CrossDockTransferTaskEntity.class));

        CrossDockOrderDetailResponse loaded = crossDockService.loadOutboundLine(
                created.id(), new LoadOutboundLineRequest(201L, 40), "op@wms.demo");
        assertEquals(CrossDockOrderStatus.LOADING_OUTBOUND, loaded.status());
        assertEquals(100.0, loaded.fulfillmentPercent());

        CrossDockOrderDetailResponse dispatched = crossDockService.dispatchOrder(created.id(), "op@wms.demo");
        assertEquals(CrossDockOrderStatus.DISPATCHED, dispatched.status());
        assertEquals(0, lane.getOccupiedPallets());
        assertEquals(StagingLaneStatus.AVAILABLE, lane.getStatus());
    }

    @Test
    void assignStagingLane_enforcesColdChainForPerishableOrders() {
        CrossDockOrderEntity order = new CrossDockOrderEntity();
        ReflectionTestUtils.setField(order, "id", 77L);
        order.setWarehouseId(1L);
        order.setPriority(CrossDockPriority.PERISHABLE_PRIORITY);
        order.setStatus(CrossDockOrderStatus.PLANNED);
        order.setTotalPallets(2);
        order.setTotalWeightKg(BigDecimal.valueOf(500));

        StagingLaneEntity dryLane = new StagingLaneEntity();
        ReflectionTestUtils.setField(dryLane, "id", 88L);
        dryLane.setWarehouseId(1L);
        dryLane.setLaneCode("DRY-LANE");
        dryLane.setMaxPalletCapacity(20);
        dryLane.setMaxWeightKg(BigDecimal.valueOf(20000));
        dryLane.setSupportsColdChain(false);

        when(orderRepo.findById(77L)).thenReturn(Optional.of(order));
        when(laneRepo.findById(88L)).thenReturn(Optional.of(dryLane));

        assertThrows(ConflictException.class, () -> crossDockService.assignStagingLane(
                77L, new AssignStagingLaneRequest(88L), "staff@wms.demo"));
    }

    @Test
    void createOrder_rejectsDispatchBeforeArrival() {
        when(warehouseRepo.findById(1L)).thenReturn(Optional.of(warehouse));
        LocalDateTime now = LocalDateTime.now();

        assertThrows(BadRequestException.class, () -> crossDockService.createOrder(
                new CreateCrossDockOrderRequest(
                        1L, "ASN-1", "OUT-1", null, null, null,
                        CrossDockPriority.STANDARD, now.plusHours(4), now.plusHours(1), null,
                        List.of(new CrossDockLineInput(10L, 5, 1, BigDecimal.ONE, null, null))
                ),
                "manager@wms.demo"
        ));
    }

    @Test
    void slottingOptimization_generatesAndAppliesGoldenZoneRecommendation() {
        when(warehouseRepo.findById(1L)).thenReturn(Optional.of(warehouse));

        BinDimensionSpecEntity farHighBay = new BinDimensionSpecEntity();
        ReflectionTestUtils.setField(farHighBay, "id", 1L);
        farHighBay.setWarehouseId(1L);
        farHighBay.setBinCode("R-09-HB-14");
        farHighBay.setZoneCode("RESERVE");
        farHighBay.setErgonomicTier(ErgonomicTier.HIGH_BAY_RESERVE);
        farHighBay.setDistanceFromPackMeters(BigDecimal.valueOf(75));
        farHighBay.setLengthCm(BigDecimal.valueOf(120));
        farHighBay.setWidthCm(BigDecimal.valueOf(100));
        farHighBay.setHeightCm(BigDecimal.valueOf(140));
        farHighBay.setMaxWeightKg(BigDecimal.valueOf(800));
        farHighBay.setOccupiedVolumePct(BigDecimal.valueOf(20));

        BinDimensionSpecEntity nearGolden = new BinDimensionSpecEntity();
        ReflectionTestUtils.setField(nearGolden, "id", 2L);
        nearGolden.setWarehouseId(1L);
        nearGolden.setBinCode("A-01-GZ-01");
        nearGolden.setZoneCode("PICK-FAST");
        nearGolden.setErgonomicTier(ErgonomicTier.GOLDEN_ZONE_WAIST);
        nearGolden.setDistanceFromPackMeters(BigDecimal.valueOf(6));
        nearGolden.setLengthCm(BigDecimal.valueOf(120));
        nearGolden.setWidthCm(BigDecimal.valueOf(100));
        nearGolden.setHeightCm(BigDecimal.valueOf(140));
        nearGolden.setMaxWeightKg(BigDecimal.valueOf(800));
        nearGolden.setOccupiedVolumePct(BigDecimal.valueOf(10));

        SlottingProfileEntity fastProfile = new SlottingProfileEntity();
        ReflectionTestUtils.setField(fastProfile, "id", 31L);
        fastProfile.setWarehouseId(1L);
        fastProfile.setProductId(10L);
        fastProfile.setSku("SKU-FAST-100");
        fastProfile.setCurrentBinCode("R-09-HB-14");
        fastProfile.setDailyPickHits(BigDecimal.valueOf(60));
        fastProfile.setAvgUnitsPerPick(BigDecimal.valueOf(2));
        fastProfile.setUnitWeightKg(BigDecimal.valueOf(1.5));
        fastProfile.setUnitVolumeCm3(BigDecimal.valueOf(2000));
        fastProfile.setXyzClass(XyzVariabilityClass.X_UNIFORM_DEMAND);

        SlottingProfileEntity slowProfile = new SlottingProfileEntity();
        ReflectionTestUtils.setField(slowProfile, "id", 32L);
        slowProfile.setWarehouseId(1L);
        slowProfile.setProductId(11L);
        slowProfile.setSku("SKU-SLOW-200");
        slowProfile.setCurrentBinCode("A-01-GZ-01");
        slowProfile.setDailyPickHits(BigDecimal.valueOf(5));
        slowProfile.setAvgUnitsPerPick(BigDecimal.valueOf(1));
        slowProfile.setUnitWeightKg(BigDecimal.valueOf(1.0));
        slowProfile.setUnitVolumeCm3(BigDecimal.valueOf(1500));
        slowProfile.setXyzClass(XyzVariabilityClass.Z_ERRATIC_SPIKE);

        when(profileRepo.findByWarehouseIdOrderByDailyPickHitsDesc(1L)).thenReturn(List.of(fastProfile, slowProfile));
        when(binSpecRepo.findByWarehouseIdOrderByDistanceFromPackMetersAsc(1L)).thenReturn(List.of(nearGolden, farHighBay));
        when(recommendationRepo.save(any(SlottingRecommendationEntity.class))).thenAnswer(inv -> {
            SlottingRecommendationEntity rec = inv.getArgument(0);
            ReflectionTestUtils.setField(rec, "id", 401L);
            return rec;
        });

        List<SlottingRecommendationEntity> recs = slottingService.generateRecommendations(
                new RunSlottingOptimizationRequest(1L, SlottingStrategy.TRAVEL_DISTANCE_MINIMIZATION, 10),
                "inv@wms.demo"
        );

        assertFalse(recs.isEmpty());
        SlottingRecommendationEntity firstRec = recs.get(0);
        assertEquals("SKU-FAST-100", firstRec.getSku());
        assertEquals("A-01-GZ-01", firstRec.getRecommendedBinCode());
        assertTrue(firstRec.getEstimatedDailyMetersSaved().doubleValue() > 1000.0);

        when(recommendationRepo.findById(401L)).thenReturn(Optional.of(firstRec));
        when(profileRepo.findByWarehouseIdAndProductId(1L, 10L)).thenReturn(Optional.of(fastProfile));

        SlottingRecommendationEntity applied = slottingService.applyRecommendation(401L, "staff@wms.demo");
        assertEquals(RecommendationStatus.APPLIED, applied.getStatus());
        assertEquals("A-01-GZ-01", fastProfile.getCurrentBinCode());
    }

    @Test
    void slottingMatrixOverview_countsAbcXyzCellsAndGoldenZoneCoverage() {
        BinDimensionSpecEntity golden = new BinDimensionSpecEntity();
        golden.setBinCode("GZ-1");
        golden.setErgonomicTier(ErgonomicTier.GOLDEN_ZONE_WAIST);
        golden.setWarehouseId(1L);

        SlottingProfileEntity p1 = new SlottingProfileEntity();
        p1.setWarehouseId(1L);
        p1.setSku("SKU-1");
        p1.setCurrentBinCode("GZ-1");
        p1.setAbcClass(AbcVelocityClass.A_FAST_MOVER);
        p1.setXyzClass(XyzVariabilityClass.X_UNIFORM_DEMAND);

        when(binSpecRepo.findByWarehouseIdOrderByDistanceFromPackMetersAsc(1L)).thenReturn(List.of(golden));
        when(profileRepo.findByWarehouseIdOrderByDailyPickHitsDesc(1L)).thenReturn(List.of(p1));
        when(recommendationRepo.findAll()).thenReturn(List.of());

        SlottingMatrixOverview overview = slottingService.getMatrixOverview(1L);
        assertEquals(1L, overview.totalBins());
        assertEquals(100.0, overview.goldenZoneACoveragePercent());
        assertEquals(1L, overview.abcXyzMatrixCounts().get("AX"));
    }
}
