package com.wms;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class EnterpriseOperationsIntegrationTest {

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
    void enforcesAuthAndExecutesEnterpriseWorkflowsEndToEnd() throws Exception {
        // 1. Unauthenticated requests rejected with 401
        mvc.perform(get("/api/v1/analytics/abc")).andExpect(status().isUnauthorized());

        String adminTok = loginAs("superadmin@wms.demo");
        String staffTok = loginAs("staff@wms.demo");
        String mgrTok = loginAs("whmanager@wms.demo");
        String invTok = loginAs("inventory@wms.demo");

        // 2. RBAC: staff cannot create cycle count plan or dock door
        mvc.perform(post("/api/v1/cycle-counts")
                        .header("Authorization", "Bearer " + staffTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"warehouseId\":1,\"productIds\":[4]}"))
                .andExpect(status().isForbidden());

        // 3. Cycle Count Plan -> Submit -> Reconcile
        MvcResult ccCreate = mvc.perform(post("/api/v1/cycle-counts")
                        .header("Authorization", "Bearer " + invTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"warehouseId\":1,\"zoneCode\":\"Z-1\",\"assignedCounter\":\"staff@wms.demo\",\"productIds\":[4],\"notes\":\"Quarterly audit\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long planId = mapper.readTree(ccCreate.getResponse().getContentAsString()).path("data").path("id").asLong();

        MvcResult ccDetails = mvc.perform(get("/api/v1/cycle-counts/" + planId)
                        .header("Authorization", "Bearer " + staffTok))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode lines = mapper.readTree(ccDetails.getResponse().getContentAsString()).path("data").path("lines");
        assertThat(lines.size()).isEqualTo(1);
        long lineId = lines.get(0).path("id").asLong();
        int expectedQty = lines.get(0).path("expectedQty").asInt();

        mvc.perform(post("/api/v1/cycle-counts/" + planId + "/submit")
                        .header("Authorization", "Bearer " + staffTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lines\":[{\"lineId\":" + lineId + ",\"countedQty\":" + expectedQty + ",\"discrepancyReason\":\"Matched\"}]}"))
                .andExpect(status().isOk());

        mvc.perform(patch("/api/v1/cycle-counts/" + planId + "/reconcile")
                        .header("Authorization", "Bearer " + mgrTok))
                .andExpect(status().isOk());

        // 4. Dock Door + Overlapping Appointment Guard + Manifest Dispatch
        MvcResult doorRes = mvc.perform(post("/api/v1/dock-doors")
                        .header("Authorization", "Bearer " + mgrTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"warehouseId\":1,\"doorCode\":\"DOCK-INT-01\",\"doorType\":\"BOTH\",\"supportsReefer\":true}"))
                .andExpect(status().isCreated())
                .andReturn();
        long doorId = mapper.readTree(doorRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        String apptPayload = "{\"dockDoorId\":" + doorId + ",\"direction\":\"INBOUND\",\"carrierName\":\"BlueDart Freight\",\"trailerNumber\":\"TRL-99\",\"windowStart\":\"2026-12-20T09:00:00\",\"windowEnd\":\"2026-12-20T11:00:00\"}";
        MvcResult apptRes = mvc.perform(post("/api/v1/dock-appointments")
                        .header("Authorization", "Bearer " + mgrTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(apptPayload))
                .andExpect(status().isCreated())
                .andReturn();
        long apptId = mapper.readTree(apptRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        // Overlapping window must return 409 Conflict
        mvc.perform(post("/api/v1/dock-appointments")
                        .header("Authorization", "Bearer " + mgrTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(apptPayload))
                .andExpect(status().isConflict());

        mvc.perform(patch("/api/v1/dock-appointments/" + apptId + "/status?status=COMPLETED")
                        .header("Authorization", "Bearer " + staffTok))
                .andExpect(status().isOk());

        MvcResult manRes = mvc.perform(post("/api/v1/manifests")
                        .header("Authorization", "Bearer " + staffTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"warehouseId\":1,\"carrierName\":\"BlueDart Freight\",\"vehicleNumber\":\"TS09AB1234\",\"shipmentCount\":4,\"totalWeightKg\":125.50}"))
                .andExpect(status().isCreated())
                .andReturn();
        long manId = mapper.readTree(manRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        mvc.perform(patch("/api/v1/manifests/" + manId + "/dispatch")
                        .header("Authorization", "Bearer " + staffTok))
                .andExpect(status().isOk());

        // 5. Directed Putaway Task
        MvcResult putRes = mvc.perform(post("/api/v1/putaway")
                        .header("Authorization", "Bearer " + staffTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"warehouseId\":1,\"productId\":1,\"quantity\":10,\"sourceReference\":\"GRN-INT-1\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long putId = mapper.readTree(putRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        mvc.perform(patch("/api/v1/putaway/" + putId + "/complete")
                        .header("Authorization", "Bearer " + staffTok))
                .andExpect(status().isOk());

        // 6. Quality Hold -> Release, Reorder Policy, Alerts Scan, Scorecards, Analytics
        MvcResult holdRes = mvc.perform(post("/api/v1/quality-holds")
                        .header("Authorization", "Bearer " + staffTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"warehouseId\":1,\"productId\":1,\"batchNumber\":\"BATCH-2026\",\"quantity\":2,\"reason\":\"Seal check\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long holdId = mapper.readTree(holdRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        mvc.perform(patch("/api/v1/quality-holds/" + holdId + "/resolve")
                        .header("Authorization", "Bearer " + invTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetStatus\":\"RELEASED\",\"inspectorNotes\":\"Passed QA check\"}"))
                .andExpect(status().isOk());

        mvc.perform(put("/api/v1/reorder-policies")
                        .header("Authorization", "Bearer " + invTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"warehouseId\":1,\"productId\":1,\"safetyStock\":12,\"reorderPoint\":25,\"maxStockLevel\":200,\"leadTimeDays\":4,\"avgDailyDemand\":3.5,\"autoReplenish\":true}"))
                .andExpect(status().isOk());

        mvc.perform(post("/api/v1/alerts/scan").header("Authorization", "Bearer " + adminTok))
                .andExpect(status().isOk());

        mvc.perform(post("/api/v1/supplier-scorecards/refresh").header("Authorization", "Bearer " + adminTok))
                .andExpect(status().isOk());

        mvc.perform(get("/api/v1/analytics/abc").header("Authorization", "Bearer " + adminTok)).andExpect(status().isOk());
        mvc.perform(get("/api/v1/analytics/replenishment").header("Authorization", "Bearer " + adminTok)).andExpect(status().isOk());
        mvc.perform(get("/api/v1/analytics/bin-slotting").header("Authorization", "Bearer " + adminTok)).andExpect(status().isOk());
        mvc.perform(get("/api/v1/analytics/stock-aging").header("Authorization", "Bearer " + adminTok)).andExpect(status().isOk());
        mvc.perform(get("/api/v1/analytics/supply-chain-kpis").header("Authorization", "Bearer " + adminTok)).andExpect(status().isOk());
    }
}
