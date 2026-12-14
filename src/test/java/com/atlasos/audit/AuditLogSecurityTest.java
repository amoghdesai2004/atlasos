
package com.atlasos.audit;

import com.atlasos.audit.service.AuditLogService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.springframework.data.domain.Page;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuditLogSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuditLogService auditLogService;

    @Test
    void shouldReturn401WhenTokenIsMissing() throws Exception {

        mockMvc.perform(get("/api/v1/audit-logs"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldReturn403WhenEngineerAccessesAuditLogs() throws Exception {

        mockMvc.perform(get("/api/v1/audit-logs")
                        .with(user("engineer@test.com").roles("ENGINEER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldReturn403WhenManagerAccessesAuditLogs() throws Exception {

        mockMvc.perform(get("/api/v1/audit-logs")
                        .with(user("manager@test.com").roles("MANAGER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldReturn200WhenAdminAccessesAuditLogs() throws Exception {

        when(auditLogService.getAllAuditLogs(any()))
                .thenReturn(Page.empty());

        mockMvc.perform(get("/api/v1/audit-logs")
                        .with(user("admin@test.com").roles("ADMIN")))
                .andExpect(status().isOk());
    }

    @Test
    void shouldAllowAdminToFilterAuditLogs() throws Exception {

        when(auditLogService.getAuditLogsByActor(any(), any()))
                .thenReturn(Page.empty());

        mockMvc.perform(get("/api/v1/audit-logs/actor")
                        .param("email", "engineer")
                        .with(user("admin@test.com").roles("ADMIN")))
                .andExpect(status().isOk());
    }
}
