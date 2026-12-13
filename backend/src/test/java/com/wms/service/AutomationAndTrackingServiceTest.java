package com.wms.service;

import com.wms.dto.ExtendedEnterpriseDtos.CreateComplianceChecklistRequest;
import com.wms.dto.ExtendedEnterpriseDtos.RecordTrackingEventRequest;
import com.wms.dto.ExtendedEnterpriseDtos.UpsertAutomationRuleRequest;
import com.wms.entity.IdentityEntities.WarehouseEntity;
import com.wms.entity.SlottingAndAutomationEntities.AutomationRuleEntity;
import com.wms.entity.SlottingAndAutomationEntities.ComplianceAuditChecklistEntity;
import com.wms.entity.SlottingAndAutomationEntities.ShipmentTrackingEventEntity;
import com.wms.repository.ExtendedWmsRepositories.AutomationRuleRepo;
import com.wms.repository.ExtendedWmsRepositories.ComplianceAuditChecklistRepo;
import com.wms.repository.ExtendedWmsRepositories.ShipmentTrackingEventRepo;
import com.wms.repository.WmsRepositories.WarehouseRepo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AutomationAndTrackingServiceTest {

    @Mock private ShipmentTrackingEventRepo trackingRepo;
    @Mock private ComplianceAuditChecklistRepo checklistRepo;
    @Mock private AutomationRuleRepo ruleRepo;
    @Mock private WarehouseRepo warehouseRepo;
    @Mock private WmsCoreService coreService;

    private AutomationAndTrackingService service;

    @BeforeEach
    void setUp() {
        service = new AutomationAndTrackingService(trackingRepo, checklistRepo, ruleRepo, warehouseRepo, coreService);
    }

    @Test
    void recordsTrackingMilestoneAndEvaluatesComplianceThreshold() {
        when(trackingRepo.save(any())).thenAnswer(a -> {
            ShipmentTrackingEventEntity e = a.getArgument(0);
            ReflectionTestUtils.setField(e, "id", 1L);
            return e;
        });

        ShipmentTrackingEventEntity ev = service.recordTrackingEvent(
                new RecordTrackingEventRequest("TRK-555", 10L, "out_for_delivery", "Bengaluru Hub", "Out with courier"),
                "staff@wms.demo"
        );
        assertThat(ev.getMilestone()).isEqualTo("OUT_FOR_DELIVERY");

        when(warehouseRepo.findById(1L)).thenReturn(Optional.of(new WarehouseEntity()));
        when(checklistRepo.save(any())).thenAnswer(a -> {
            ComplianceAuditChecklistEntity c = a.getArgument(0);
            ReflectionTestUtils.setField(c, "id", 2L);
            return c;
        });

        ComplianceAuditChecklistEntity failedAudit = service.createChecklist(
                new CreateComplianceChecklistRequest(1L, "safety", "Aisle clearance check", 72, "Blocked exit"),
                "mgr@wms.demo"
        );
        assertThat(failedAudit.getPassed()).isFalse();
        assertThat(failedAudit.getAuditDomain()).isEqualTo("SAFETY");
    }

    @Test
    void upsertsAndIncrementsAutomationRuleExecutionCount() {
        when(ruleRepo.findByRuleCode("RULE-9")).thenReturn(Optional.empty());
        when(ruleRepo.save(any())).thenAnswer(a -> {
            AutomationRuleEntity r = a.getArgument(0);
            ReflectionTestUtils.setField(r, "id", 9L);
            return r;
        });

        AutomationRuleEntity rule = service.upsertRule(
                new UpsertAutomationRuleRequest("rule-9", "Auto Replenish", "low_stock", "atp < 10", "draft_po", true),
                "admin@wms.demo"
        );
        assertThat(rule.getRuleCode()).isEqualTo("RULE-9");
        assertThat(rule.getExecutionCount()).isZero();

        when(ruleRepo.findById(9L)).thenReturn(Optional.of(rule));
        AutomationRuleEntity executed = service.triggerRuleExecution(9L, "mgr@wms.demo");
        assertThat(executed.getExecutionCount()).isEqualTo(1L);
    }
}
