
package com.atlasos.task.service;

import com.atlasos.common.exception.ResourceNotFoundException;

import com.atlasos.project.entity.Project;
import com.atlasos.project.repository.ProjectRepository;

import com.atlasos.task.dto.CreateTaskRequest;
import com.atlasos.task.dto.UpdateTaskRequest;
import com.atlasos.task.dto.TaskResponse;

import com.atlasos.task.entity.Task;
import com.atlasos.task.entity.TaskStatus;
import com.atlasos.task.entity.TaskPriority;

import com.atlasos.task.exception.TaskWorkflowException;
import com.atlasos.task.repository.TaskRepository;

import com.atlasos.user.entity.User;
import com.atlasos.user.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class TaskService {

    private final TaskRepository taskRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;

    public TaskService(
            TaskRepository taskRepository,
            ProjectRepository projectRepository,
            UserRepository userRepository) {

        this.taskRepository = taskRepository;
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
    }

    // Get all tasks
    @Transactional(readOnly = true)
    public List<TaskResponse> getAllTasks() {

        return taskRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // Get task by ID
    @Transactional(readOnly = true)
    public TaskResponse getTaskById(UUID id) {

        Task task = taskRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Task not found with ID: " + id));

        return toResponse(task);
    }

    // Create a task
    @Transactional
    public TaskResponse createTask(CreateTaskRequest request) {

        Project project = projectRepository.findById(request.projectId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Project not found with ID: "
                                        + request.projectId()));

        User assignee = null;

        if (request.assigneeId() != null) {

            assignee = userRepository.findById(request.assigneeId())
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "User not found with ID: "
                                            + request.assigneeId()));
        }

        Task task = new Task();

        task.setTitle(request.title());
        task.setDescription(request.description());
        task.setPriority(request.priority());
        task.setStatus(TaskStatus.TODO);
        task.setProject(project);
        task.setAssignee(assignee);
        task.setDueDate(request.dueDate());

        Task savedTask = taskRepository.save(task);

        return toResponse(savedTask);
    }

    // Get tasks belonging to a project
    @Transactional(readOnly = true)
    public List<TaskResponse> getTasksByProject(UUID projectId) {

        if (!projectRepository.existsById(projectId)) {
            throw new ResourceNotFoundException(
                    "Project not found with ID: " + projectId);
        }

        return taskRepository.findByProjectId(projectId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // Get tasks assigned to a user
    @Transactional(readOnly = true)
    public List<TaskResponse> getTasksByAssignee(UUID assigneeId) {

        if (!userRepository.existsById(assigneeId)) {
            throw new ResourceNotFoundException(
                    "User not found with ID: " + assigneeId);
        }

        return taskRepository.findByAssigneeId(assigneeId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // Get tasks by status
    @Transactional(readOnly = true)
    public List<TaskResponse> getTasksByStatus(TaskStatus status) {

        return taskRepository.findByStatus(status)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // Get tasks by priority
    @Transactional(readOnly = true)
    public List<TaskResponse> getTasksByPriority(TaskPriority priority) {

        return taskRepository.findByPriority(priority)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // Update an existing task
    @Transactional
    public TaskResponse updateTask(
            UUID id,
            UpdateTaskRequest request) {

        Task task = taskRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Task not found with ID: " + id));

        // Validate status transition
        validateStatusTransition(
                task.getStatus(),
                request.status()
        );

        User assignee = null;

        if (request.assigneeId() != null) {

            assignee = userRepository.findById(request.assigneeId())
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "User not found with ID: "
                                            + request.assigneeId()));
        }

        task.setTitle(request.title());
        task.setDescription(request.description());
        task.setStatus(request.status());
        task.setPriority(request.priority());
        task.setAssignee(assignee);
        task.setDueDate(request.dueDate());

        Task updatedTask = taskRepository.save(task);

        return toResponse(updatedTask);
    }

    // Delete an existing task
    @Transactional
    public void deleteTask(UUID id) {

        Task task = taskRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Task not found with ID: " + id));

        taskRepository.delete(task);
    }

    // Validate task status transitions
    private void validateStatusTransition(
            TaskStatus currentStatus,
            TaskStatus newStatus) {

        // Allow updating other fields without changing status
        if (currentStatus == newStatus) {
            return;
        }

        boolean validTransition = switch (currentStatus) {

            case TODO ->
                    newStatus == TaskStatus.IN_PROGRESS;

            case IN_PROGRESS ->
                    newStatus == TaskStatus.TODO ||
                    newStatus == TaskStatus.IN_REVIEW;

            case IN_REVIEW ->
                    newStatus == TaskStatus.IN_PROGRESS ||
                    newStatus == TaskStatus.DONE;

            case DONE -> false;
        };

        if (!validTransition) {
            throw new TaskWorkflowException(
                    "Invalid task status transition from "
                            + currentStatus + " to " + newStatus);
        }
    }

    // Convert Task entity into Response DTO
    private TaskResponse toResponse(Task task) {

        return new TaskResponse(
                task.getId(),
                task.getTitle(),
                task.getDescription(),
                task.getStatus(),
                task.getPriority(),
                task.getProject().getId(),
                task.getProject().getName(),
                task.getAssignee() != null
                        ? task.getAssignee().getId() : null,
                task.getAssignee() != null
                        ? task.getAssignee().getName() : null,
                task.getDueDate(),
                task.getCreatedAt(),
                task.getUpdatedAt()
        );
    }
}
