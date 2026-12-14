
package com.atlasos.task.service;

import com.atlasos.audit.service.AuditLogService;
import com.atlasos.common.exception.ResourceNotFoundException;
import com.atlasos.project.entity.Project;
import com.atlasos.project.repository.ProjectRepository;
import com.atlasos.task.dto.CreateTaskRequest;
import com.atlasos.task.dto.UpdateTaskRequest;
import com.atlasos.task.dto.TaskResponse;
import com.atlasos.task.dto.TaskSearchRequest;
import com.atlasos.task.entity.Task;
import com.atlasos.task.entity.TaskStatus;
import com.atlasos.task.entity.TaskPriority;
import com.atlasos.task.exception.TaskWorkflowException;
import com.atlasos.task.repository.TaskRepository;
import com.atlasos.task.specification.TaskSpecificationBuilder;
import com.atlasos.user.entity.User;
import com.atlasos.user.repository.UserRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.GrantedAuthority;

import java.util.UUID;

@Service
public class TaskService {

    private final TaskRepository taskRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final TaskSpecificationBuilder taskSpecificationBuilder;
    private final AuditLogService auditLogService;

    public TaskService(
            TaskRepository taskRepository,
            ProjectRepository projectRepository,
            UserRepository userRepository,
            TaskSpecificationBuilder taskSpecificationBuilder,
            AuditLogService auditLogService) {

        this.taskRepository = taskRepository;
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.taskSpecificationBuilder = taskSpecificationBuilder;
        this.auditLogService = auditLogService;
    }

    // GET ALL TASKS WITH PAGINATION
    @Transactional(readOnly = true)
    public Page<TaskResponse> getAllTasks(Pageable pageable) {

        return taskRepository.findAll(pageable)
                .map(this::toResponse);
    }

    // SEARCH TASKS WITH DYNAMIC FILTERS AND PAGINATION
    @Transactional(readOnly = true)
    public Page<TaskResponse> searchTasks(
            TaskSearchRequest request,
            Pageable pageable) {

        Specification<Task> specification =
                taskSpecificationBuilder.build(request);

        return taskRepository.findAll(specification, pageable)
                .map(this::toResponse);
    }

    // GET TASK BY ID
    @Transactional(readOnly = true)
    public TaskResponse getTaskById(UUID id) {

        Task task = taskRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Task not found with ID: " + id));

        return toResponse(task);
    }

    // CREATE A TASK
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

        auditLogService.log(
                "TASK_CREATED",
                "TASK",
                savedTask.getId(),
                "Task created: " + savedTask.getTitle()
        );

        if (assignee != null) {
            auditLogService.log(
                    "TASK_ASSIGNED",
                    "TASK",
                    savedTask.getId(),
                    "Task initially assigned to: " + assignee.getEmail()
            );
        }

