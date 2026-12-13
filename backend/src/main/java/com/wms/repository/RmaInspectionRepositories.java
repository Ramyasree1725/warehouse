package com.wms.repository;

import com.wms.entity.RmaInspectionEntities.*;
import com.wms.enums.RmaInspectionEnums.RefurbishmentStatus;
import com.wms.enums.RmaInspectionEnums.VendorClaimStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Spring Data JPA repositories for RMA inspection orders, items, refurbishments, and vendor claims.
 */
public class RmaInspectionRepositories {

    public interface RmaInspectionOrderRepo extends JpaRepository<RmaInspectionOrderEntity, Long> {
        List<RmaInspectionOrderEntity> findAllByOrderByCreatedAtDesc();
    }

    public interface RmaInspectionItemRepo extends JpaRepository<RmaInspectionItemEntity, Long> {
        List<RmaInspectionItemEntity> findByRmaOrderId(Long rmaOrderId);
    }

    public interface RefurbishmentWorkOrderRepo extends JpaRepository<RefurbishmentWorkOrderEntity, Long> {
        List<RefurbishmentWorkOrderEntity> findByRmaOrderIdOrderByCreatedAtDesc(Long rmaOrderId);
        List<RefurbishmentWorkOrderEntity> findByStatusIn(List<RefurbishmentStatus> statuses);
        List<RefurbishmentWorkOrderEntity> findAllByOrderByCreatedAtDesc();
    }

    public interface VendorRecoveryClaimRepo extends JpaRepository<VendorRecoveryClaimEntity, Long> {
        List<VendorRecoveryClaimEntity> findByRmaOrderIdOrderByCreatedAtDesc(Long rmaOrderId);
        List<VendorRecoveryClaimEntity> findByStatusIn(List<VendorClaimStatus> statuses);
        List<VendorRecoveryClaimEntity> findAllByOrderByCreatedAtDesc();
    }
}
