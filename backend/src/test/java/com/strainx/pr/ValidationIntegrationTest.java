package com.strainx.pr;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ValidationIntegrationTest extends AbstractIntegrationTest {

    @Test
    void shortJustification_returns400ValidationFailed() throws Exception {
        String body = """
                {
                  "justification": "Too short",
                  "items": [{"productId": 1, "quantity": 1}]
                }
                """;

        mockMvc.perform(post("/api/requests").with(asEmployee())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors.justification").exists());
    }

    @Test
    void zeroQuantity_returns400ValidationFailed() throws Exception {
        String body = """
                {
                  "justification": "Valid justification longer than twenty characters",
                  "items": [{"productId": 1, "quantity": 0}]
                }
                """;

        mockMvc.perform(post("/api/requests").with(asEmployee())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }
}
