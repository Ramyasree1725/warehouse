package com.wms;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ExtendedEnterpriseIntegrationTest {

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper mapper;

    private String loginAs(String email) throws Exception {
        MvcResult r = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"Wms@1234\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return mapper.readTree(r.getResponse().getContentAsString())
                .path("data").path("accessToken").asText();
    }

    @Test
    void executesBillingLaborTrackingComplianceAndTraceabilityFlows() throws Exception {
        String adminTok = loginAs("superadmin@wms.demo");
        String staffTok = loginAs("staff@wms.demo");
        String mgrTok = loginAs("whmanager@wms.demo");

        // 1. Billing fee policy & invoice lifecycle
        mvc.perform(put("/api/v1/billing/fee-policies")
                        .header("Authorization", "Bearer " + staffTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"warehouseId\":1,\"dailyUnitRate\":0.75,\"inboundHandlingFee\":3.0,\"outboundPickFee\":4.0,\"taxRatePercent\":18.0}"))
                .andExpect(status().isForbidden());

        mvc.perform(put("/api/v1/billing/fee-policies")
                        .header("Authorization", "Bearer " + mgrTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"warehouseId\":1,\"dailyUnitRate\":0.75,\"inboundHandlingFee\":3.0,\"outboundPickFee\":4.0,\"taxRatePercent\":18.0}"))
                .andExpect(status().isOk());

        MvcResult invRes = mvc.perform(post("/api/v1/billing/invoices")
                        .header("Authorization", "Bearer " + mgrTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"warehouseId\":1,\"periodStart\":\"2026-12-01\",\"periodEnd\":\"2026-12-10\",\"inboundTransactions\":5,\"outboundTransactions\":8}"))
                .andExpect(status().isCreated())
                .andReturn();
        long invId = mapper.readTree(invRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        mvc.perform(get("/api/v1/billing/invoices/" + invId).header("Authorization", "Bearer " + adminTok))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items").isArray());

        mvc.perform(patch("/api/v1/billing/invoices/" + invId + "/pay").header("Authorization", "Bearer " + mgrTok))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PAID"));

        // 2. Labor shifts
        mvc.perform(post("/api/v1/labor/shifts")
                        .header("Authorization", "Bearer " + staffTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"warehouseId\":1,\"staffEmail\":\"staff@wms.demo\",\"taskArea\":\"PICKING\",\"hoursWorked\":8.0,\"unitsProcessed\":320,\"errorCount\":1}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.unitsPerHour").value(40.0));

        mvc.perform(get("/api/v1/labor/summary").header("Authorization", "Bearer " + adminTok))
                .andExpect(status().isOk());

        // 3. Shipment tracking milestones, compliance checklists & automation rules
        mvc.perform(post("/api/v1/tracking/events")
                        .header("Authorization", "Bearer " + staffTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"trackingNumber\":\"TRK-INT-100\",\"milestone\":\"HUB_SCAN\",\"facilityLocation\":\"Hyderabad Hub\",\"remarks\":\"Sorted onto linehaul\"}"))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/v1/tracking/TRK-INT-100").header("Authorization", "Bearer " + adminTok))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].milestone").value("HUB_SCAN"));

        mvc.perform(post("/api/v1/compliance/checklists")
                        .header("Authorization", "Bearer " + mgrTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"warehouseId\":1,\"auditDomain\":\"COLD_CHAIN\",\"title\":\"ISO-9001 Dock Audit\",\"scorePercent\":94,\"findings\":\"All seals verified\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.passed").value(true));

        MvcResult ruleRes = mvc.perform(put("/api/v1/automation/rules")
                        .header("Authorization", "Bearer " + adminTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ruleCode\":\"RULE-LOW-1\",\"name\":\"Auto Alert on Low ATP\",\"triggerEvent\":\"STOCK_ADJUSTED\",\"conditionExpr\":\"atp <= reorderPoint\",\"actionType\":\"RAISE_ALERT\",\"enabled\":true}"))
                .andExpect(status().isOk())
                .andReturn();
        long ruleId = mapper.readTree(ruleRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        mvc.perform(post("/api/v1/automation/rules/" + ruleId + "/execute").header("Authorization", "Bearer " + mgrTok))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.executionCount").value(1));

        // 4. Lot & Serial Traceability + Product Recall
        mvc.perform(post("/api/v1/traceability/lots")
                        .header("Authorization", "Bearer " + staffTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lotNumber\":\"LOT-INT-2026\",\"warehouseId\":1,\"productId\":1,\"supplierId\":1,\"receivedQty\":2,\"serialNumbers\":[\"SN-INT-01\",\"SN-INT-02\"]}"))
                .andExpect(status().isCreated());

        mvc.perform(post("/api/v1/traceability/serials/allocate")
                        .header("Authorization", "Bearer " + staffTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"serialNumber\":\"SN-INT-01\",\"salesOrderId\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.state").value("ALLOCATED"));

        mvc.perform(post("/api/v1/traceability/recalls")
                        .header("Authorization", "Bearer " + mgrTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lotNumber\":\"LOT-INT-2026\",\"severity\":\"CRITICAL\",\"reason\":\"Packaging seal defect\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("OPEN"));

        mvc.perform(get("/api/v1/traceability/lots/LOT-INT-2026").header("Authorization", "Bearer " + adminTok))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.lot.status").value("RECALLED"));
    }
}
