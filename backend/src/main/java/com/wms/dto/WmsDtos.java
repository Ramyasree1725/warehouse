package com.wms.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class WmsDtos {
    public record LoginRequest(@NotBlank String email, @NotBlank String password) {}
    public record AuthUserDto(Long id, String fullName, String email, List<String> roles) {}
    public record AuthResponse(String accessToken, AuthUserDto user) {}

    public record CreateUserRequest(@NotBlank String fullName, @NotBlank String email, @NotBlank String password, @NotBlank String role) {}

    public record WarehouseRequest(@NotBlank String code, @NotBlank String name, @NotBlank String address, String city, @Min(100) Integer capacityUnits) {}
    public record WarehouseDto(Long id, String code, String name, String address, String city, Integer capacityUnits, Boolean active) {}

    public record ProductRequest(@NotBlank String sku, String barcode, @NotBlank String name, @NotNull Long categoryId, String brand, String unitOfMeasure, @NotNull BigDecimal purchasePrice, @NotNull BigDecimal sellingPrice, Integer reorderLevel) {}
    public record ProductDto(Long id, String sku, String barcode, String name, String categoryName, String brand, String unitOfMeasure, BigDecimal purchasePrice, BigDecimal sellingPrice, Integer reorderLevel, Boolean active) {}

    public record StockAdjustRequest(@NotNull Long warehouseId, @NotNull Long productId, @NotNull Integer qtyDelta, String batchNumber, LocalDate expiryDate, String notes) {}
    public record InventoryViewDto(Long id, Long warehouseId, String warehouseCode, Long productId, String sku, String productName, String binCode, Integer quantityOnHand, Integer quantityReserved, Integer availableToPromise, Integer reorderLevel, BigDecimal valuation) {}

    public record PoLineRequest(@NotNull Long productId, @Min(1) Integer orderedQty) {}
    public record CreatePoRequest(@NotNull Long supplierId, @NotNull Long warehouseId, @NotNull List<PoLineRequest> items) {}

    public record GrnLineRequest(@NotNull Long productId, @Min(0) Integer acceptedQty, @Min(0) Integer damagedQty, @Min(0) Integer rejectedQty, String batchNumber, LocalDate expiryDate) {}
    public record CreateGrnRequest(@NotNull Long purchaseOrderId, @NotNull List<GrnLineRequest> items) {}

    public record CreateTransferRequest(@NotNull Long sourceWarehouseId, @NotNull Long destinationWarehouseId, @NotNull Long productId, @Min(1) Integer quantity) {}

    public record CreateSalesOrderRequest(@NotNull Long customerId, @NotNull Long warehouseId, @NotNull List<PoLineRequest> items) {}
    public record PackingRequest(@NotNull Long salesOrderId, @NotNull BigDecimal weightKg, String dimensionsCm, String carrier) {}
    public record ReturnRequest(@NotBlank String returnType, @NotNull Long warehouseId, @NotNull Long productId, @Min(1) Integer quantity, @NotBlank String condition, String referenceNumber, String reason) {}
}
