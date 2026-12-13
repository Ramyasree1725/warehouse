package com.wms.repository;

import com.wms.entity.CrossDockEntities.*;
import com.wms.enums.CrossDockEnums.CrossDockOrderStatus;
import com.wms.enums.CrossDockEnums.CrossDockTaskStatus;
import com.wms.enums.CrossDockEnums.StagingLaneStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repositories for Cross-Dock staging lanes, orders, lines, and transfer tasks.
 */
public class CrossDockRepositories {

    public interface StagingLaneRepo extends JpaRepository<StagingLaneEntity, Long> {
        boolean existsByLaneCode(String laneCode);
        List<StagingLaneEntity> findByWarehouseIdOrderByLaneCodeAsc(Long warehouseId);
        List<StagingLaneEntity> findByWarehouseIdAndStatus(Long warehouseId, StagingLaneStatus status);
        Optional<StagingLaneEntity> findByLaneCode(String laneCode);
    }

    public interface CrossDockOrderRepo extends JpaRepository<CrossDockOrderEntity, Long> {
        boolean existsByOrderCode(String orderCode);
        List<CrossDockOrderEntity> findAllByOrderByCreatedAtDesc();
        List<CrossDockOrderEntity> findByWarehouseIdOrderByCreatedAtDesc(Long warehouseId);
        List<CrossDockOrderEntity> findByStatus(CrossDockOrderStatus status);
    }

    public interface CrossDockLineRepo extends JpaRepository<CrossDockLineEntity, Long> {
        List<CrossDockLineEntity> findByCrossDockOrderId(Long crossDockOrderId);
    }

    public interface CrossDockTransferTaskRepo extends JpaRepository<CrossDockTransferTaskEntity, Long> {
        List<CrossDockTransferTaskEntity> findByCrossDockOrderIdOrderByCreatedAtAsc(Long crossDockOrderId);
        List<CrossDockTransferTaskEntity> findByStatus(CrossDockTaskStatus status);
        boolean existsByTaskCode(String taskCode);
    }
}
