package com.wms.entity;

import com.wms.enums.PurchaseOrderStatus;
import com.wms.enums.SalesOrderStatus;
import com.wms.enums.TransferStatus;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class OrderProcurementEntities {

    @Entity(name = "PurchaseOrder")
    @Table(name = "purchase_orders")
    public static class PurchaseOrderEntity {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;
        @Column(nullable = false, unique = true)
        private String poNumber;
        private Long supplierId;
        private Long warehouseId;
        @Enumerated(EnumType.STRING)
        private PurchaseOrderStatus status = PurchaseOrderStatus.SUBMITTED;
        @Column(precision = 14, scale = 2)
        private BigDecimal subtotal;
        @Column(precision = 14, scale = 2)
        private BigDecimal taxAmount;
        @Column(precision = 14, scale = 2)
        private BigDecimal totalAmount;
        private String createdBy;
        private String approvedBy;
        private LocalDateTime createdAt = LocalDateTime.now();

        public Long getId() { return id; }
        public String getPoNumber() { return poNumber; }
        public void setPoNumber(String poNumber) { this.poNumber = poNumber; }
        public Long getSupplierId() { return supplierId; }
        public void setSupplierId(Long supplierId) { this.supplierId = supplierId; }
        public Long getWarehouseId() { return warehouseId; }
        public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }
        public PurchaseOrderStatus getStatus() { return status; }
        public void setStatus(PurchaseOrderStatus status) { this.status = status; }
        public BigDecimal getSubtotal() { return subtotal; }
        public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }
        public BigDecimal getTaxAmount() { return taxAmount; }
        public void setTaxAmount(BigDecimal taxAmount) { this.taxAmount = taxAmount; }
        public BigDecimal getTotalAmount() { return totalAmount; }
        public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
        public String getCreatedBy() { return createdBy; }
        public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
        public String getApprovedBy() { return approvedBy; }
        public void setApprovedBy(String approvedBy) { this.approvedBy = approvedBy; }
        public LocalDateTime getCreatedAt() { return createdAt; }
    }

    @Entity(name = "PurchaseOrderItem")
    @Table(name = "purchase_order_items")
    public static class PurchaseOrderItemEntity {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;
        private Long purchaseOrderId;
        private Long productId;
        private Integer orderedQty;
        private Integer receivedQty = 0;
        @Column(precision = 12, scale = 2)
        private BigDecimal unitPrice;

        public Long getId() { return id; }
        public Long getPurchaseOrderId() { return purchaseOrderId; }
        public void setPurchaseOrderId(Long purchaseOrderId) { this.purchaseOrderId = purchaseOrderId; }
        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        public Integer getOrderedQty() { return orderedQty; }
        public void setOrderedQty(Integer orderedQty) { this.orderedQty = orderedQty; }
        public Integer getReceivedQty() { return receivedQty; }
        public void setReceivedQty(Integer receivedQty) { this.receivedQty = receivedQty; }
        public BigDecimal getUnitPrice() { return unitPrice; }
        public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
    }

    @Entity(name = "GoodsReceipt")
    @Table(name = "goods_receipts")
    public static class GoodsReceiptEntity {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;
        @Column(nullable = false, unique = true)
        private String grnNumber;
        private Long purchaseOrderId;
        private Long warehouseId;
        private String receivedBy;
        private LocalDateTime receivedAt = LocalDateTime.now();

        public Long getId() { return id; }
        public String getGrnNumber() { return grnNumber; }
        public void setGrnNumber(String grnNumber) { this.grnNumber = grnNumber; }
        public Long getPurchaseOrderId() { return purchaseOrderId; }
        public void setPurchaseOrderId(Long purchaseOrderId) { this.purchaseOrderId = purchaseOrderId; }
        public Long getWarehouseId() { return warehouseId; }
        public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }
        public String getReceivedBy() { return receivedBy; }
        public void setReceivedBy(String receivedBy) { this.receivedBy = receivedBy; }
        public LocalDateTime getReceivedAt() { return receivedAt; }
    }

    @Entity(name = "GoodsReceiptItem")
    @Table(name = "goods_receipt_items")
    public static class GoodsReceiptItemEntity {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;
        private Long goodsReceiptId;
        private Long productId;
        private Integer acceptedQty;
        private Integer damagedQty = 0;
        private Integer rejectedQty = 0;
        private String batchNumber;
        private LocalDate expiryDate;

        public Long getId() { return id; }
        public Long getGoodsReceiptId() { return goodsReceiptId; }
        public void setGoodsReceiptId(Long goodsReceiptId) { this.goodsReceiptId = goodsReceiptId; }
        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        public Integer getAcceptedQty() { return acceptedQty; }
        public void setAcceptedQty(Integer acceptedQty) { this.acceptedQty = acceptedQty; }
        public Integer getDamagedQty() { return damagedQty; }
        public void setDamagedQty(Integer damagedQty) { this.damagedQty = damagedQty; }
        public Integer getRejectedQty() { return rejectedQty; }
        public void setRejectedQty(Integer rejectedQty) { this.rejectedQty = rejectedQty; }
        public String getBatchNumber() { return batchNumber; }
        public void setBatchNumber(String batchNumber) { this.batchNumber = batchNumber; }
        public LocalDate getExpiryDate() { return expiryDate; }
        public void setExpiryDate(LocalDate expiryDate) { this.expiryDate = expiryDate; }
    }

    @Entity(name = "StockTransfer")
    @Table(name = "stock_transfers")
    public static class StockTransferEntity {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;
        @Column(nullable = false, unique = true)
        private String transferNumber;
        private Long sourceWarehouseId;
        private Long destinationWarehouseId;
        @Enumerated(EnumType.STRING)
        private TransferStatus status = TransferStatus.REQUESTED;
        private String requestedBy;
        private LocalDateTime createdAt = LocalDateTime.now();

        public Long getId() { return id; }
        public String getTransferNumber() { return transferNumber; }
        public void setTransferNumber(String transferNumber) { this.transferNumber = transferNumber; }
        public Long getSourceWarehouseId() { return sourceWarehouseId; }
        public void setSourceWarehouseId(Long sourceWarehouseId) { this.sourceWarehouseId = sourceWarehouseId; }
        public Long getDestinationWarehouseId() { return destinationWarehouseId; }
        public void setDestinationWarehouseId(Long destinationWarehouseId) { this.destinationWarehouseId = destinationWarehouseId; }
        public TransferStatus getStatus() { return status; }
        public void setStatus(TransferStatus status) { this.status = status; }
        public String getRequestedBy() { return requestedBy; }
        public void setRequestedBy(String requestedBy) { this.requestedBy = requestedBy; }
        public LocalDateTime getCreatedAt() { return createdAt; }
    }

    @Entity(name = "StockTransferItem")
    @Table(name = "stock_transfer_items")
    public static class StockTransferItemEntity {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;
        private Long stockTransferId;
        private Long productId;
        private Integer quantity;

        public Long getId() { return id; }
        public Long getStockTransferId() { return stockTransferId; }
        public void setStockTransferId(Long stockTransferId) { this.stockTransferId = stockTransferId; }
        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        public Integer getQuantity() { return quantity; }
        public void setQuantity(Integer quantity) { this.quantity = quantity; }
    }

    @Entity(name = "SalesOrder")
    @Table(name = "sales_orders")
    public static class SalesOrderEntity {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;
        @Column(nullable = false, unique = true)
        private String orderNumber;
        private Long customerId;
        private Long warehouseId;
        @Enumerated(EnumType.STRING)
        private SalesOrderStatus status = SalesOrderStatus.CONFIRMED;
        @Column(precision = 14, scale = 2)
        private BigDecimal totalAmount;
        private LocalDateTime createdAt = LocalDateTime.now();

        public Long getId() { return id; }
        public String getOrderNumber() { return orderNumber; }
        public void setOrderNumber(String orderNumber) { this.orderNumber = orderNumber; }
        public Long getCustomerId() { return customerId; }
        public void setCustomerId(Long customerId) { this.customerId = customerId; }
        public Long getWarehouseId() { return warehouseId; }
        public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }
        public SalesOrderStatus getStatus() { return status; }
        public void setStatus(SalesOrderStatus status) { this.status = status; }
        public BigDecimal getTotalAmount() { return totalAmount; }
        public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
        public LocalDateTime getCreatedAt() { return createdAt; }
    }

    @Entity(name = "SalesOrderItem")
    @Table(name = "sales_order_items")
    public static class SalesOrderItemEntity {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;
        private Long salesOrderId;
        private Long productId;
        private Integer quantity;
        private Integer pickedQty = 0;
        @Column(precision = 12, scale = 2)
        private BigDecimal unitPrice;

        public Long getId() { return id; }
        public Long getSalesOrderId() { return salesOrderId; }
        public void setSalesOrderId(Long salesOrderId) { this.salesOrderId = salesOrderId; }
        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        public Integer getQuantity() { return quantity; }
        public void setQuantity(Integer quantity) { this.quantity = quantity; }
        public Integer getPickedQty() { return pickedQty; }
        public void setPickedQty(Integer pickedQty) { this.pickedQty = pickedQty; }
        public BigDecimal getUnitPrice() { return unitPrice; }
        public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
    }
}
