package com.strainx.pr;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.ObjectMapper;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public abstract class AbstractIntegrationTest {

    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine");

    static {
        POSTGRES.start();
    }

    @DynamicPropertySource
    static void dbProps(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;

    protected RequestPostProcessor asEmployee()    { return user("employee@strainx.test").roles("EMPLOYEE"); }
    protected RequestPostProcessor asManager()     { return user("manager@strainx.test").roles("MANAGER"); }
    protected RequestPostProcessor asManager2()    { return user("manager2@strainx.test").roles("MANAGER"); }
    protected RequestPostProcessor asProcurement() { return user("procurement@strainx.test").roles("PROCUREMENT"); }

    protected long createRequest(RequestPostProcessor actor, boolean submit) throws Exception {
        String body = """
                {
                  "justification": "Need Taq polymerase for Q3 PCR validation batch",
                  "submit": %s,
                  "items": [{"productId": 1, "quantity": 2}]
                }
                """.formatted(submit);

        String json = mockMvc.perform(post("/api/requests")
                        .with(actor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        return objectMapper.readTree(json).get("id").asLong();
    }

    protected void decide(long id, RequestPostProcessor actor, String action) throws Exception {
        mockMvc.perform(post("/api/requests/{id}/decision", id)
                        .with(actor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"" + action + "\",\"comment\":\"Test decision\"}"))
                .andExpect(status().isOk());
    }
}
