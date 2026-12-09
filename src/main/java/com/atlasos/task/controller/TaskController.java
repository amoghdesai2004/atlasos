
package com.atlasos.task.controller;

import com.atlasos.task.dto.CreateTaskRequest;
import com.atlasos.task.dto.UpdateTaskRequest;
import com.atlasos.task.dto.TaskResponse;

import com.atlasos.task.entity.TaskStatus;
import com.atlasos.task.entity.TaskPriority;

import com.atlasos.task.service.TaskService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/tasks")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    // GET ALL TASKS WITH PAGINATION
    @GetMapping
    public Page<TaskResponse> getAllTasks(
            @PageableDefault(
                    size = 10,
                    sort = "createdAt",
                    direction = Sort.Direction.DESC
            ) Pageable pageable) {

        return taskService.getAllTasks(pageable);
    }

    // GET TASK BY ID
    @GetMapping("/{id}")
    public TaskResponse getTaskById(@PathVariable UUID id) {
        return taskService.getTaskById(id);
    }

    // CREATE TASK
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TaskResponse createTask(
            @Valid @RequestBody CreateTaskRequest request) {

        return taskService.createTask(request);
    }

    // GET TASKS BY PROJECT
    @GetMapping("/project/{projectId}")
    public List<TaskResponse> getTasksByProject(
            @PathVariable UUID projectId) {

        return taskService.getTasksByProject(projectId);
    }

    // GET TASKS BY ASSIGNEE
    @GetMapping("/assignee/{assigneeId}")
    public List<TaskResponse> getTasksByAssignee(
            @PathVariable UUID assigneeId) {

        return taskService.getTasksByAssignee(assigneeId);
    }

    // UPDATE TASK
    @PutMapping("/{id}")
    public TaskResponse updateTask(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateTaskRequest request) {

        return taskService.updateTask(id, request);
    }

    // DELETE TASK
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTask(@PathVariable UUID id) {
        taskService.deleteTask(id);
    }

    // FILTER TASKS BY STATUS
    @GetMapping("/status/{status}")
    public List<TaskResponse> getTasksByStatus(
            @PathVariable TaskStatus status) {

        return taskService.getTasksByStatus(status);
    }

    // FILTER TASKS BY PRIORITY
    @GetMapping("/priority/{priority}")
    public List<TaskResponse> getTasksByPriority(
            @PathVariable TaskPriority priority) {

        return taskService.getTasksByPriority(priority);
    }
}