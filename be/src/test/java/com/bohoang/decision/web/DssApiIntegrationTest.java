package com.bohoang.decision.web;

import com.bohoang.decision.domain.entity.Room;
import com.bohoang.decision.repository.RoomRepository;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class DssApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RoomRepository roomRepository;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @DisplayName("Full E2E DSS workflow: Seed -> Overview -> Solve 2 Plans -> Compare -> Explain -> What-if -> Approve -> Export")
    void fullDssWorkflowEndToEnd() throws Exception {
        // 1. Seed small demo dataset
        MvcResult seedRes = mockMvc.perform(post("/api/seed/small-demo"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode seedJson = objectMapper.readTree(seedRes.getResponse().getContentAsString());
        int periodId = seedJson.get("periodId").asInt();
        assertEquals(7, seedJson.get("availableSlots").asInt());

        // 2. Check presets & overview
        MvcResult presetsRes = mockMvc.perform(get("/api/policy-presets"))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals(6, objectMapper.readTree(presetsRes.getResponse().getContentAsString()).size());

        MvcResult overviewRes = mockMvc.perform(get("/api/periods/" + periodId + "/overview"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode overview = objectMapper.readTree(overviewRes.getResponse().getContentAsString());
        assertEquals(7, overview.get("roomSupply").get("availableSlots").asInt());
        assertEquals(8, overview.get("applicationDemand").get("validApplications").asInt());

        // 3. Reject invalid weights (sum != 1)
        String badWeights = """
                {
                  "planName": "Bad",
                  "academicWeight": 0.5, "hardshipWeight": 0.5, "distanceWeight": 0.5,
                  "freshmanWeight": 0.0, "renewalWeight": 0.0, "suitabilityWeight": 0.0
                }
                """;
        mockMvc.perform(post("/api/periods/" + periodId + "/plans/solve")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badWeights))
                .andExpect(status().isBadRequest());

        // 4. Solve Academic plan & Social plan
        String academicReq = """
                {
                  "planName": "Chính sách Học tập",
                  "academicWeight": 0.50, "hardshipWeight": 0.10, "distanceWeight": 0.10,
                  "freshmanWeight": 0.10, "renewalWeight": 0.10, "suitabilityWeight": 0.10
                }
                """;
        MvcResult p1Res = mockMvc.perform(post("/api/periods/" + periodId + "/plans/solve")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(academicReq))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode p1 = objectMapper.readTree(p1Res.getResponse().getContentAsString());
        int plan1Id = p1.get("planId").asInt();
        assertEquals("OPTIMAL", p1.get("solverStatus").asText());
        assertEquals("DRAFT", p1.get("status").asText());
        assertEquals(6, p1.get("allocatedCountK").asInt()); // 4M + 2F

        String socialReq = """
                {
                  "planName": "Chính sách Xã hội",
                  "academicWeight": 0.10, "hardshipWeight": 0.50, "distanceWeight": 0.15,
                  "freshmanWeight": 0.05, "renewalWeight": 0.05, "suitabilityWeight": 0.15
                }
                """;
        MvcResult p2Res = mockMvc.perform(post("/api/periods/" + periodId + "/plans/solve")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(socialReq))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode p2 = objectMapper.readTree(p2Res.getResponse().getContentAsString());
        int plan2Id = p2.get("planId").asInt();
        assertEquals("OPTIMAL", p2.get("solverStatus").asText());

        // 5. Compare plans
        MvcResult cmpRes = mockMvc.perform(get("/api/periods/" + periodId + "/plans/compare")
                        .param("planIds", plan1Id + "," + plan2Id))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode cmp = objectMapper.readTree(cmpRes.getResponse().getContentAsString());
        assertEquals(2, cmp.get("plans").size());
        assertEquals(1, cmp.get("diffsAgainstBaseline").size());

        // 6. Assignments & Explanation
        MvcResult asgRes = mockMvc.perform(get("/api/plans/" + plan1Id + "/assignments"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode asgs = objectMapper.readTree(asgRes.getResponse().getContentAsString()).get("assignments");
        assertEquals(8, asgs.size());
        int firstAppId = asgs.get(0).get("applicationId").asInt();

        MvcResult explainRes = mockMvc.perform(get("/api/plans/" + plan1Id + "/applications/" + firstAppId + "/explain"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode explain = objectMapper.readTree(explainRes.getResponse().getContentAsString());
        assertEquals(5, explain.get("criteriaBreakdown").size());

        // 7. What-if in-memory (+100% rent increase) must NOT modify DB room prices
        List<BigDecimal> pricesBefore = roomRepository.findAllWithBuilding().stream()
                .map(Room::getMonthlyPrice).toList();
        String whatIfReq = String.format("""
                {
                  "baselinePlanId": %d,
                  "academicWeight": 0.15, "hardshipWeight": 0.20, "distanceWeight": 0.15,
                  "freshmanWeight": 0.15, "renewalWeight": 0.15, "suitabilityWeight": 0.20,
                  "priceMultiplier": 2.0
                }
                """, plan1Id);
        MvcResult whatIfRes = mockMvc.perform(post("/api/periods/" + periodId + "/what-if")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(whatIfReq))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode whatIf = objectMapper.readTree(whatIfRes.getResponse().getContentAsString());
        assertFalse(whatIf.get("persistedToDatabase").asBoolean());
        assertTrue(whatIf.get("allocatedCountK").asInt() < p1.get("allocatedCountK").asInt(),
                "Doubling room prices should reduce allocated count due to budget constraints");

        List<BigDecimal> pricesAfter = roomRepository.findAllWithBuilding().stream()
                .map(Room::getMonthlyPrice).toList();
        assertEquals(pricesBefore, pricesAfter, "What-if simulation must never modify persisted DB room prices");

        // 8. Approve plan1, then approve plan2 -> plan1 becomes SUPERSEDED, plan2 becomes APPROVED
        MvcResult app1Res = mockMvc.perform(post("/api/plans/" + plan1Id + "/approve"))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals("APPROVED", objectMapper.readTree(app1Res.getResponse().getContentAsString()).get("status").asText());

        MvcResult app2Res = mockMvc.perform(post("/api/plans/" + plan2Id + "/approve"))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals("APPROVED", objectMapper.readTree(app2Res.getResponse().getContentAsString()).get("status").asText());

        MvcResult p1After = mockMvc.perform(get("/api/plans/" + plan1Id))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals("SUPERSEDED", objectMapper.readTree(p1After.getResponse().getContentAsString()).get("status").asText());

        // 9. Export CSV PUBLIC vs INTERNAL (privacy check per Section 7.5)
        String publicCsv = mockMvc.perform(get("/api/plans/" + plan2Id + "/export").param("scope", "PUBLIC"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertFalse(publicCsv.contains("economic_status"), "PUBLIC export must not leak economic_status");
        assertFalse(publicCsv.contains("needs_accessible"), "PUBLIC export must not leak needs_accessible");

        String internalCsv = mockMvc.perform(get("/api/plans/" + plan2Id + "/export").param("scope", "INTERNAL"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertTrue(internalCsv.contains("economic_status"), "INTERNAL export must include economic_status");

        // 10. Guard: deleting an application or student belonging to APPROVED plan2 must be rejected (400)
        mockMvc.perform(delete("/api/applications/" + firstAppId))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("CRUD update & delete endpoints for buildings, rooms, students, and applications")
    void crudUpdateAndDeleteEndpointsWorkSafely() throws Exception {
        MvcResult seedRes = mockMvc.perform(post("/api/seed/small-demo"))
                .andExpect(status().isOk())
                .andReturn();
        int periodId = objectMapper.readTree(seedRes.getResponse().getContentAsString()).get("periodId").asInt();

        // Create -> Update -> Delete Building
        MvcResult bCreate = mockMvc.perform(post("/api/buildings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"buildingName":"Tòa Test Z1","distanceToCampus":1.2,"hasElevator":false}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        int buildingId = objectMapper.readTree(bCreate.getResponse().getContentAsString()).get("buildingId").asInt();

        MvcResult bUpdate = mockMvc.perform(put("/api/buildings/" + buildingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"buildingName":"Tòa Test Z1 Updated","distanceToCampus":0.8,"hasElevator":true}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals("Tòa Test Z1 Updated",
                objectMapper.readTree(bUpdate.getResponse().getContentAsString()).get("buildingName").asText());

        // Create -> Delete Room inside new building
        MvcResult rCreate = mockMvc.perform(post("/api/rooms")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"buildingId":%d,"roomNumber":"901","capacity":4,"reservedSlots":0,
                                 "genderType":"MALE","monthlyPrice":700000,"floor":1,
                                 "hasAirConditioner":true,"isAccessible":true,"status":"ACTIVE"}
                                """, buildingId)))
                .andExpect(status().isOk())
                .andReturn();
        int roomId = objectMapper.readTree(rCreate.getResponse().getContentAsString()).get("roomId").asInt();

        mockMvc.perform(delete("/api/rooms/" + roomId))
                .andExpect(status().isNoContent());

        // Delete now-empty building
        mockMvc.perform(delete("/api/buildings/" + buildingId))
                .andExpect(status().isNoContent());

        // Create Student -> Create Application -> Delete Application -> Delete Student
        mockMvc.perform(put("/api/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"studentId":"SV_DEL_01","fullName":"Sinh Viên Xóa Thử","gender":"MALE",
                                 "enrollmentYear":2026,"major":"CNTT","hometown":"Hà Nội","distanceKm":50,
                                 "economicStatus":"NORMAL","policyPriority":false,"needsAccessibleRoom":false,
                                 "admissionMethod":"THPT_QG_30","admissionScore":26.5,"admissionMaxScore":30,
                                 "gpa":null,"cpa":null,"conductScore":null}
                                """))
                .andExpect(status().isOk());

        MvcResult appCreate = mockMvc.perform(post("/api/periods/" + periodId + "/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"studentId":"SV_DEL_01","periodId":%d,"applicationType":"NEW",
                                 "currentRoomId":null,"maxBudget":900000,"preferredBuildingId":null,
                                 "preferredCapacity":6,"preferAirConditioner":true,"preferKeepRoom":false,
                                 "isValid":true}
                                """, periodId)))
                .andExpect(status().isOk())
                .andReturn();
        int appId = objectMapper.readTree(appCreate.getResponse().getContentAsString()).get("applicationId").asInt();

        mockMvc.perform(delete("/api/applications/" + appId))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/students/SV_DEL_01"))
                .andExpect(status().isNoContent());
    }
}
