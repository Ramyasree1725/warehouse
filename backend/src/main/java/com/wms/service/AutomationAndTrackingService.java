package com.wms.service;

import com.wms.dto.ExtendedEnterpriseDtos.*;
import com.wms.entity.SlottingAndAutomationEntities.*;
import com.wms.exception.WmsExceptions.ResourceNotFoundException;
import com.wms.repository.ExtendedWmsRepositories.*;
import com.wms.repository.WmsRepositories.WarehouseRepo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Manages shipment milestone tracking events, warehouse compliance audit checklists,
 * and event-driven automation rules.
 */
@Service
public class AutomationAndTrackingService {

    private static final AtomicLong CHK_SEQ = new AtomicLong(10000);

    private final ShipmentTrackingEventRepo trackingRepo;
    private final ComplianceAuditChecklistRepo checklistRepo;
    private final AutomationRuleRepo ruleRepo;
    private final WarehouseRepo warehouseRepo;
    private final WmsCoreService coreService;

    public AutomationAndTrackingService(
            ShipmentTrackingEventRepo trackingRepo,
            ComplianceAuditChecklistRepo checklistRepo,
            AutomationRuleRepo ruleRepo,
            WarehouseRepo warehouseRepo,
            WmsCoreService coreService) {
        this.trackingRepo = trackingRepo;
        this.checklistRepo = checklistRepo;
        this.ruleRepo = ruleRepo;
        this.warehouseRepo = warehouseRepo;
        this.coreService = coreService;
    }

    public List<ShipmentTrackingEventEntity> listRecentTrackingEvents() {
        return trackingRepo.findTop50ByOrderByOccurredAtDesc();
    }

    public List<ShipmentTrackingEventEntity> getTrackingTimeline(String trackingNumber) {
        return trackingRepo.findByTrackingNumberOrderByOccurredAtAsc(trackingNumber.trim());
    }

    @Transactional
    public ShipmentTrackingEventEntity recordTrackingEvent(RecordTrackingEventRequest req, String actor) {
        ShipmentTrackingEventEntity event = new ShipmentTrackingEventEntity();
        event.setTrackingNumber(req.trackingNumber().trim());
        event.setSalesOrderId(req.salesOrderId());
        event.setMilestone(req.milestone().trim().toUpperCase());
        event.setFacilityLocation(req.facilityLocation().trim());
        event.setRemarks(req.remarks());
        event.setRecordedBy(actor);
        trackingRepo.save(event);

        coreService.recordAudit(actor, "TRACKING_EVENT_RECORDED", "ShipmentTrackingEvent",
                String.valueOf(event.getId()), event.getTrackingNumber() + " -> " + event.getMilestone());
        return event;
    }

    public List<ComplianceAuditChecklistEntity> listChecklists() {
        return checklistRepo.findAllByOrderByAuditedAtDesc();
    }

    @Transactional
    public ComplianceAuditChecklistEntity createChecklist(CreateComplianceChecklistRequest req, String actor) {
        warehouseRepo.findById(req.warehouseId())
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found: " + req.warehouseId()));

        ComplianceAuditChecklistEntity checklist = new ComplianceAuditChecklistEntity();
        checklist.setChecklistCode("COMP-" + CHK_SEQ.incrementAndGet());
        checklist.setWarehouseId(req.warehouseId());
        checklist.setAuditDomain(req.auditDomain().trim().toUpperCase());
        checklist.setTitle(req.title().trim());
        checklist.setScorePercent(req.scorePercent());
        checklist.setPassed(req.scorePercent() >= 80);
        checklist.setFindings(req.findings());
        checklist.setAuditorEmail(actor);
        checklistRepo.save(checklist);

        coreService.recordAudit(actor, "COMPLIANCE_AUDIT_LOGGED", "ComplianceAuditChecklist",
                String.valueOf(checklist.getId()), checklist.getChecklistCode() + " score=" + req.scorePercent());
        return checklist;
    }

    public List<AutomationRuleEntity> listRules() {
        return ruleRepo.findAll();
    }

    @Transactional
    public AutomationRuleEntity upsertRule(UpsertAutomationRuleRequest req, String actor) {
        String code = req.ruleCode().trim().toUpperCase();
        AutomationRuleEntity rule = ruleRepo.findByRuleCode(code).orElseGet(AutomationRuleEntity::new);
        rule.setRuleCode(code);
        rule.setName(req.name().trim());
        rule.setTriggerEvent(req.triggerEvent().trim().toUpperCase());
        rule.setConditionExpr(req.conditionExpr().trim());
        rule.setActionType(req.actionType().trim().toUpperCase());
        rule.setEnabled(req.enabled() == null || req.enabled());
        rule.setUpdatedBy(actor);
        rule.setUpdatedAt(LocalDateTime.now());
        ruleRepo.save(rule);

        coreService.recordAudit(actor, "AUTOMATION_RULE_SAVED", "AutomationRule",
                String.valueOf(rule.getId()), code);
        return rule;
    }

    @Transactional
    public AutomationRuleEntity triggerRuleExecution(Long ruleId, String actor) {
        AutomationRuleEntity rule = ruleRepo.findById(ruleId)
                .orElseThrow(() -> new ResourceNotFoundException("Automation rule not found: " + ruleId));
        rule.setExecutionCount(rule.getExecutionCount() + 1);
        rule.setUpdatedBy(actor);
        rule.setUpdatedAt(LocalDateTime.now());
        ruleRepo.save(rule);

        coreService.recordAudit(actor, "AUTOMATION_RULE_EXECUTED", "AutomationRule",
                String.valueOf(ruleId), rule.getRuleCode() + " count=" + rule.getExecutionCount());
        return rule;
    }
}
