
package com.atlasos.task.service;

import com.atlasos.common.exception.ResourceNotFoundException;
import com.atlasos.project.entity.Project;
import com.atlasos.project.entity.ProjectStatus;
import com.atlasos.project.repository.ProjectRepository;
import com.atlasos.task.dto.CreateTaskRequest;
import com.atlasos.task.dto.TaskResponse;
import com.atlasos.task.dto.TaskSearchRequest;
import com.atlasos.task.dto.UpdateTaskRequest;
import com.atlasos.task.entity.Task;
import com.atlasos.task.entity.TaskPriority;
import com.atlasos.task.entity.TaskStatus;
import com.atlasos.task.exception.TaskWorkflowException;
import com.atlasos.task.repository.TaskRepository;
import com.atlasos.task.specification.TaskSpecificationBuilder;
import com.atlasos.user.entity.User;
import com.atlasos.user.entity.UserRole;
import com.atlasos.user.repository.UserRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;
import com.atlasos.audit.service.AuditLogService;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private TaskSpecificationBuilder taskSpecificationBuilder;

    @InjectMocks
    private TaskService taskService;

    @Mock
    private AuditLogService auditLogService;

    // Clear authentication after every test.
    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    // Helper: Authenticate as ADMIN for tests requiring privileged access.
    private void authenticateAsAdmin() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        "admin@atlasos.com",
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))
                )
        );
    }

    // Helper: Create a sample user
    private User createUser() {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setName("Amogh");
        user.setEmail("amogh@gmail.com");
        user.setRole(UserRole.ENGINEER);
        return user;
    }

    // Helper: Create a sample project
    private Project createProject() {
        User owner = createUser();

        Project project = new Project();
        project.setId(UUID.randomUUID());
        project.setName("AtlasOS");
        project.setDescription("Engineering Operations Platform");
        project.setStatus(ProjectStatus.ACTIVE);
        project.setOwner(owner);

        return project;
    }

    // Helper: Create a sample task
    private Task createTask(Project project, User assignee) {
        Task task = new Task();
        task.setId(UUID.randomUUID());
        task.setTitle("Implement authentication");
        task.setDescription("Build authentication module");
        task.setStatus(TaskStatus.TODO);
        task.setPriority(TaskPriority.HIGH);
        task.setProject(project);
        task.setAssignee(assignee);
        task.setDueDate(LocalDate.of(2026, 12, 31));

        return task;
    }

    // TEST 1: GET ALL TASKS WITH PAGINATION
    @Test
    void shouldReturnAllTasks() {
        Project project = createProject();
        User assignee = createUser();
        Task task = createTask(project, assignee);

        Pageable pageable = PageRequest.of(0, 10);

        Page<Task> taskPage = new PageImpl<>(
                List.of(task), pageable, 1
        );

        when(taskRepository.findAll(pageable)).thenReturn(taskPage);

        Page<TaskResponse> result = taskService.getAllTasks(pageable);

        assertEquals(1, result.getTotalElements());
        assertEquals(1, result.getContent().size());
        assertEquals("Implement authentication",
                result.getContent().get(0).title());
        assertEquals("Amogh",
                result.getContent().get(0).assigneeName());

        verify(taskRepository).findAll(pageable);
    }

    // TEST 2: DYNAMIC TASK SEARCH WITH COMBINED FILTERS
    @Test
    void shouldSearchTasksUsingCombinedFilters() {
        Project project = createProject();
        User assignee = createUser();
        Task task = createTask(project, assignee);

        TaskSearchRequest request = new TaskSearchRequest(
                "authentication",
                TaskStatus.TODO,
                TaskPriority.HIGH,
                project.getId(),
                assignee.getId(),
                LocalDate.of(2026, 12, 31)
        );

        Pageable pageable = PageRequest.of(0, 10);

        Specification<Task> specification =
                (root, query, criteriaBuilder) ->
                        criteriaBuilder.conjunction();

        Page<Task> taskPage = new PageImpl<>(
                List.of(task), pageable, 1
        );

        when(taskSpecificationBuilder.build(request))
                .thenReturn(specification);

        when(taskRepository.findAll(specification, pageable))
                .thenReturn(taskPage);

        Page<TaskResponse> result =
                taskService.searchTasks(request, pageable);

        assertEquals(1, result.getTotalElements());
        assertEquals(1, result.getContent().size());
        assertEquals("Implement authentication",
                result.getContent().get(0).title());
        assertEquals(TaskStatus.TODO,
                result.getContent().get(0).status());
        assertEquals(TaskPriority.HIGH,
                result.getContent().get(0).priority());

        verify(taskSpecificationBuilder).build(request);
        verify(taskRepository).findAll(specification, pageable);
    }

    // TEST 3: GET TASK BY ID
    @Test
    void shouldReturnTaskById() {
        Project project = createProject();
        User assignee = createUser();
        Task task = createTask(project, assignee);

        when(taskRepository.findById(task.getId()))
                .thenReturn(Optional.of(task));

        TaskResponse result = taskService.getTaskById(task.getId());

        assertEquals(task.getId(), result.id());
        assertEquals("Implement authentication", result.title());
    }

    // TEST 4: TASK NOT FOUND
    @Test
    void shouldThrowExceptionWhenTaskDoesNotExist() {
        UUID taskId = UUID.randomUUID();

        when(taskRepository.findById(taskId))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> taskService.getTaskById(taskId)
        );
    }

    // TEST 5: CREATE TASK WITH ASSIGNEE
    @Test
    void shouldCreateTaskWithAssignee() {
        Project project = createProject();
        User assignee = createUser();

        CreateTaskRequest request = new CreateTaskRequest(
                "Implement authentication",
                "Build authentication module",
                TaskPriority.HIGH,
                project.getId(),
                assignee.getId(),
                LocalDate.of(2026, 12, 31)
        );

        when(projectRepository.findById(project.getId()))
                .thenReturn(Optional.of(project));

        when(userRepository.findById(assignee.getId()))
                .thenReturn(Optional.of(assignee));

        when(taskRepository.save(any(Task.class)))
                .thenAnswer(invocation -> {
                    Task task = invocation.getArgument(0);
                    task.setId(UUID.randomUUID());
                    return task;
                });

        TaskResponse result = taskService.createTask(request);

        assertNotNull(result.id());
        assertEquals("Implement authentication", result.title());
        assertEquals(TaskStatus.TODO, result.status());
        assertEquals(TaskPriority.HIGH, result.priority());
        assertEquals(assignee.getId(), result.assigneeId());

        verify(taskRepository).save(any(Task.class));
    }

    // TEST 6: CREATE TASK WITHOUT ASSIGNEE
    @Test
    void shouldCreateTaskWithoutAssignee() {
        Project project = createProject();

        CreateTaskRequest request = new CreateTaskRequest(
                "Write documentation",
                "Document API endpoints",
                TaskPriority.MEDIUM,
                project.getId(),
                null,
                null
        );

        when(projectRepository.findById(project.getId()))
                .thenReturn(Optional.of(project));

        when(taskRepository.save(any(Task.class)))
                .thenAnswer(invocation -> {
                    Task task = invocation.getArgument(0);
                    task.setId(UUID.randomUUID());
                    return task;
                });

        TaskResponse result = taskService.createTask(request);

        assertNotNull(result.id());
        assertNull(result.assigneeId());
        assertNull(result.assigneeName());

        verify(taskRepository).save(any(Task.class));
        verifyNoInteractions(userRepository);
    }

    // TEST 7: CREATE TASK WITH INVALID PROJECT
    @Test
    void shouldRejectTaskWhenProjectDoesNotExist() {
        UUID projectId = UUID.randomUUID();

        CreateTaskRequest request = new CreateTaskRequest(
                "Test task",
                "Test description",
                TaskPriority.LOW,
                projectId,
                null,
                null
        );

        when(projectRepository.findById(projectId))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> taskService.createTask(request)
        );

        verify(taskRepository, never()).save(any(Task.class));
    }

    // TEST 8: CREATE TASK WITH INVALID ASSIGNEE
    @Test
    void shouldRejectTaskWhenAssigneeDoesNotExist() {
        Project project = createProject();
        UUID assigneeId = UUID.randomUUID();

        CreateTaskRequest request = new CreateTaskRequest(
                "Test task",
                "Test description",
                TaskPriority.LOW,
                project.getId(),
                assigneeId,
                null
        );

        when(projectRepository.findById(project.getId()))
                .thenReturn(Optional.of(project));

        when(userRepository.findById(assigneeId))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> taskService.createTask(request)
        );

        verify(taskRepository, never()).save(any(Task.class));
    }

    // TEST 9: FILTER TASKS BY PROJECT WITH PAGINATION
    @Test
    void shouldReturnTasksByProject() {
        Project project = createProject();
        Task task = createTask(project, null);

        Pageable pageable = PageRequest.of(0, 10);

        Page<Task> taskPage = new PageImpl<>(
                List.of(task), pageable, 1
        );

        when(projectRepository.existsById(project.getId()))
                .thenReturn(true);

        when(taskRepository.findByProjectId(project.getId(), pageable))
                .thenReturn(taskPage);

        Page<TaskResponse> result =
                taskService.getTasksByProject(project.getId(), pageable);

        assertEquals(1, result.getTotalElements());
        assertEquals(1, result.getContent().size());
        assertEquals(project.getId(),
                result.getContent().get(0).projectId());

        verify(taskRepository).findByProjectId(project.getId(), pageable);
    }

    // TEST 10: REJECT FILTER WITH INVALID PROJECT
    @Test
    void shouldRejectProjectFilterWhenProjectDoesNotExist() {
        UUID projectId = UUID.randomUUID();

        Pageable pageable = PageRequest.of(0, 10);

        when(projectRepository.existsById(projectId))
                .thenReturn(false);

        assertThrows(
                ResourceNotFoundException.class,
                () -> taskService.getTasksByProject(projectId, pageable)
        );

        verify(taskRepository, never())
                .findByProjectId(projectId, pageable);
    }

    // TEST 11: FILTER TASKS BY ASSIGNEE WITH PAGINATION
    @Test
    void shouldReturnTasksByAssignee() {
        Project project = createProject();
        User assignee = createUser();
        Task task = createTask(project, assignee);

        Pageable pageable = PageRequest.of(0, 10);

        Page<Task> taskPage = new PageImpl<>(
                List.of(task), pageable, 1
        );

        when(userRepository.existsById(assignee.getId()))
                .thenReturn(true);

        when(taskRepository.findByAssigneeId(assignee.getId(), pageable))
                .thenReturn(taskPage);

        Page<TaskResponse> result =
                taskService.getTasksByAssignee(assignee.getId(), pageable);

        assertEquals(1, result.getTotalElements());
        assertEquals(1, result.getContent().size());
        assertEquals(assignee.getId(),
                result.getContent().get(0).assigneeId());

        verify(taskRepository)
                .findByAssigneeId(assignee.getId(), pageable);
    }

    // TEST 12: FILTER TASKS BY STATUS WITH PAGINATION
    @Test
    void shouldReturnTasksByStatus() {
        Project project = createProject();
        Task task = createTask(project, null);

        Pageable pageable = PageRequest.of(0, 10);

        Page<Task> taskPage = new PageImpl<>(
                List.of(task), pageable, 1
        );

        when(taskRepository.findByStatus(TaskStatus.TODO, pageable))
                .thenReturn(taskPage);

        Page<TaskResponse> result =
                taskService.getTasksByStatus(TaskStatus.TODO, pageable);

        assertEquals(1, result.getTotalElements());
        assertEquals(1, result.getContent().size());
        assertEquals(TaskStatus.TODO,
                result.getContent().get(0).status());

        verify(taskRepository)
                .findByStatus(TaskStatus.TODO, pageable);
    }

    // TEST 13: FILTER TASKS BY PRIORITY WITH PAGINATION
    @Test
    void shouldReturnTasksByPriority() {
        Project project = createProject();
        Task task = createTask(project, null);

        Pageable pageable = PageRequest.of(0, 10);

        Page<Task> taskPage = new PageImpl<>(
                List.of(task), pageable, 1
        );

        when(taskRepository.findByPriority(TaskPriority.HIGH, pageable))
                .thenReturn(taskPage);

        Page<TaskResponse> result =
                taskService.getTasksByPriority(TaskPriority.HIGH, pageable);

        assertEquals(1, result.getTotalElements());
        assertEquals(1, result.getContent().size());
        assertEquals(TaskPriority.HIGH,
                result.getContent().get(0).priority());

        verify(taskRepository)
                .findByPriority(TaskPriority.HIGH, pageable);
    }

    // TEST 14: UPDATE TASK SUCCESSFULLY
    @Test
    void shouldUpdateTaskSuccessfully() {
        Project project = createProject();
        User assignee = createUser();
        Task task = createTask(project, assignee);

        UpdateTaskRequest request = new UpdateTaskRequest(
                "Updated authentication",
                "Updated description",
                TaskStatus.IN_PROGRESS,
                TaskPriority.CRITICAL,
                assignee.getId(),
                LocalDate.of(2027, 1, 15)
        );

        when(taskRepository.findById(task.getId()))
                .thenReturn(Optional.of(task));

        when(userRepository.findById(assignee.getId()))
                .thenReturn(Optional.of(assignee));

        when(taskRepository.save(any(Task.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // Authenticate as ADMIN before updating.
        authenticateAsAdmin();

        TaskResponse result =
                taskService.updateTask(task.getId(), request);

        assertEquals("Updated authentication", result.title());
        assertEquals(TaskStatus.IN_PROGRESS, result.status());
        assertEquals(TaskPriority.CRITICAL, result.priority());

        verify(taskRepository).save(task);
    }

    // TEST 15: REJECT INVALID WORKFLOW TRANSITION
    @Test
    void shouldRejectInvalidWorkflowTransition() {
        Project project = createProject();
        Task task = createTask(project, null);

        UpdateTaskRequest request = new UpdateTaskRequest(
                "Updated task",
                "Updated description",
                TaskStatus.DONE,
                TaskPriority.HIGH,
                null,
                null
        );

        when(taskRepository.findById(task.getId()))
                .thenReturn(Optional.of(task));

        // Authenticate as ADMIN so the workflow validation is reached.
        authenticateAsAdmin();

        assertThrows(
                TaskWorkflowException.class,
                () -> taskService.updateTask(task.getId(), request)
        );

        verify(taskRepository, never()).save(any(Task.class));
    }

    // TEST 16: DELETE TASK SUCCESSFULLY
    @Test
    void shouldDeleteTaskSuccessfully() {
        Project project = createProject();
        Task task = createTask(project, null);

        when(taskRepository.findById(task.getId()))
                .thenReturn(Optional.of(task));

        taskService.deleteTask(task.getId());

        verify(taskRepository).delete(task);
    }

    // TEST 17: REJECT DELETION OF NON-EXISTING TASK
    @Test
    void shouldThrowExceptionWhenDeletingNonExistingTask() {
        UUID taskId = UUID.randomUUID();

        when(taskRepository.findById(taskId))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> taskService.deleteTask(taskId)
        );

        verify(taskRepository, never()).delete(any(Task.class));
    }
}
