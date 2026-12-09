package com.strainx.pr;

import org.junit.jupiter.api.Test;
import org.mockito.Answers;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AiParserIntegrationTest extends AbstractIntegrationTest {

    @MockitoBean(answers = Answers.RETURNS_DEEP_STUBS)
    private RestClient aiRestClient;

    @Test
    void parseRequest_matchesCatalogueAndBlocksHallucinatedProductId() throws Exception {
        String llmJson = """
                {
                  "choices": [{
                    "message": {
                      "content": "{\\"items\\":[{\\"productId\\":8,\\"quantity\\":5},{\\"productId\\":9999,\\"quantity\\":20}],\\"neededByDate\\":\\"2026-12-18\\",\\"justification\\":\\"Nitrile gloves required for fermentation run #12\\"}"
                    }
                  }]
                }
                """;
        JsonNode fakeResponse = objectMapper.readTree(llmJson);

        when(aiRestClient.post().uri("/chat/completions").body(any(Object.class)).retrieve().body(eq(JsonNode.class)))
                .thenReturn(fakeResponse);

        mockMvc.perform(post("/api/ai/parse-request").with(asEmployee())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"prompt\":\"Need 5 boxes of nitrile gloves and 20L ethanol by next Friday for fermentation run #12\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].productId").value(8))
                .andExpect(jsonPath("$.items[0].quantity").value(5))
                .andExpect(jsonPath("$.neededByDate").value("2026-12-18"))
                .andExpect(jsonPath("$.justification").value("Nitrile gloves required for fermentation run #12"));
    }
}
