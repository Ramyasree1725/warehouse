package com.wms.service;

import com.wms.dto.WmsDtos.*;
import com.wms.entity.CatalogInventoryEntities.*;
import com.wms.entity.FulfillmentAuditEntities.*;
import com.wms.entity.OrderProcurementEntities.*;
import com.wms.enums.*;
import com.wms.exception.WmsExceptions.*;
import com.wms.repository.WmsRepositories.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

@Service
public class WmsOperationsService {
    private final WmsCoreService coreService;
    private final PoRepo poRepo;
    private final PoItemRepo poItemRepo;
    private final GrnRepo grnRepo;
    private final GrnItemRepo grnItemRepo;
    private final TransferRepo transferRepo;
    private final TransferItemRepo transferItemRepo;
    private final SalesOrderRepo salesRepo;
    private final SalesOrderItemRepo salesItemRepo;
    private final InventoryRepo inventoryRepo;
    private final ProductRepo productRepo;
    private final ReservationRepo reservationRepo;
    private final PickingRepo pickingRepo;
    private final PackingRepo packingRepo;
    private final ShipmentRepo shipmentRepo;
    private final ReturnRepo returnRepo;
    private final ReturnItemRepo returnItemRepo;

    public WmsOperationsService(WmsCoreService coreService, PoRepo poRepo, PoItemRepo poItemRepo, GrnRepo grnRepo,
                                GrnItemRepo grnItemRepo, TransferRepo transferRepo, TransferItemRepo transferItemRepo,
                                SalesOrderRepo salesRepo, SalesOrderItemRepo salesItemRepo, InventoryRepo inventoryRepo,
                                ProductRepo productRepo, ReservationRepo reservationRepo, PickingRepo pickingRepo,
                                PackingRepo packingRepo, ShipmentRepo shipmentRepo, ReturnRepo returnRepo, ReturnItemRepo returnItemRepo) {
        this.coreService = coreService;
        this.poRepo = poRepo;
        this.poItemRepo = poItemRepo;
        this.grnRepo = grnRepo;
        this.grnItemRepo = grnItemRepo;
        this.transferRepo = transferRepo;
        this.transferItemRepo = transferItemRepo;
        this.salesRepo = salesRepo;
        this.salesItemRepo = salesItemRepo;
        this.inventoryRepo = inventoryRepo;
        this.productRepo = productRepo;
        this.reservationRepo = reservationRepo;
        this.pickingRepo = pickingRepo;
        this.packingRepo = packingRepo;
        this.shipmentRepo = shipmentRepo;
        this.returnRepo = returnRepo;
        this.returnItemRepo = returnItemRepo;
    }

    @Transactional
    public PurchaseOrderEntity createPurchaseOrder(CreatePoRequest req, String actor) {
        PurchaseOrderEntity po = new PurchaseOrderEntity();
        po.setPoNumber("PO-" + System.currentTimeMillis() % 1000000);
        po.setSupplierId(req.supplierId());
        po.setWarehouseId(req.warehouseId());
        po.setStatus(PurchaseOrderStatus.SUBMITTED);
        po.setCreatedBy(actor);

        BigDecimal sub = BigDecimal.ZERO;
        List<PurchaseOrderItemEntity> items = new ArrayList<>();
        for (PoLineRequest line : req.items()) {
            ProductEntity prod = productRepo.findById(line.productId()).orElseThrow(() -> new ResourceNotFoundException("Product missing"));
            sub = sub.add(prod.getPurchasePrice().multiply(BigDecimal.valueOf(line.orderedQty())));
            PurchaseOrderItemEntity poi = new PurchaseOrderItemEntity();
            poi.setProductId(prod.getId());
            poi.setOrderedQty(line.orderedQty());
            poi.setUnitPrice(prod.getPurchasePrice());
            items.add(poi);
        }
        BigDecimal tax = sub.multiply(BigDecimal.valueOf(0.18));
        po.setSubtotal(sub);
        po.setTaxAmount(tax);
        po.setTotalAmount(sub.add(tax));
        poRepo.save(po);

        for (PurchaseOrderItemEntity poi : items) {
            poi.setPurchaseOrderId(po.getId());
            poItemRepo.save(poi);
        }
        coreService.recordAudit(actor, "PO_CREATED", "PurchaseOrder", String.valueOf(po.getId()), po.getPoNumber());
        return po;
    }

