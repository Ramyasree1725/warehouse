package com.wms.repository;

import com.wms.entity.CatalogInventoryEntities.*;
import com.wms.entity.FulfillmentAuditEntities.*;
import com.wms.entity.IdentityEntities.*;
import com.wms.entity.OrderProcurementEntities.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public class WmsRepositories {
    public interface RoleRepo extends JpaRepository<RoleEntity, Long> {
        Optional<RoleEntity> findByName(String name);
    }
    public interface UserRepo extends JpaRepository<UserEntity, Long> {
        Optional<UserEntity> findByEmail(String email);
        boolean existsByEmail(String email);
    }
    public interface WarehouseRepo extends JpaRepository<WarehouseEntity, Long> {
        boolean existsByCode(String code);
    }
    public interface ZoneRepo extends JpaRepository<WarehouseZoneEntity, Long> {}
    public interface AisleRepo extends JpaRepository<WarehouseAisleEntity, Long> {}
    public interface RackRepo extends JpaRepository<WarehouseRackEntity, Long> {}
    public interface BinRepo extends JpaRepository<WarehouseBinEntity, Long> {
        List<WarehouseBinEntity> findByWarehouseId(Long warehouseId);
    }
    public interface CategoryRepo extends JpaRepository<CategoryEntity, Long> {
        boolean existsByName(String name);
    }
    public interface ProductRepo extends JpaRepository<ProductEntity, Long> {
        boolean existsBySku(String sku);
        boolean existsByBarcode(String barcode);
        List<ProductEntity> findByCategoryId(Long categoryId);
    }
    public interface SupplierRepo extends JpaRepository<SupplierEntity, Long> {}
    public interface CustomerRepo extends JpaRepository<CustomerEntity, Long> {}
    public interface InventoryRepo extends JpaRepository<InventoryEntity, Long> {
        Optional<InventoryEntity> findByWarehouseIdAndProductId(Long warehouseId, Long productId);
        List<InventoryEntity> findByWarehouseId(Long warehouseId);
    }
    public interface MovementRepo extends JpaRepository<InventoryMovementEntity, Long> {
        boolean existsByProductId(Long productId);
        List<InventoryMovementEntity> findTop30ByOrderByCreatedAtDesc();
    }
    public interface PoRepo extends JpaRepository<PurchaseOrderEntity, Long> {
        List<PurchaseOrderEntity> findAllByOrderByCreatedAtDesc();
    }
    public interface PoItemRepo extends JpaRepository<PurchaseOrderItemEntity, Long> {
        List<PurchaseOrderItemEntity> findByPurchaseOrderId(Long poId);
        boolean existsByProductId(Long productId);
    }
    public interface GrnRepo extends JpaRepository<GoodsReceiptEntity, Long> {}
    public interface GrnItemRepo extends JpaRepository<GoodsReceiptItemEntity, Long> {}
    public interface TransferRepo extends JpaRepository<StockTransferEntity, Long> {
        List<StockTransferEntity> findAllByOrderByCreatedAtDesc();
    }
    public interface TransferItemRepo extends JpaRepository<StockTransferItemEntity, Long> {
        List<StockTransferItemEntity> findByStockTransferId(Long transferId);
    }
    public interface SalesOrderRepo extends JpaRepository<SalesOrderEntity, Long> {
        List<SalesOrderEntity> findAllByOrderByCreatedAtDesc();
    }
    public interface SalesOrderItemRepo extends JpaRepository<SalesOrderItemEntity, Long> {
        List<SalesOrderItemEntity> findBySalesOrderId(Long salesOrderId);
        boolean existsByProductId(Long productId);
    }
    public interface ReservationRepo extends JpaRepository<StockReservationEntity, Long> {
        List<StockReservationEntity> findBySalesOrderIdAndReleasedFalse(Long salesOrderId);
    }
    public interface PickingRepo extends JpaRepository<PickingTaskEntity, Long> {}
    public interface PackingRepo extends JpaRepository<PackingRecordEntity, Long> {}
    public interface ShipmentRepo extends JpaRepository<ShipmentEntity, Long> {}
    public interface ReturnRepo extends JpaRepository<ReturnEntity, Long> {}
    public interface ReturnItemRepo extends JpaRepository<ReturnItemEntity, Long> {}
    public interface AuditRepo extends JpaRepository<AuditLogEntity, Long> {
        List<AuditLogEntity> findTop40ByOrderByCreatedAtDesc();
    }
}
