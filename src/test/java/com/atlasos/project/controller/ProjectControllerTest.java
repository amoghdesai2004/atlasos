
package com.atlasos.project.controller;

import com.atlasos.auth.filter.JwtAuthenticationFilter;
import com.atlasos.project.dto.CreateProjectRequest;
import com.atlasos.project.dto.ProjectResponse;
import com.atlasos.project.dto.UpdateProjectRequest;
import com.atlasos.project.entity.ProjectStatus;
import com.atlasos.project.service.ProjectService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ProjectController.class)
@AutoConfigureMockMvc(addFilters = false)
class ProjectControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProjectService projectService;

    @MockitoBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    // TEST 1: GET ALL PROJECTS WITH PAGINATION
    @Test
    void shouldReturnAllProjects() throws Exception {

        UUID ownerId = UUID.randomUUID();

        ProjectResponse project = new ProjectResponse(
                UUID.randomUUID(),
                "AtlasOS",
                "Engineering Operations Platform",
                ProjectStatus.PLANNED,
                ownerId,
                "Amogh",
                Instant.now(),
                Instant.now()
        );

        Page<ProjectResponse> projectPage = new PageImpl<>(
                List.of(project),
                PageRequest.of(0, 10),
                1
        );

        when(projectService.getAllProjects(any(Pageable.class)))
                .thenReturn(projectPage);

        mockMvc.perform(get("/api/v1/projects"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("AtlasOS"))
                .andExpect(jsonPath("$.content[0].ownerName").value("Amogh"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.number").value(0));
    }

    // TEST 2: GET PROJECT BY ID
    @Test
    void shouldReturnProjectById() throws Exception {

        UUID projectId = UUID.randomUUID();

        ProjectResponse project = new ProjectResponse(
                projectId,
                "AtlasOS",
                "Engineering Operations Platform",
                ProjectStatus.PLANNED,
                UUID.randomUUID(),
                "Amogh",
                Instant.now(),
                Instant.now()
        );

        when(projectService.getProjectById(projectId))
                .thenReturn(project);

        mockMvc.perform(get("/api/v1/projects/{id}", projectId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(projectId.toString()))
                .andExpect(jsonPath("$.name").value("AtlasOS"));
    }

    // TEST 3: CREATE PROJECT
    @Test
    void shouldCreateProject() throws Exception {

        UUID ownerId = UUID.randomUUID();

        ProjectResponse response = new ProjectResponse(
                UUID.randomUUID(),
                "AtlasOS",
                "Engineering Operations Platform",
                ProjectStatus.PLANNED,
                ownerId,
                "Amogh",
                Instant.now(),
                Instant.now()
        );

        when(projectService.createProject(any(CreateProjectRequest.class)))
                .thenReturn(response);

        String requestBody = """
                {
                    "name": "AtlasOS",
                    "description": "Engineering Operations Platform",
                    "ownerId": "%s"
                }
                """.formatted(ownerId);

        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("AtlasOS"))
                .andExpect(jsonPath("$.status").value("PLANNED"))
                .andExpect(jsonPath("$.ownerName").value("Amogh"));
    }

    // TEST 4: UPDATE PROJECT
    @Test
    void shouldUpdateProject() throws Exception {

        UUID projectId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();

        ProjectResponse response = new ProjectResponse(
                projectId,
                "AtlasOS Updated",
                "Updated engineering platform",
                ProjectStatus.ACTIVE,
                ownerId,
                "Amogh",
                Instant.now(),
                Instant.now()
        );

        when(projectService.updateProject(
                eq(projectId),
                any(UpdateProjectRequest.class)
        )).thenReturn(response);

        String requestBody = """
                {
                    "name": "AtlasOS Updated",
                    "description": "Updated engineering platform",
                    "status": "ACTIVE"
                }
                """;

        mockMvc.perform(put("/api/v1/projects/{id}", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("AtlasOS Updated"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    // TEST 5: DELETE PROJECT
    @Test
    void shouldDeleteProject() throws Exception {

        UUID projectId = UUID.randomUUID();

        mockMvc.perform(delete("/api/v1/projects/{id}", projectId))
                .andExpect(status().isNoContent());

        verify(projectService).deleteProject(projectId);
    }

    // TEST 6: REJECT INVALID PROJECT REQUEST
    @Test
    void shouldRejectInvalidProjectRequest() throws Exception {

        String invalidRequest = """
                {
                    "name": "",
                    "description": "Invalid project",
                    "ownerId": "%s"
                }
                """.formatted(UUID.randomUUID());

        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidRequest))
                .andExpect(status().isBadRequest());

        verify(projectService, never())
                .createProject(any(CreateProjectRequest.class));
    }
}
