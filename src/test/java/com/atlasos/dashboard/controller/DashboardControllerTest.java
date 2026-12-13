
package com.atlasos.dashboard.controller;

import com.atlasos.auth.filter.JwtAuthenticationFilter;
import com.atlasos.dashboard.dto.DashboardResponse;
import com.atlasos.dashboard.dto.EngineerWorkloadResponse;
import com.atlasos.dashboard.dto.ProjectStatisticsResponse;
import com.atlasos.dashboard.dto.TaskStatisticsResponse;
import com.atlasos.dashboard.service.DashboardService;

import com.atlasos.project.entity.ProjectStatus;
import com.atlasos.task.entity.TaskPriority;
import com.atlasos.task.entity.TaskStatus;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DashboardController.class)
@AutoConfigureMockMvc(addFilters = false)
class DashboardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DashboardService dashboardService;

    @MockitoBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Test
    void shouldReturnDashboardStatistics() throws Exception {

        UUID engineerId = UUID.randomUUID();

        DashboardResponse response = new DashboardResponse(
                new ProjectStatisticsResponse(
                        2,
                        Map.of(ProjectStatus.ACTIVE, 2L)
                ),
                new TaskStatisticsResponse(
                        4,
                        Map.of(TaskStatus.DONE, 2L),
                        Map.of(TaskPriority.HIGH, 4L),
                        1,
                        50.0
                ),
                List.of(
                        new EngineerWorkloadResponse(
                                engineerId,
                                "Test Engineer",
                                3
                        )
                )
        );

        when(dashboardService.getDashboard()).thenReturn(response);

        mockMvc.perform(get("/api/v1/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectStatistics.totalProjects").value(2))
                .andExpect(jsonPath("$.taskStatistics.totalTasks").value(4))
                .andExpect(jsonPath("$.taskStatistics.completionRate").value(50.0))
                .andExpect(jsonPath("$.engineerWorkload[0].engineerName")
                        .value("Test Engineer"))
                .andExpect(jsonPath("$.engineerWorkload[0].assignedTasks")
                        .value(3));
    }
}