        return toResponse(savedTask);
    }

    // GET TASKS BELONGING TO A PROJECT WITH PAGINATION
    @Transactional(readOnly = true)
    public Page<TaskResponse> getTasksByProject(
            UUID projectId,
            Pageable pageable) {

        if (!projectRepository.existsById(projectId)) {
            throw new ResourceNotFoundException(
                    "Project not found with ID: " + projectId);
        }

        return taskRepository.findByProjectId(projectId, pageable)
                .map(this::toResponse);
    }

    // GET TASKS ASSIGNED TO A USER WITH PAGINATION
    @Transactional(readOnly = true)
    public Page<TaskResponse> getTasksByAssignee(
            UUID assigneeId,
            Pageable pageable) {

        if (!userRepository.existsById(assigneeId)) {
            throw new ResourceNotFoundException(
                    "User not found with ID: " + assigneeId);
        }

        return taskRepository.findByAssigneeId(assigneeId, pageable)
                .map(this::toResponse);
    }

    // GET TASKS BY STATUS WITH PAGINATION
    @Transactional(readOnly = true)
    public Page<TaskResponse> getTasksByStatus(
            TaskStatus status,
            Pageable pageable) {

        return taskRepository.findByStatus(status, pageable)
                .map(this::toResponse);
    }

    // GET TASKS BY PRIORITY WITH PAGINATION
    @Transactional(readOnly = true)
    public Page<TaskResponse> getTasksByPriority(
            TaskPriority priority,
            Pageable pageable) {

        return taskRepository.findByPriority(priority, pageable)
                .map(this::toResponse);
    }

    // UPDATE AN EXISTING TASK
    @Transactional
    public TaskResponse updateTask(
            UUID id,
            UpdateTaskRequest request) {

        Task task = taskRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Task not found with ID: " + id));

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {

            throw new AccessDeniedException(
                    "Authentication is required to update tasks");
        }

        boolean isAdminOrManager =
                authentication.getAuthorities().stream()
                        .map(GrantedAuthority::getAuthority)
                        .anyMatch(role ->
                                role.equals("ROLE_ADMIN")
                                || role.equals("ROLE_MANAGER"));

        String currentUserEmail = authentication.getName();

        // Engineers can update only tasks assigned to themselves.
        if (!isAdminOrManager) {

            if (task.getAssignee() == null
                    || !task.getAssignee().getEmail()
                            .equalsIgnoreCase(currentUserEmail)) {

                throw new AccessDeniedException(
                        "You can update only tasks assigned to you");
            }

            // Engineers cannot change task assignments.
            UUID currentAssigneeId = task.getAssignee().getId();

            if (request.assigneeId() != null
                    && !request.assigneeId().equals(currentAssigneeId)) {

                throw new AccessDeniedException(
                        "You are not allowed to reassign tasks");
            }
        }

        // Capture old values before changing the task.
        TaskStatus previousStatus = task.getStatus();

        User previousAssignee = task.getAssignee();

        String previousAssigneeEmail = previousAssignee != null
                ? previousAssignee.getEmail()
                : "UNASSIGNED";

        // Validate status transition.
        validateStatusTransition(
                previousStatus,
                request.status()
        );

        // Only ADMIN and MANAGER can change the assignee.
        if (isAdminOrManager) {

            User assignee = null;

            if (request.assigneeId() != null) {

                assignee = userRepository.findById(request.assigneeId())
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "User not found with ID: "
                                                + request.assigneeId()));
            }

            task.setAssignee(assignee);
        }

        task.setTitle(request.title());
        task.setDescription(request.description());
        task.setStatus(request.status());
        task.setPriority(request.priority());
        task.setDueDate(request.dueDate());

        Task updatedTask = taskRepository.save(task);

        // Record the general task update.
        auditLogService.log(
                "TASK_UPDATED",
                "TASK",
                updatedTask.getId(),
                "Task updated: " + updatedTask.getTitle()
        );

        // Record status changes separately.
        if (previousStatus != updatedTask.getStatus()) {

            auditLogService.log(
                    "TASK_STATUS_CHANGED",
                    "TASK",
                    updatedTask.getId(),
                    "Task status changed from "
                            + previousStatus
                            + " to "
                            + updatedTask.getStatus()
            );
        }

        // Record assignment changes separately.
        User updatedAssignee = updatedTask.getAssignee();

        String updatedAssigneeEmail = updatedAssignee != null
                ? updatedAssignee.getEmail()
                : "UNASSIGNED";

        boolean assignmentChanged =
                previousAssignee == null
                        ? updatedAssignee != null
                        : updatedAssignee == null
                                || !previousAssignee.getId()
                                        .equals(updatedAssignee.getId());

        if (assignmentChanged) {

            auditLogService.log(
                    "TASK_ASSIGNED",
                    "TASK",
                    updatedTask.getId(),
                    "Task assignment changed from "
                            + previousAssigneeEmail
                            + " to "
                            + updatedAssigneeEmail
            );
        }

        return toResponse(updatedTask);
    }

    // DELETE AN EXISTING TASK
    @Transactional
    public void deleteTask(UUID id) {

        Task task = taskRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Task not found with ID: " + id));

        String taskTitle = task.getTitle();

        taskRepository.delete(task);

        auditLogService.log(
                "TASK_DELETED",
                "TASK",
                id,
                "Task deleted: " + taskTitle
        );
    }

    // VALIDATE TASK STATUS TRANSITIONS
    private void validateStatusTransition(
            TaskStatus currentStatus,
            TaskStatus newStatus) {

        if (currentStatus == newStatus) {
            return;
        }

        boolean validTransition = switch (currentStatus) {

            case TODO ->
                    newStatus == TaskStatus.IN_PROGRESS;

            case IN_PROGRESS ->
                    newStatus == TaskStatus.TODO
                    || newStatus == TaskStatus.IN_REVIEW;

            case IN_REVIEW ->
                    newStatus == TaskStatus.IN_PROGRESS
                    || newStatus == TaskStatus.DONE;

            case DONE -> false;
        };

        if (!validTransition) {
            throw new TaskWorkflowException(
                    "Invalid task status transition from "
                            + currentStatus + " to " + newStatus);
        }
    }

    // CONVERT TASK ENTITY INTO RESPONSE DTO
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
