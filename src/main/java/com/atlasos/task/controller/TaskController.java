
package com.atlasos.task.controller;

import com.atlasos.task.dto.CreateTaskRequest;
import com.atlasos.task.dto.TaskResponse;
import com.atlasos.task.dto.TaskSearchRequest;
import com.atlasos.task.dto.UpdateTaskRequest;
import com.atlasos.task.entity.TaskPriority;
import com.atlasos.task.entity.TaskStatus;
import com.atlasos.task.service.TaskService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/tasks")
@RequiredArgsConstructor
public class TaskController {

    private final TaskService taskService;

    // GET ALL TASKS
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ENGINEER')")
    @GetMapping
    public Page<TaskResponse> getAllTasks(
            @PageableDefault(
                    size = 10,
                    sort = "createdAt",
                    direction = Sort.Direction.DESC
            ) Pageable pageable) {

        return taskService.getAllTasks(pageable);
    }

    // SEARCH TASKS
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ENGINEER')")
    @GetMapping("/search")
    public Page<TaskResponse> searchTasks(
            @ModelAttribute TaskSearchRequest request,
            @PageableDefault(
                    size = 10,
                    sort = "createdAt",
                    direction = Sort.Direction.DESC
            ) Pageable pageable) {

        return taskService.searchTasks(request, pageable);
    }

    // GET TASK BY ID
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ENGINEER')")
    @GetMapping("/{id}")
    public TaskResponse getTaskById(@PathVariable UUID id) {

        return taskService.getTaskById(id);
    }

    // CREATE TASK
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TaskResponse createTask(
            @Valid @RequestBody CreateTaskRequest request) {

        return taskService.createTask(request);
    }

    // GET TASKS BY PROJECT
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ENGINEER')")
    @GetMapping("/project/{projectId}")
    public Page<TaskResponse> getTasksByProject(
            @PathVariable UUID projectId,
            @PageableDefault(
                    size = 10,
                    sort = "createdAt",
                    direction = Sort.Direction.DESC
            ) Pageable pageable) {

        return taskService.getTasksByProject(projectId, pageable);
    }

    // GET TASKS BY ASSIGNEE
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ENGINEER')")
    @GetMapping("/assignee/{assigneeId}")
    public Page<TaskResponse> getTasksByAssignee(
            @PathVariable UUID assigneeId,
            @PageableDefault(
                    size = 10,
                    sort = "createdAt",
                    direction = Sort.Direction.DESC
            ) Pageable pageable) {

        return taskService.getTasksByAssignee(assigneeId, pageable);
    }

    // GET TASKS BY STATUS
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ENGINEER')")
    @GetMapping("/status/{status}")
    public Page<TaskResponse> getTasksByStatus(
            @PathVariable TaskStatus status,
            @PageableDefault(
                    size = 10,
                    sort = "createdAt",
                    direction = Sort.Direction.DESC
            ) Pageable pageable) {

        return taskService.getTasksByStatus(status, pageable);
    }

    // GET TASKS BY PRIORITY
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ENGINEER')")
    @GetMapping("/priority/{priority}")
    public Page<TaskResponse> getTasksByPriority(
            @PathVariable TaskPriority priority,
            @PageableDefault(
                    size = 10,
                    sort = "createdAt",
                    direction = Sort.Direction.DESC
            ) Pageable pageable) {

        return taskService.getTasksByPriority(priority, pageable);
    }

    // UPDATE TASK
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ENGINEER')")
    @PutMapping("/{id}")
    public TaskResponse updateTask(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateTaskRequest request) {

        return taskService.updateTask(id, request);
    }

    // DELETE TASK
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTask(@PathVariable UUID id) {

        taskService.deleteTask(id);
    }
}
