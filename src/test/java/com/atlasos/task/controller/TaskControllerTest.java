
package com.atlasos.task.controller;

import com.atlasos.task.dto.CreateTaskRequest;
import com.atlasos.task.dto.UpdateTaskRequest;
import com.atlasos.task.dto.TaskResponse;
import com.atlasos.task.dto.TaskSearchRequest;
import com.atlasos.task.entity.TaskStatus;
import com.atlasos.task.entity.TaskPriority;
import com.atlasos.task.service.TaskService;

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
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import com.atlasos.auth.filter.JwtAuthenticationFilter;

@WebMvcTest(TaskController.class)
@AutoConfigureMockMvc(addFilters = false)
class TaskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TaskService taskService;

    @MockitoBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    // Helper method to create sample response
    private TaskResponse createTaskResponse() {

        UUID taskId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();
        UUID assigneeId = UUID.randomUUID();

        return new TaskResponse(
                taskId,
                "Implement authentication",
                "Build authentication module",
                TaskStatus.TODO,
                TaskPriority.HIGH,
                projectId,
                "AtlasOS",
                assigneeId,
                "Amogh",
                LocalDate.of(2026, 12, 31),
                Instant.now(),
                Instant.now()
        );
    }

    // TEST 1: GET ALL TASKS WITH PAGINATION
    @Test
    void shouldReturnAllTasks() throws Exception {

        TaskResponse task = createTaskResponse();

        Page<TaskResponse> taskPage = new PageImpl<>(
                List.of(task),
                PageRequest.of(0, 10),
                1
        );

        when(taskService.getAllTasks(any(Pageable.class)))
                .thenReturn(taskPage);

        mockMvc.perform(get("/api/v1/tasks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title")
                        .value("Implement authentication"))
                .andExpect(jsonPath("$.content[0].priority")
                        .value("HIGH"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.number").value(0));
    }

    // TEST 2: DYNAMIC SEARCH WITH COMBINED FILTERS
    @Test
    void shouldSearchTasksUsingCombinedFilters() throws Exception {

        TaskResponse task = createTaskResponse();

        TaskSearchRequest request = new TaskSearchRequest(
                "authentication",
                TaskStatus.TODO,
                TaskPriority.HIGH,
                task.projectId(),
                task.assigneeId(),
                LocalDate.of(2026, 12, 31)
        );

        Page<TaskResponse> taskPage = new PageImpl<>(
                List.of(task),
                PageRequest.of(0, 5),
                1
        );

        when(taskService.searchTasks(
                eq(request),
                any(Pageable.class)
        )).thenReturn(taskPage);

        mockMvc.perform(get("/api/v1/tasks/search")
                        .param("keyword", "authentication")
                        .param("status", "TODO")
                        .param("priority", "HIGH")
                        .param("projectId", task.projectId().toString())
                        .param("assigneeId", task.assigneeId().toString())
                        .param("dueDate", "2026-12-31")
                        .param("page", "0")
                        .param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title")
                        .value("Implement authentication"))
                .andExpect(jsonPath("$.content[0].status")
                        .value("TODO"))
                .andExpect(jsonPath("$.content[0].priority")
                        .value("HIGH"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.number").value(0))
                .andExpect(jsonPath("$.size").value(5));

        verify(taskService).searchTasks(
                eq(request),
                any(Pageable.class)
        );
    }

    // TEST 3: SEARCH WITHOUT FILTERS
    @Test
    void shouldSearchTasksWithoutFilters() throws Exception {

        TaskResponse task = createTaskResponse();

        TaskSearchRequest request = new TaskSearchRequest(
                null, null, null, null, null, null
        );

        Page<TaskResponse> taskPage = new PageImpl<>(
                List.of(task),
                PageRequest.of(0, 10),
                1
        );

        when(taskService.searchTasks(
                eq(request),
                any(Pageable.class)
        )).thenReturn(taskPage);

        mockMvc.perform(get("/api/v1/tasks/search")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title")
                        .value("Implement authentication"))
                .andExpect(jsonPath("$.totalElements").value(1));

        verify(taskService).searchTasks(
                eq(request),
                any(Pageable.class)
        );
    }

    // TEST 4: GET TASK BY ID
    @Test
    void shouldReturnTaskById() throws Exception {

        TaskResponse task = createTaskResponse();

        when(taskService.getTaskById(task.id()))
                .thenReturn(task);

        mockMvc.perform(get("/api/v1/tasks/{id}", task.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(task.id().toString()))
                .andExpect(jsonPath("$.title")
                        .value("Implement authentication"));
    }

    // TEST 5: CREATE TASK
    @Test
    void shouldCreateTask() throws Exception {

        TaskResponse response = createTaskResponse();

        when(taskService.createTask(any(CreateTaskRequest.class)))
                .thenReturn(response);

        String requestBody = """
                {
                    "title": "Implement authentication",
                    "description": "Build authentication module",
                    "priority": "HIGH",
                    "projectId": "%s",
                    "assigneeId": "%s",
                    "dueDate": "2026-12-31"
                }
                """.formatted(
                response.projectId(),
                response.assigneeId()
        );

        mockMvc.perform(post("/api/v1/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title")
                        .value("Implement authentication"))
                .andExpect(jsonPath("$.status").value("TODO"))
                .andExpect(jsonPath("$.priority").value("HIGH"));
    }

    // TEST 6: GET TASKS BY PROJECT WITH PAGINATION
    @Test
    void shouldReturnTasksByProject() throws Exception {

        TaskResponse task = createTaskResponse();

        Page<TaskResponse> taskPage = new PageImpl<>(
                List.of(task),
                PageRequest.of(0, 10),
                1
        );

        when(taskService.getTasksByProject(
                eq(task.projectId()),
                any(Pageable.class)
        )).thenReturn(taskPage);

        mockMvc.perform(get(
                        "/api/v1/tasks/project/{projectId}",
                        task.projectId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].projectName")
                        .value("AtlasOS"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.number").value(0));
    }

    // TEST 7: GET TASKS BY ASSIGNEE WITH PAGINATION
    @Test
    void shouldReturnTasksByAssignee() throws Exception {

        TaskResponse task = createTaskResponse();

        Page<TaskResponse> taskPage = new PageImpl<>(
                List.of(task),
                PageRequest.of(0, 10),
                1
        );

        when(taskService.getTasksByAssignee(
                eq(task.assigneeId()),
                any(Pageable.class)
        )).thenReturn(taskPage);

        mockMvc.perform(get(
                        "/api/v1/tasks/assignee/{assigneeId}",
                        task.assigneeId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].assigneeName")
                        .value("Amogh"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.number").value(0));
    }

    // TEST 8: GET TASKS BY STATUS WITH PAGINATION
    @Test
    void shouldReturnTasksByStatus() throws Exception {

        TaskResponse task = createTaskResponse();

        Page<TaskResponse> taskPage = new PageImpl<>(
                List.of(task),
                PageRequest.of(0, 10),
                1
        );

        when(taskService.getTasksByStatus(
                eq(TaskStatus.TODO),
                any(Pageable.class)
        )).thenReturn(taskPage);

        mockMvc.perform(get("/api/v1/tasks/status/TODO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].status")
                        .value("TODO"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.number").value(0));
    }

    // TEST 9: GET TASKS BY PRIORITY WITH PAGINATION
    @Test
    void shouldReturnTasksByPriority() throws Exception {

        TaskResponse task = createTaskResponse();

        Page<TaskResponse> taskPage = new PageImpl<>(
                List.of(task),
                PageRequest.of(0, 10),
                1
        );

        when(taskService.getTasksByPriority(
                eq(TaskPriority.HIGH),
                any(Pageable.class)
        )).thenReturn(taskPage);

        mockMvc.perform(get("/api/v1/tasks/priority/HIGH"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].priority")
                        .value("HIGH"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.number").value(0));
    }

    // TEST 10: UPDATE TASK
    @Test
    void shouldUpdateTask() throws Exception {

        TaskResponse original = createTaskResponse();

        TaskResponse updated = new TaskResponse(
                original.id(),
                "Updated authentication",
                "Updated description",
                TaskStatus.IN_PROGRESS,
                TaskPriority.CRITICAL,
                original.projectId(),
                "AtlasOS",
                original.assigneeId(),
                "Amogh",
                LocalDate.of(2027, 1, 15),
                original.createdAt(),
                original.updatedAt()
        );

        when(taskService.updateTask(
                eq(original.id()),
                any(UpdateTaskRequest.class)
        )).thenReturn(updated);

        String requestBody = """
                {
                    "title": "Updated authentication",
                    "description": "Updated description",
                    "status": "IN_PROGRESS",
                    "priority": "CRITICAL",
                    "assigneeId": "%s",
                    "dueDate": "2027-01-15"
                }
                """.formatted(original.assigneeId());

        mockMvc.perform(put("/api/v1/tasks/{id}", original.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title")
                        .value("Updated authentication"))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.priority").value("CRITICAL"));
    }

    // TEST 11: DELETE TASK
    @Test
    void shouldDeleteTask() throws Exception {

        UUID taskId = UUID.randomUUID();

        mockMvc.perform(delete("/api/v1/tasks/{id}", taskId))
                .andExpect(status().isNoContent());

        verify(taskService).deleteTask(taskId);
    }

    // TEST 12: REJECT INVALID TASK REQUEST
    @Test
    void shouldRejectInvalidTaskRequest() throws Exception {

        String invalidRequest = """
                {
                    "title": "",
                    "description": "Invalid task",
                    "priority": "HIGH",
                    "projectId": "%s",
                    "assigneeId": null,
                    "dueDate": "2026-12-31"
                }
                """.formatted(UUID.randomUUID());

        mockMvc.perform(post("/api/v1/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidRequest))
                .andExpect(status().isBadRequest());

        verify(taskService, never())
                .createTask(any(CreateTaskRequest.class));
    }
}