    @Transactional
    public PurchaseOrderEntity approvePurchaseOrder(Long poId, String actor) {
        PurchaseOrderEntity po = poRepo.findById(poId).orElseThrow(() -> new ResourceNotFoundException("PO not found"));
        if (po.getStatus() != PurchaseOrderStatus.SUBMITTED && po.getStatus() != PurchaseOrderStatus.DRAFT) {
            throw new ConflictException("PO must be DRAFT or SUBMITTED before approval");
        }
        po.setStatus(PurchaseOrderStatus.APPROVED);
        po.setApprovedBy(actor);
        poRepo.save(po);
        coreService.recordAudit(actor, "PO_APPROVED", "PurchaseOrder", String.valueOf(poId), po.getPoNumber());
        return po;
    }

    @Transactional
    public GoodsReceiptEntity receiveGoods(CreateGrnRequest req, String actor) {
        PurchaseOrderEntity po = poRepo.findById(req.purchaseOrderId()).orElseThrow(() -> new ResourceNotFoundException("PO not found"));
        if (po.getStatus() != PurchaseOrderStatus.APPROVED && po.getStatus() != PurchaseOrderStatus.PARTIALLY_RECEIVED) {
            throw new ConflictException("PO must be APPROVED before receiving goods");
        }

        GoodsReceiptEntity grn = new GoodsReceiptEntity();
        grn.setGrnNumber("GRN-" + System.currentTimeMillis() % 1000000);
        grn.setPurchaseOrderId(po.getId());
        grn.setWarehouseId(po.getWarehouseId());
        grn.setReceivedBy(actor);
        grnRepo.save(grn);

        List<PurchaseOrderItemEntity> poItems = poItemRepo.findByPurchaseOrderId(po.getId());
        for (GrnLineRequest gl : req.items()) {
            PurchaseOrderItemEntity matching = poItems.stream()
                    .filter(i -> Objects.equals(i.getProductId(), gl.productId()))
                    .findFirst().orElseThrow(() -> new BadRequestException("Product not part of PO"));

            int accepted = gl.acceptedQty() != null ? gl.acceptedQty() : 0;
            if (matching.getReceivedQty() + accepted > matching.getOrderedQty()) {
                throw new BadRequestException("Received qty exceeds ordered PO quantity");
            }
            matching.setReceivedQty(matching.getReceivedQty() + accepted);
            poItemRepo.save(matching);

            GoodsReceiptItemEntity gi = new GoodsReceiptItemEntity();
            gi.setGoodsReceiptId(grn.getId());
            gi.setProductId(gl.productId());
            gi.setAcceptedQty(accepted);
            gi.setDamagedQty(gl.damagedQty() != null ? gl.damagedQty() : 0);
            gi.setRejectedQty(gl.rejectedQty() != null ? gl.rejectedQty() : 0);
            gi.setBatchNumber(gl.batchNumber());
            gi.setExpiryDate(gl.expiryDate());
            grnItemRepo.save(gi);

            if (accepted > 0) {
                coreService.adjustStock(po.getWarehouseId(), gl.productId(), accepted, MovementType.GOODS_RECEIPT,
                        grn.getGrnNumber(), gl.expiryDate(), gl.batchNumber(), "GRN accepted qty", actor);
            }
        }

        boolean allReceived = poItems.stream().allMatch(i -> i.getReceivedQty() >= i.getOrderedQty());
        po.setStatus(allReceived ? PurchaseOrderStatus.RECEIVED : PurchaseOrderStatus.PARTIALLY_RECEIVED);
        poRepo.save(po);
        return grn;
    }

