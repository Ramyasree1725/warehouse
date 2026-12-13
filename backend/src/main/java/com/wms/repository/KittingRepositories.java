package com.wms.repository;

import com.wms.entity.KittingEntities.*;
import com.wms.enums.KittingEnums.BomStatus;
import com.wms.enums.KittingEnums.KittingWorkOrderStatus;
import com.wms.enums.KittingEnums.VasTaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Spring Data JPA repositories for Kitting BOMs, components, work orders, and VAS tasks.
 */
public class KittingRepositories {

    public interface KitBomDefinitionRepo extends JpaRepository<KitBomDefinitionEntity, Long> {
        boolean existsByBomCode(String bomCode);
        List<KitBomDefinitionEntity> findByStatus(BomStatus status);
        List<KitBomDefinitionEntity> findAllByOrderByCreatedAtDesc();
    }

    public interface KitBomComponentRepo extends JpaRepository<KitBomComponentEntity, Long> {
        List<KitBomComponentEntity> findByBomId(Long bomId);
    }

    public interface KittingWorkOrderRepo extends JpaRepository<KittingWorkOrderEntity, Long> {
        List<KittingWorkOrderEntity> findAllByOrderByCreatedAtDesc();
        List<KittingWorkOrderEntity> findByStatusIn(List<KittingWorkOrderStatus> statuses);
    }

    public interface VasServiceTaskRepo extends JpaRepository<VasServiceTaskEntity, Long> {
        List<VasServiceTaskEntity> findAllByOrderByCreatedAtDesc();
        List<VasServiceTaskEntity> findByStatus(VasTaskStatus status);
    }
}
