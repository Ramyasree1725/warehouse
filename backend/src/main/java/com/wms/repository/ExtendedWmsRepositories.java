package com.wms.repository;

import com.wms.entity.BatchLotAndSerialEntities.*;
import com.wms.entity.SlottingAndAutomationEntities.*;
import com.wms.entity.WarehouseBillingEntities.*;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * JPA repositories for 3PL storage billing, labor shifts, shipment tracking events,
 * compliance checklists, automation rules, and lot/serial traceability.
 */
public class ExtendedWmsRepositories {

    public interface StorageFeePolicyRepo extends JpaRepository<StorageFeePolicyEntity, Long> {
        Optional<StorageFeePolicyEntity> findByWarehouseId(Long warehouseId);
    }

    public interface WarehouseInvoiceRepo extends JpaRepository<WarehouseInvoiceEntity, Long> {
        List<WarehouseInvoiceEntity> findAllByOrderByCreatedAtDesc();
    }

    public interface BillingLineItemRepo extends JpaRepository<BillingLineItemEntity, Long> {
        List<BillingLineItemEntity> findByInvoiceId(Long invoiceId);
    }

    public interface LaborShiftLogRepo extends JpaRepository<LaborShiftLogEntity, Long> {
        List<LaborShiftLogEntity> findAllByOrderByShiftDateDesc();
        List<LaborShiftLogEntity> findByWarehouseId(Long warehouseId);
    }

    public interface ShipmentTrackingEventRepo extends JpaRepository<ShipmentTrackingEventEntity, Long> {
        List<ShipmentTrackingEventEntity> findByTrackingNumberOrderByOccurredAtAsc(String trackingNumber);
        List<ShipmentTrackingEventEntity> findTop50ByOrderByOccurredAtDesc();
    }

    public interface ComplianceAuditChecklistRepo extends JpaRepository<ComplianceAuditChecklistEntity, Long> {
        List<ComplianceAuditChecklistEntity> findAllByOrderByAuditedAtDesc();
    }

    public interface AutomationRuleRepo extends JpaRepository<AutomationRuleEntity, Long> {
        Optional<AutomationRuleEntity> findByRuleCode(String ruleCode);
    }

    public interface LotTraceabilityRepo extends JpaRepository<LotTraceabilityEntity, Long> {
        Optional<LotTraceabilityEntity> findByLotNumber(String lotNumber);
        List<LotTraceabilityEntity> findAllByOrderByCreatedAtDesc();
    }

    public interface SerialNumberUnitRepo extends JpaRepository<SerialNumberUnitEntity, Long> {
        Optional<SerialNumberUnitEntity> findBySerialNumber(String serialNumber);
        List<SerialNumberUnitEntity> findByLotNumber(String lotNumber);
    }

    public interface RecallNoticeRepo extends JpaRepository<RecallNoticeEntity, Long> {
        List<RecallNoticeEntity> findAllByOrderByIssuedAtDesc();
    }
}
