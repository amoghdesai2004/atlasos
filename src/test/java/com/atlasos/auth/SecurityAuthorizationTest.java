
package com.atlasos.auth;

import com.atlasos.dashboard.service.DashboardService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityAuthorizationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DashboardService dashboardService;

    @Test
    void shouldReturn401WhenTokenIsMissing() throws Exception {

        mockMvc.perform(get("/api/v1/dashboard"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldReturn403WhenEngineerAccessesDashboard() throws Exception {

        mockMvc.perform(get("/api/v1/dashboard")
                    .with(SecurityMockMvcRequestPostProcessors.user(
                            "engineer@atlasos.com"
                    ).roles("ENGINEER")))
            .andExpect(status().isForbidden());
    }

    @Test
    void shouldReturn200WhenAdminAccessesDashboard() throws Exception {

        mockMvc.perform(get("/api/v1/dashboard")
                    .with(SecurityMockMvcRequestPostProcessors.user(
                            "admin@atlasos.com"
                    ).roles("ADMIN")))
            .andExpect(status().isOk());
    }
}
