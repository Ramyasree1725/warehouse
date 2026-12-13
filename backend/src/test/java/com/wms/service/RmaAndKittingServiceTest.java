package com.wms.service;

import com.wms.dto.KittingDtos.*;
import com.wms.dto.RmaInspectionDtos.*;
import com.wms.entity.CatalogInventoryEntities.*;
import com.wms.entity.IdentityEntities.WarehouseEntity;
import com.wms.entity.KittingEntities.*;
import com.wms.entity.RmaInspectionEntities.*;
import com.wms.enums.KittingEnums.*;
import com.wms.enums.RmaInspectionEnums.*;
import com.wms.exception.WmsExceptions.BadRequestException;
import com.wms.exception.WmsExceptions.ConflictException;
import com.wms.repository.KittingRepositories.*;
import com.wms.repository.RmaInspectionRepositories.*;
import com.wms.repository.WmsRepositories.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RmaAndKittingServiceTest {

    @Mock private RmaInspectionOrderRepo rmaOrderRepo;
    @Mock private RmaInspectionItemRepo rmaItemRepo;
    @Mock private RefurbishmentWorkOrderRepo refurbRepo;
    @Mock private VendorRecoveryClaimRepo claimRepo;

    @Mock private KitBomDefinitionRepo bomRepo;
    @Mock private KitBomComponentRepo componentRepo;
    @Mock private KittingWorkOrderRepo workOrderRepo;
    @Mock private VasServiceTaskRepo vasRepo;

    @Mock private WarehouseRepo warehouseRepo;
    @Mock private ProductRepo productRepo;
    @Mock private SupplierRepo supplierRepo;
    @Mock private InventoryRepo inventoryRepo;
    @Mock private MovementRepo movementRepo;
    @Mock private WmsCoreService coreService;

    private RmaInspectionService rmaService;
    private KittingAssemblyService kittingService;

    private WarehouseEntity warehouse;
    private ProductEntity kitProduct;
    private ProductEntity componentProduct;

    @BeforeEach
    void setUp() {
        rmaService = new RmaInspectionService(
                rmaOrderRepo, rmaItemRepo, refurbRepo, claimRepo,
                warehouseRepo, productRepo, supplierRepo, inventoryRepo, movementRepo, coreService);
        kittingService = new KittingAssemblyService(
                bomRepo, componentRepo, workOrderRepo, vasRepo,
                warehouseRepo, productRepo, inventoryRepo, movementRepo, coreService);

        warehouse = new WarehouseEntity();
        ReflectionTestUtils.setField(warehouse, "id", 1L);
        warehouse.setCode("WH-MAIN");

        kitProduct = new ProductEntity();
        ReflectionTestUtils.setField(kitProduct, "id", 100L);
        kitProduct.setSku("KIT-PRO-1");
        kitProduct.setName("Pro Starter Bundle");
        kitProduct.setSellingPrice(BigDecimal.valueOf(1000));

        componentProduct = new ProductEntity();
        ReflectionTestUtils.setField(componentProduct, "id", 101L);
        componentProduct.setSku("CMP-CHARGER");
        componentProduct.setName("Fast Charger Unit");
        componentProduct.setSellingPrice(BigDecimal.valueOf(300));
    }

    @Test
    void gradeRmaItem_gradeARestocksPrimeInventory() {
        RmaInspectionOrderEntity order = new RmaInspectionOrderEntity();
        ReflectionTestUtils.setField(order, "id", 10L);
        order.setRmaCode("RMA-4001");
        order.setWarehouseId(1L);
        order.setStatus(RmaOrderStatus.RECEIVED_AT_DOCK);

        RmaInspectionItemEntity item = new RmaInspectionItemEntity();
        ReflectionTestUtils.setField(item, "id", 20L);
        item.setRmaOrderId(10L);
        item.setProductId(100L);
        item.setSku("KIT-PRO-1");
        item.setQuantity(3);

        InventoryEntity existingInv = new InventoryEntity();
        existingInv.setWarehouse(warehouse);
        existingInv.setProduct(kitProduct);
        existingInv.setQuantityOnHand(10);
        existingInv.setQuantityReserved(0);

        when(rmaOrderRepo.findById(10L)).thenReturn(Optional.of(order));
        when(rmaItemRepo.findById(20L)).thenReturn(Optional.of(item));
        when(productRepo.findById(100L)).thenReturn(Optional.of(kitProduct));
        when(warehouseRepo.findById(1L)).thenReturn(Optional.of(warehouse));
        when(inventoryRepo.findByWarehouseIdAndProductId(1L, 100L)).thenReturn(Optional.of(existingInv));
        when(rmaItemRepo.findByRmaOrderId(10L)).thenReturn(List.of(item));
        when(refurbRepo.findByRmaOrderIdOrderByCreatedAtDesc(10L)).thenReturn(List.of());
        when(claimRepo.findByRmaOrderIdOrderByCreatedAtDesc(10L)).thenReturn(List.of());

        RmaOrderDetailResponse detail = rmaService.gradeRmaItem(
                10L,
                new GradeRmaItemRequest(20L, InspectionGrade.GRADE_A_NEW_SEALED, null, "Factory seal intact", null),
                "qa@wms.demo"
        );

        RmaInspectionOrderEntity updatedOrder = (RmaInspectionOrderEntity) detail.order();
        assertEquals(RmaOrderStatus.DISPOSITIONED, updatedOrder.getStatus());
        assertEquals(13, existingInv.getQuantityOnHand());
        assertEquals(0, BigDecimal.valueOf(3000.00).compareTo(item.getEstimatedRecoveryInr()));
        verify(movementRepo).save(any(InventoryMovementEntity.class));
    }

    @Test
    void gradeRmaItem_gradeCCreatesRefurbishmentWorkOrder() {
        RmaInspectionOrderEntity order = new RmaInspectionOrderEntity();
        ReflectionTestUtils.setField(order, "id", 11L);
        order.setRmaCode("RMA-4002");
        order.setWarehouseId(1L);
        order.setStatus(RmaOrderStatus.RECEIVED_AT_DOCK);

        RmaInspectionItemEntity item = new RmaInspectionItemEntity();
        ReflectionTestUtils.setField(item, "id", 21L);
        item.setRmaOrderId(11L);
        item.setProductId(101L);
        item.setSku("CMP-CHARGER");
        item.setQuantity(2);

        when(rmaOrderRepo.findById(11L)).thenReturn(Optional.of(order));
        when(rmaItemRepo.findById(21L)).thenReturn(Optional.of(item));
        when(productRepo.findById(101L)).thenReturn(Optional.of(componentProduct));
        when(rmaItemRepo.findByRmaOrderId(11L)).thenReturn(List.of(item));

        rmaService.gradeRmaItem(
                11L,
                new GradeRmaItemRequest(21L, InspectionGrade.GRADE_C_REFURBISHABLE, null, "Scuffed casing", BigDecimal.valueOf(120)),
                "qa@wms.demo"
        );

        assertEquals(DispositionAction.ROUTE_TO_REFURBISHMENT, item.getDisposition());
        verify(refurbRepo).save(argThat(wo -> wo.getQuantity() == 2 && "CMP-CHARGER".equals(wo.getSku())));
    }

    @Test
    void settleVendorClaim_rejectsApprovedAmountAboveClaimed() {
        VendorRecoveryClaimEntity claim = new VendorRecoveryClaimEntity();
        ReflectionTestUtils.setField(claim, "id", 88L);
        claim.setClaimedAmountInr(BigDecimal.valueOf(500));
        when(claimRepo.findById(88L)).thenReturn(Optional.of(claim));

        assertThrows(BadRequestException.class, () -> rmaService.settleVendorClaim(
                88L,
                new SettleVendorClaimRequest(VendorClaimStatus.APPROVED_CREDIT_NOTE, BigDecimal.valueOf(750), "CN-1"),
                "proc@wms.demo"
        ));
    }

    @Test
    void createKittingWorkOrder_blocksWhenComponentInventoryInsufficient() {
        when(warehouseRepo.findById(1L)).thenReturn(Optional.of(warehouse));

        KitBomDefinitionEntity bom = new KitBomDefinitionEntity();
        ReflectionTestUtils.setField(bom, "id", 5L);
        bom.setBomCode("BOM-1");
        bom.setKitProductId(100L);
        bom.setKitSku("KIT-PRO-1");
        bom.setStatus(BomStatus.ACTIVE);

        KitBomComponentEntity comp = new KitBomComponentEntity();
        comp.setBomId(5L);
        comp.setComponentProductId(101L);
        comp.setComponentSku("CMP-CHARGER");
        comp.setQtyPerKit(2);
        comp.setIsOptional(false);

        InventoryEntity inv = new InventoryEntity();
        inv.setQuantityOnHand(5);
        inv.setQuantityReserved(0);

        when(bomRepo.findById(5L)).thenReturn(Optional.of(bom));
        when(componentRepo.findByBomId(5L)).thenReturn(List.of(comp));
        when(inventoryRepo.findByWarehouseIdAndProductId(1L, 101L)).thenReturn(Optional.of(inv));

        assertThrows(ConflictException.class, () -> kittingService.createWorkOrder(
                new CreateKittingWorkOrderRequest(1L, 5L, KittingWorkOrderType.BUILD_TO_STOCK_KIT, 4, "KIT-1", null),
                "staff@wms.demo"
        ));
    }

    @Test
    void completeKittingWorkOrder_consumesComponentsAndIncrementsKitInventory() {
        KitBomDefinitionEntity bom = new KitBomDefinitionEntity();
        ReflectionTestUtils.setField(bom, "id", 5L);
        bom.setBomCode("BOM-1");
        bom.setKitProductId(100L);
        bom.setKitSku("KIT-PRO-1");
        bom.setStatus(BomStatus.ACTIVE);

        KitBomComponentEntity comp = new KitBomComponentEntity();
        comp.setBomId(5L);
        comp.setComponentProductId(101L);
        comp.setComponentSku("CMP-CHARGER");
        comp.setQtyPerKit(2);
        comp.setIsOptional(false);

        KittingWorkOrderEntity wo = new KittingWorkOrderEntity();
        ReflectionTestUtils.setField(wo, "id", 50L);
        wo.setWorkOrderCode("KIT-5001");
        wo.setWarehouseId(1L);
        wo.setBomId(5L);
        wo.setOrderType(KittingWorkOrderType.BUILD_TO_STOCK_KIT);
        wo.setTargetKitQty(3);
        wo.setStatus(KittingWorkOrderStatus.COMPONENTS_ALLOCATED);

        InventoryEntity compInv = new InventoryEntity();
        compInv.setWarehouse(warehouse);
        compInv.setProduct(componentProduct);
        compInv.setQuantityOnHand(20);
        compInv.setQuantityReserved(0);

        InventoryEntity kitInv = new InventoryEntity();
        kitInv.setWarehouse(warehouse);
        kitInv.setProduct(kitProduct);
        kitInv.setQuantityOnHand(1);
        kitInv.setQuantityReserved(0);

        when(workOrderRepo.findById(50L)).thenReturn(Optional.of(wo));
        when(bomRepo.findById(5L)).thenReturn(Optional.of(bom));
        when(warehouseRepo.findById(1L)).thenReturn(Optional.of(warehouse));
        when(productRepo.findById(100L)).thenReturn(Optional.of(kitProduct));
        when(productRepo.findById(101L)).thenReturn(Optional.of(componentProduct));
        when(componentRepo.findByBomId(5L)).thenReturn(List.of(comp));
        when(inventoryRepo.findByWarehouseIdAndProductId(1L, 101L)).thenReturn(Optional.of(compInv));
        when(inventoryRepo.findByWarehouseIdAndProductId(1L, 100L)).thenReturn(Optional.of(kitInv));

        KittingWorkOrderEntity completed = kittingService.completeWorkOrder(
                50L, new CompleteKittingWorkOrderRequest(3), "lead@wms.demo");

        assertEquals(KittingWorkOrderStatus.QA_COMPLETED, completed.getStatus());
        assertEquals(14, compInv.getQuantityOnHand());
        assertEquals(4, kitInv.getQuantityOnHand());
        verify(movementRepo, times(2)).save(any(InventoryMovementEntity.class));
    }

    @Test
    void createBom_rejectsSelfReferentialComponent() {
        when(productRepo.findById(100L)).thenReturn(Optional.of(kitProduct));
        when(bomRepo.existsByBomCode("BOM-SELF")).thenReturn(false);

        assertThrows(BadRequestException.class, () -> kittingService.createBom(
                new CreateKitBomRequest(
                        100L,
                        "BOM-SELF",
                        "v1.0",
                        10,
                        BigDecimal.TEN,
                        List.of(new BomComponentInput(100L, 1, false))
                ),
                "inv@wms.demo"
        ));
    }
}
