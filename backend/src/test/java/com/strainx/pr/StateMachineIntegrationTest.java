package com.strainx.pr;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class StateMachineIntegrationTest extends AbstractIntegrationTest {

    @Test
    void t1_createDraft_computesServerSideTotalAndIgnoresClientTotal() throws Exception {
        String body = """
                {
                  "justification": "Need Taq polymerase for Q3 PCR validation batch",
                  "totalAmount": 1.00,
                  "submit": false,
                  "items": [{"productId": 1, "quantity": 2}]
                }
                """;

        mockMvc.perform(post("/api/requests").with(asEmployee())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.totalAmount").value(9700.00));
    }

    @Test
    void t2_submit_movesDraftToPendingManager() throws Exception {
        long id = createRequest(asEmployee(), false);

        mockMvc.perform(post("/api/requests/{id}/submit", id).with(asEmployee()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING_MANAGER"));
    }

    @Test
    void t3_managerApprove_movesToPendingProcurement() throws Exception {
        long id = createRequest(asEmployee(), true);

        mockMvc.perform(post("/api/requests/{id}/decision", id).with(asManager())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"APPROVE\",\"comment\":\"Looks good\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING_PROCUREMENT"));
    }

    @Test
    void t4_managerReject_movesToRejected() throws Exception {
        long id = createRequest(asEmployee(), true);

        mockMvc.perform(post("/api/requests/{id}/decision", id).with(asManager())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"REJECT\",\"comment\":\"Out of budget\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));
    }

    @Test
    void t5_procurementApprove_movesToApproved() throws Exception {
        long id = createRequest(asEmployee(), true);
        decide(id, asManager(), "APPROVE");

        mockMvc.perform(post("/api/requests/{id}/decision", id).with(asProcurement())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"APPROVE\",\"comment\":\"Vendor confirmed\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));
    }

    @Test
    void t6_procurementReject_movesToRejected() throws Exception {
        long id = createRequest(asEmployee(), true);
        decide(id, asManager(), "APPROVE");

        mockMvc.perform(post("/api/requests/{id}/decision", id).with(asProcurement())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"REJECT\",\"comment\":\"Vendor discontinued\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));
    }

    @Test
    void t7_order_movesApprovedToOrderedWithPoNumber() throws Exception {
        long id = createRequest(asEmployee(), true);
        decide(id, asManager(), "APPROVE");
        decide(id, asProcurement(), "APPROVE");

        mockMvc.perform(post("/api/requests/{id}/order", id).with(asProcurement()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ORDERED"))
                .andExpect(jsonPath("$.poNumber", startsWith("PO-")));
    }

    @Test
    void t8_duplicateManagerDecision_returns409DuplicateDecision() throws Exception {
        long id = createRequest(asEmployee(), true);
        decide(id, asManager(), "APPROVE");

        mockMvc.perform(post("/api/requests/{id}/decision", id).with(asManager())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"APPROVE\",\"comment\":\"Double click\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_DECISION"));
    }

    @Test
    void t9_submitAlreadySubmitted_returns409InvalidTransition() throws Exception {
        long id = createRequest(asEmployee(), true);

        mockMvc.perform(post("/api/requests/{id}/submit", id).with(asEmployee()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_TRANSITION"));
    }

    @Test
    void t10_orderBeforeApproved_returns409InvalidTransition() throws Exception {
        long id = createRequest(asEmployee(), true);
        decide(id, asManager(), "APPROVE");

        mockMvc.perform(post("/api/requests/{id}/order", id).with(asProcurement()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_TRANSITION"));
    }
}
