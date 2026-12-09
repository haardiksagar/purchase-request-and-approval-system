package com.strainx.pr;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthorizationIntegrationTest extends AbstractIntegrationTest {

    @Test
    void submitByNonRequester_returns403NotRequester() throws Exception {
        long id = createRequest(asEmployee(), false);

        mockMvc.perform(post("/api/requests/{id}/submit", id).with(asManager()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("NOT_REQUESTER"));
    }

    @Test
    void selfApproval_returns403SelfApprovalForbidden() throws Exception {
        long id = createRequest(asEmployee(), true);

        mockMvc.perform(post("/api/requests/{id}/decision", id).with(asEmployee())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"APPROVE\",\"comment\":\"Approving myself\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("SELF_APPROVAL_FORBIDDEN"));
    }

    @Test
    void wrongManagerDecision_returns403NotStepApprover() throws Exception {
        long id = createRequest(asEmployee(), true);

        mockMvc.perform(post("/api/requests/{id}/decision", id).with(asManager2())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"APPROVE\",\"comment\":\"Not my report\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("NOT_STEP_APPROVER"));
    }

    @Test
    void employeeListRequests_returnsOnlyOwnRows() throws Exception {
        createRequest(asEmployee(), false);
        createRequest(asManager(), false);

        mockMvc.perform(get("/api/requests").param("all", "true").with(asEmployee()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].requesterName").value("Aarav Mehta"));
    }
}
