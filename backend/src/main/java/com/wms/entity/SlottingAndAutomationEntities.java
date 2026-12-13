package com.wms.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Entities supporting granular shipment tracking milestones, warehouse compliance
 * inspection checklists, and configurable WMS automation rules.
 */
public class SlottingAndAutomationEntities {

    @Entity(name = "ShipmentTrackingEvent")
    @Table(name = "shipment_tracking_events")
    public static class ShipmentTrackingEventEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "tracking_number", nullable = false, length = 80)
        private String trackingNumber;

        @Column(name = "sales_order_id")
        private Long salesOrderId;

        @Column(name = "milestone", nullable = false, length = 50)
        private String milestone;

        @Column(name = "facility_location", nullable = false, length = 150)
        private String facilityLocation;

        @Column(name = "remarks", length = 300)
        private String remarks;

        @Column(name = "recorded_by", length = 150)
        private String recordedBy;

        @Column(name = "occurred_at", nullable = false)
        private LocalDateTime occurredAt = LocalDateTime.now();

        public Long getId() { return id; }
        public String getTrackingNumber() { return trackingNumber; }
        public void setTrackingNumber(String trackingNumber) { this.trackingNumber = trackingNumber; }
        public Long getSalesOrderId() { return salesOrderId; }
        public void setSalesOrderId(Long salesOrderId) { this.salesOrderId = salesOrderId; }
        public String getMilestone() { return milestone; }
        public void setMilestone(String milestone) { this.milestone = milestone; }
        public String getFacilityLocation() { return facilityLocation; }
        public void setFacilityLocation(String facilityLocation) { this.facilityLocation = facilityLocation; }
        public String getRemarks() { return remarks; }
        public void setRemarks(String remarks) { this.remarks = remarks; }
        public String getRecordedBy() { return recordedBy; }
        public void setRecordedBy(String recordedBy) { this.recordedBy = recordedBy; }
        public LocalDateTime getOccurredAt() { return occurredAt; }
        public void setOccurredAt(LocalDateTime occurredAt) { this.occurredAt = occurredAt; }
    }

    @Entity(name = "ComplianceAuditChecklist")
    @Table(name = "compliance_audit_checklists")
    public static class ComplianceAuditChecklistEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "checklist_code", nullable = false, unique = true, length = 60)
        private String checklistCode;

        @Column(name = "warehouse_id", nullable = false)
        private Long warehouseId;

        @Column(name = "audit_domain", nullable = false, length = 60)
        private String auditDomain;

        @Column(name = "title", nullable = false, length = 180)
        private String title;

        @Column(name = "score_percent", nullable = false)
        private Integer scorePercent = 100;

        @Column(name = "passed", nullable = false)
        private Boolean passed = true;

        @Column(name = "findings", length = 500)
        private String findings;

        @Column(name = "auditor_email", length = 150)
        private String auditorEmail;

        @Column(name = "audited_at", nullable = false)
        private LocalDateTime auditedAt = LocalDateTime.now();

        public Long getId() { return id; }
        public String getChecklistCode() { return checklistCode; }
        public void setChecklistCode(String checklistCode) { this.checklistCode = checklistCode; }
        public Long getWarehouseId() { return warehouseId; }
        public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }
        public String getAuditDomain() { return auditDomain; }
        public void setAuditDomain(String auditDomain) { this.auditDomain = auditDomain; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public Integer getScorePercent() { return scorePercent; }
        public void setScorePercent(Integer scorePercent) { this.scorePercent = scorePercent; }
        public Boolean getPassed() { return passed; }
        public void setPassed(Boolean passed) { this.passed = passed; }
        public String getFindings() { return findings; }
        public void setFindings(String findings) { this.findings = findings; }
        public String getAuditorEmail() { return auditorEmail; }
        public void setAuditorEmail(String auditorEmail) { this.auditorEmail = auditorEmail; }
        public LocalDateTime getAuditedAt() { return auditedAt; }
        public void setAuditedAt(LocalDateTime auditedAt) { this.auditedAt = auditedAt; }
    }

    @Entity(name = "AutomationRule")
    @Table(name = "automation_rules")
    public static class AutomationRuleEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "rule_code", nullable = false, unique = true, length = 60)
        private String ruleCode;

        @Column(name = "name", nullable = false, length = 150)
        private String name;

        @Column(name = "trigger_event", nullable = false, length = 60)
        private String triggerEvent;

        @Column(name = "condition_expr", nullable = false, length = 255)
        private String conditionExpr;

        @Column(name = "action_type", nullable = false, length = 60)
        private String actionType;

        @Column(name = "enabled", nullable = false)
        private Boolean enabled = true;

        @Column(name = "execution_count", nullable = false)
        private Long executionCount = 0L;

        @Column(name = "updated_by", length = 150)
        private String updatedBy;

        @Column(name = "updated_at", nullable = false)
        private LocalDateTime updatedAt = LocalDateTime.now();

        public Long getId() { return id; }
        public String getRuleCode() { return ruleCode; }
        public void setRuleCode(String ruleCode) { this.ruleCode = ruleCode; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getTriggerEvent() { return triggerEvent; }
        public void setTriggerEvent(String triggerEvent) { this.triggerEvent = triggerEvent; }
        public String getConditionExpr() { return conditionExpr; }
        public void setConditionExpr(String conditionExpr) { this.conditionExpr = conditionExpr; }
        public String getActionType() { return actionType; }
        public void setActionType(String actionType) { this.actionType = actionType; }
        public Boolean getEnabled() { return enabled; }
        public void setEnabled(Boolean enabled) { this.enabled = enabled; }
        public Long getExecutionCount() { return executionCount; }
        public void setExecutionCount(Long executionCount) { this.executionCount = executionCount; }
        public String getUpdatedBy() { return updatedBy; }
        public void setUpdatedBy(String updatedBy) { this.updatedBy = updatedBy; }
        public LocalDateTime getUpdatedAt() { return updatedAt; }
        public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    }
}
