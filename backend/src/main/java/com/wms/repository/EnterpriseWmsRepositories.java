package com.wms.repository;

import com.wms.entity.CycleCountEntities.*;
import com.wms.entity.PlanningAndQualityEntities.*;
import com.wms.entity.WaveFulfillmentEntities.*;
import com.wms.entity.YardAndDockEntities.*;
import com.wms.enums.CycleCountStatus;
import com.wms.enums.DockAppointmentStatus;
import com.wms.enums.QualityHoldStatus;
import com.wms.enums.WaveStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repositories for enterprise cycle counting, wave fulfillment,
 * yard/dock scheduling, quality holds, reorder policies, alerts, and scorecards.
 */
public class EnterpriseWmsRepositories {

    public interface CycleCountPlanRepo extends JpaRepository<CycleCountPlanEntity, Long> {
        List<CycleCountPlanEntity> findAllByOrderByCreatedAtDesc();
        List<CycleCountPlanEntity> findByWarehouseIdAndStatus(Long warehouseId, CycleCountStatus status);
        boolean existsByPlanCode(String planCode);
    }

    public interface CycleCountLineRepo extends JpaRepository<CycleCountLineEntity, Long> {
        List<CycleCountLineEntity> findByPlanId(Long planId);
    }

    public interface PickWaveRepo extends JpaRepository<PickWaveEntity, Long> {
        List<PickWaveEntity> findAllByOrderByCreatedAtDesc();
        List<PickWaveEntity> findByStatus(WaveStatus status);
    }

    public interface PickWaveLineRepo extends JpaRepository<PickWaveLineEntity, Long> {
        List<PickWaveLineEntity> findByWaveId(Long waveId);
    }

    public interface PutawayTaskRepo extends JpaRepository<PutawayTaskEntity, Long> {
        List<PutawayTaskEntity> findAllByOrderByCreatedAtDesc();
        List<PutawayTaskEntity> findByWarehouseId(Long warehouseId);
    }

    public interface DockDoorRepo extends JpaRepository<DockDoorEntity, Long> {
        List<DockDoorEntity> findByWarehouseId(Long warehouseId);
        boolean existsByDoorCode(String doorCode);
    }

    public interface DockAppointmentRepo extends JpaRepository<DockAppointmentEntity, Long> {
        List<DockAppointmentEntity> findAllByOrderByWindowStartDesc();
        List<DockAppointmentEntity> findByDockDoorIdAndStatusNotInAndWindowStartLessThanAndWindowEndGreaterThan(
                Long dockDoorId, List<DockAppointmentStatus> excludedStatuses,
                LocalDateTime windowEnd, LocalDateTime windowStart);
    }

    public interface CarrierManifestRepo extends JpaRepository<CarrierManifestEntity, Long> {
        List<CarrierManifestEntity> findAllByOrderByCreatedAtDesc();
    }

    public interface ReorderPolicyRepo extends JpaRepository<ReorderPolicyEntity, Long> {
        Optional<ReorderPolicyEntity> findByWarehouseIdAndProductId(Long warehouseId, Long productId);
        List<ReorderPolicyEntity> findByWarehouseId(Long warehouseId);
    }

    public interface QualityHoldRepo extends JpaRepository<QualityHoldEntity, Long> {
        List<QualityHoldEntity> findAllByOrderByCreatedAtDesc();
        List<QualityHoldEntity> findByStatus(QualityHoldStatus status);
    }

    public interface OperationalAlertRepo extends JpaRepository<OperationalAlertEntity, Long> {
        List<OperationalAlertEntity> findAllByOrderByCreatedAtDesc();
        List<OperationalAlertEntity> findByResolvedFalseOrderByCreatedAtDesc();
        Optional<OperationalAlertEntity> findByAlertCode(String alertCode);
    }

    public interface SupplierScorecardRepo extends JpaRepository<SupplierScorecardEntity, Long> {
        Optional<SupplierScorecardEntity> findBySupplierId(Long supplierId);
        List<SupplierScorecardEntity> findAllByOrderByCompositeScoreDesc();
    }
}