    @Transactional
    public StockTransferEntity executeStockTransfer(CreateTransferRequest req, String actor) {
        if (Objects.equals(req.sourceWarehouseId(), req.destinationWarehouseId())) {
            throw new BadRequestException("Source and destination warehouse must differ");
        }
        coreService.adjustStock(req.sourceWarehouseId(), req.productId(), -req.quantity(), MovementType.TRANSFER_OUT,
                "TRN-OUT", null, null, "Transfer to warehouse " + req.destinationWarehouseId(), actor);
        coreService.adjustStock(req.destinationWarehouseId(), req.productId(), req.quantity(), MovementType.TRANSFER_IN,
                "TRN-IN", null, null, "Received from warehouse " + req.sourceWarehouseId(), actor);

        StockTransferEntity tr = new StockTransferEntity();
        tr.setTransferNumber("TRN-" + System.currentTimeMillis() % 1000000);
        tr.setSourceWarehouseId(req.sourceWarehouseId());
        tr.setDestinationWarehouseId(req.destinationWarehouseId());
        tr.setStatus(TransferStatus.COMPLETED);
        tr.setRequestedBy(actor);
        transferRepo.save(tr);

        StockTransferItemEntity tri = new StockTransferItemEntity();
        tri.setStockTransferId(tr.getId());
        tri.setProductId(req.productId());
        tri.setQuantity(req.quantity());
        transferItemRepo.save(tri);

        coreService.recordAudit(actor, "STOCK_TRANSFERRED", "StockTransfer", String.valueOf(tr.getId()), tr.getTransferNumber());
        return tr;
    }

    @Transactional
    public SalesOrderEntity createSalesOrderWithReservation(CreateSalesOrderRequest req, String actor) {
        SalesOrderEntity so = new SalesOrderEntity();
        so.setOrderNumber("SO-" + System.currentTimeMillis() % 1000000);
        so.setCustomerId(req.customerId());
        so.setWarehouseId(req.warehouseId());
        so.setStatus(SalesOrderStatus.CONFIRMED);

        BigDecimal total = BigDecimal.ZERO;
        List<SalesOrderItemEntity> lines = new ArrayList<>();
        for (PoLineRequest item : req.items()) {
            InventoryEntity inv = inventoryRepo.findByWarehouseIdAndProductId(req.warehouseId(), item.productId())
                    .orElseThrow(() -> new BadRequestException("No warehouse stock for product " + item.productId()));
            if (inv.getAvailableToPromise() < item.orderedQty()) {
                throw new ConflictException("Insufficient available stock for reservation (ATP=" + inv.getAvailableToPromise() + ")");
            }
            inv.setQuantityReserved(inv.getQuantityReserved() + item.orderedQty());
            inventoryRepo.save(inv);

            ProductEntity prod = inv.getProduct();
            total = total.add(prod.getSellingPrice().multiply(BigDecimal.valueOf(item.orderedQty())));
            SalesOrderItemEntity soi = new SalesOrderItemEntity();
            soi.setProductId(prod.getId());
            soi.setQuantity(item.orderedQty());
            soi.setUnitPrice(prod.getSellingPrice());
            lines.add(soi);
        }

        so.setTotalAmount(total);
        salesRepo.save(so);

        for (SalesOrderItemEntity soi : lines) {
            soi.setSalesOrderId(so.getId());
            salesItemRepo.save(soi);

            StockReservationEntity res = new StockReservationEntity();
            res.setSalesOrderId(so.getId());
            res.setWarehouseId(req.warehouseId());
            res.setProductId(soi.getProductId());
            res.setReservedQty(soi.getQuantity());
            reservationRepo.save(res);
        }

        PickingTaskEntity pick = new PickingTaskEntity();
        pick.setSalesOrderId(so.getId());
        pick.setAssignedStaff("staff@wms.demo");
        pick.setStatus("ASSIGNED");
        pick.setNotes("Auto-generated picking task for " + so.getOrderNumber());
        pickingRepo.save(pick);

        coreService.recordAudit(actor, "SALES_ORDER_CONFIRMED", "SalesOrder", String.valueOf(so.getId()), so.getOrderNumber());
        return so;
    }

