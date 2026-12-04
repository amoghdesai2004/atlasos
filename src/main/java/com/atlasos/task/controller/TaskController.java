
package com.atlasos.task.controller;

import com.atlasos.task.dto.CreateTaskRequest;
import com.atlasos.task.dto.TaskResponse;
import com.atlasos.task.service.TaskService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

import com.atlasos.task.dto.UpdateTaskRequest;
import org.springframework.http.HttpStatus;
import com.atlasos.task.entity.TaskStatus;
import com.atlasos.task.entity.TaskPriority;

@RestController
@RequestMapping("/api/v1/tasks")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    // Get all tasks
    @GetMapping
    public List<TaskResponse> getAllTasks() {
        return taskService.getAllTasks();
    }

    // Get task by ID
    @GetMapping("/{id}")
    public TaskResponse getTaskById(@PathVariable UUID id) {
        return taskService.getTaskById(id);
    }

    // Create task
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TaskResponse createTask(
            @Valid @RequestBody CreateTaskRequest request) {

        return taskService.createTask(request);
    }

    // Get tasks by project
    @GetMapping("/project/{projectId}")
    public List<TaskResponse> getTasksByProject(
            @PathVariable UUID projectId) {

        return taskService.getTasksByProject(projectId);
    }

    // Get tasks by assignee
    @GetMapping("/assignee/{assigneeId}")
    public List<TaskResponse> getTasksByAssignee(
            @PathVariable UUID assigneeId) {

        return taskService.getTasksByAssignee(assigneeId);
    }


    // Update task
    @PutMapping("/{id}")
    public TaskResponse updateTask(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateTaskRequest request) {

        return taskService.updateTask(id, request);
    }

    // Delete task
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTask(@PathVariable UUID id) {
        taskService.deleteTask(id);
    }


    // Filter tasks by status
    @GetMapping("/status/{status}")
    public List<TaskResponse> getTasksByStatus(
            @PathVariable TaskStatus status) {

        return taskService.getTasksByStatus(status);
    }

    // Filter tasks by priority
    @GetMapping("/priority/{priority}")
    public List<TaskResponse> getTasksByPriority(
            @PathVariable TaskPriority priority) {

        return taskService.getTasksByPriority(priority);
    }

}
