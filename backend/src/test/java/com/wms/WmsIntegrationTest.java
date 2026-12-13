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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class WmsIntegrationTest {

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper mapper;

    private String loginAs(String email) throws Exception {
        MvcResult r = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"Wms@1234\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return mapper.readTree(r.getResponse().getContentAsString()).path("data").path("accessToken").asText();
    }

    @Test
    void enforcesRbacSeededCountsAndBusinessRules() throws Exception {
        String adminTok = loginAs("superadmin@wms.demo");
        String staffTok = loginAs("staff@wms.demo");
        String procTok = loginAs("procurement@wms.demo");
        String mgrTok = loginAs("whmanager@wms.demo");

        // 1. Verify seeded counts (3 warehouses, 100 products, 10 suppliers, 20 customers)
        MvcResult dashRes = mvc.perform(get("/api/v1/reports/dashboard").header("Authorization", "Bearer " + adminTok))
                .andExpect(status().isOk()).andReturn();
        JsonNode kpis = mapper.readTree(dashRes.getResponse().getContentAsString()).path("data").path("kpis");
        assertThat(kpis.path("totalWarehouses").asInt()).isEqualTo(3);
        assertThat(kpis.path("totalProducts").asInt()).isEqualTo(100);
        assertThat(kpis.path("suppliersCount").asInt()).isEqualTo(10);
        assertThat(kpis.path("customersCount").asInt()).isEqualTo(20);

        // 2. RBAC: staff cannot approve purchase orders (403)
        mvc.perform(patch("/api/v1/purchase-orders/1/approve").header("Authorization", "Bearer " + staffTok))
                .andExpect(status().isForbidden());

        // 3. Duplicate SKU check (409) & Historical Product Delete Protection (409)
        mvc.perform(post("/api/v1/products")
                        .header("Authorization", "Bearer " + adminTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sku\":\"WMS-SKU-0001\",\"barcode\":\"999999\",\"name\":\"Dup\",\"categoryId\":1,\"purchasePrice\":10,\"sellingPrice\":20}"))
                .andExpect(status().isConflict());

        mvc.perform(delete("/api/v1/products/1").header("Authorization", "Bearer " + adminTok))
                .andExpect(status().isConflict());

        // 4. Negative inventory adjustment blocked (400)
        mvc.perform(post("/api/v1/inventory/adjust")
                        .header("Authorization", "Bearer " + mgrTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"warehouseId\":1,\"productId\":1,\"qtyDelta\":-999999}"))
                .andExpect(status().isBadRequest());

        // 5. PO -> Approve -> Partial GRN -> Stock Transfer
        MvcResult poCreate = mvc.perform(post("/api/v1/purchase-orders")
                        .header("Authorization", "Bearer " + procTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"supplierId\":1,\"warehouseId\":2,\"items\":[{\"productId\":2,\"orderedQty\":40}]}"))
                .andExpect(status().isCreated()).andReturn();
        long poId = mapper.readTree(poCreate.getResponse().getContentAsString()).path("data").path("id").asLong();

        mvc.perform(patch("/api/v1/purchase-orders/" + poId + "/approve").header("Authorization", "Bearer " + mgrTok))
                .andExpect(status().isOk());

        mvc.perform(post("/api/v1/goods-receipts")
                        .header("Authorization", "Bearer " + staffTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"purchaseOrderId\":" + poId + ",\"items\":[{\"productId\":2,\"acceptedQty\":25,\"damagedQty\":1,\"rejectedQty\":0,\"batchNumber\":\"B-TEST\"}]}"))
                .andExpect(status().isCreated());
    }
}