    @Transactional
    public ShipmentEntity packAndShipOrder(PackingRequest req, String actor) {
        SalesOrderEntity so = salesRepo.findById(req.salesOrderId()).orElseThrow(() -> new ResourceNotFoundException("Sales order not found"));
        if (so.getStatus() == SalesOrderStatus.CANCELLED) throw new ConflictException("Cancelled sales orders cannot be fulfilled");
        if (so.getStatus() == SalesOrderStatus.SHIPPED || so.getStatus() == SalesOrderStatus.DELIVERED) {
            throw new ConflictException("Order already shipped");
        }

        PackingRecordEntity pack = new PackingRecordEntity();
        pack.setSalesOrderId(so.getId());
        pack.setPackageCode("PKG-" + System.currentTimeMillis() % 100000);
        pack.setWeightKg(req.weightKg());
        pack.setDimensionsCm(req.dimensionsCm() != null ? req.dimensionsCm() : "40x30x25");
        packingRepo.save(pack);

        for (StockReservationEntity res : reservationRepo.findBySalesOrderIdAndReleasedFalse(so.getId())) {
            InventoryEntity inv = inventoryRepo.findByWarehouseIdAndProductId(res.getWarehouseId(), res.getProductId())
                    .orElseThrow(() -> new ResourceNotFoundException("Inventory missing"));
            inv.setQuantityReserved(Math.max(0, inv.getQuantityReserved() - res.getReservedQty()));
            inventoryRepo.save(inv);
            res.setReleased(true);
            reservationRepo.save(res);

            coreService.adjustStock(res.getWarehouseId(), res.getProductId(), -res.getReservedQty(), MovementType.DISPATCH,
                    so.getOrderNumber(), null, null, "Shipped sales order", actor);
        }

        so.setStatus(SalesOrderStatus.SHIPPED);
        salesRepo.save(so);

        ShipmentEntity shp = new ShipmentEntity();
        shp.setSalesOrderId(so.getId());
        shp.setTrackingNumber("TRK-" + System.currentTimeMillis() % 10000000);
        shp.setCarrier(req.carrier() != null ? req.carrier() : "BlueDart Enterprise");
        shp.setStatus("DISPATCHED");
        return shipmentRepo.save(shp);
    }

    @Transactional
    public SalesOrderEntity cancelSalesOrder(Long salesOrderId, String actor) {
        SalesOrderEntity so = salesRepo.findById(salesOrderId).orElseThrow(() -> new ResourceNotFoundException("Sales order not found"));
        if (so.getStatus() == SalesOrderStatus.SHIPPED || so.getStatus() == SalesOrderStatus.DELIVERED) {
            throw new ConflictException("Cannot cancel an already shipped order");
        }
        for (StockReservationEntity res : reservationRepo.findBySalesOrderIdAndReleasedFalse(so.getId())) {
            InventoryEntity inv = inventoryRepo.findByWarehouseIdAndProductId(res.getWarehouseId(), res.getProductId()).orElse(null);
            if (inv != null) {
                inv.setQuantityReserved(Math.max(0, inv.getQuantityReserved() - res.getReservedQty()));
                inventoryRepo.save(inv);
            }
            res.setReleased(true);
            reservationRepo.save(res);
        }
        so.setStatus(SalesOrderStatus.CANCELLED);
        salesRepo.save(so);
        coreService.recordAudit(actor, "SALES_ORDER_CANCELLED", "SalesOrder", String.valueOf(salesOrderId), so.getOrderNumber());
        return so;
    }

    @Transactional
    public ReturnEntity processReturn(ReturnRequest req, String actor) {
        ReturnEntity ret = new ReturnEntity();
        ret.setReturnNumber("RET-" + System.currentTimeMillis() % 1000000);
        ret.setReturnType(ReturnType.valueOf(req.returnType().toUpperCase()));
        ret.setWarehouseId(req.warehouseId());
        ret.setReferenceNumber(req.referenceNumber());
        ret.setReason(req.reason());
        returnRepo.save(ret);

        ReturnItemEntity ri = new ReturnItemEntity();
        ri.setReturnId(ret.getId());
        ri.setProductId(req.productId());
        ri.setQuantity(req.quantity());
        ri.setItemCondition(req.condition());
        returnItemRepo.save(ri);

        if ("GOOD".equalsIgnoreCase(req.condition()) && ret.getReturnType() == ReturnType.CUSTOMER_RETURN) {
            coreService.adjustStock(req.warehouseId(), req.productId(), req.quantity(), MovementType.RETURN_RESTOCK,
                    ret.getReturnNumber(), null, null, "Restocked good customer return", actor);
        }
        return ret;
    }
}
