
package com.atlasos.task.service;

import com.atlasos.common.exception.ResourceNotFoundException;
import com.atlasos.project.entity.Project;
import com.atlasos.project.entity.ProjectStatus;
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
import com.atlasos.user.entity.UserRole;
import com.atlasos.user.repository.UserRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private TaskService taskService;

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
                List.of(task),
                pageable,
                1
        );

        when(taskRepository.findAll(pageable))
                .thenReturn(taskPage);

        Page<TaskResponse> result = taskService.getAllTasks(pageable);

        assertEquals(1, result.getTotalElements());
        assertEquals(1, result.getContent().size());
        assertEquals(
                "Implement authentication",
                result.getContent().get(0).title()
        );
        assertEquals(
                "Amogh",
                result.getContent().get(0).assigneeName()
        );

        verify(taskRepository).findAll(pageable);
    }

    // TEST 2: GET TASK BY ID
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

    // TEST 3: TASK NOT FOUND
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

    // TEST 4: CREATE TASK WITH ASSIGNEE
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

    // TEST 5: CREATE TASK WITHOUT ASSIGNEE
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

    // TEST 6: CREATE TASK WITH INVALID PROJECT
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

    // TEST 7: CREATE TASK WITH INVALID ASSIGNEE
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

    // TEST 8: FILTER TASKS BY PROJECT
    @Test
    void shouldReturnTasksByProject() {
        Project project = createProject();
        Task task = createTask(project, null);

        when(projectRepository.existsById(project.getId()))
                .thenReturn(true);

        when(taskRepository.findByProjectId(project.getId()))
                .thenReturn(List.of(task));

        List<TaskResponse> result =
                taskService.getTasksByProject(project.getId());

        assertEquals(1, result.size());
        assertEquals(project.getId(), result.get(0).projectId());
    }

    // TEST 9: REJECT FILTER WITH INVALID PROJECT
    @Test
    void shouldRejectProjectFilterWhenProjectDoesNotExist() {
        UUID projectId = UUID.randomUUID();

        when(projectRepository.existsById(projectId))
                .thenReturn(false);

        assertThrows(
                ResourceNotFoundException.class,
                () -> taskService.getTasksByProject(projectId)
        );

        verify(taskRepository, never()).findByProjectId(projectId);
    }

    // TEST 10: FILTER TASKS BY ASSIGNEE
    @Test
    void shouldReturnTasksByAssignee() {
        Project project = createProject();
        User assignee = createUser();
        Task task = createTask(project, assignee);

        when(userRepository.existsById(assignee.getId()))
                .thenReturn(true);

        when(taskRepository.findByAssigneeId(assignee.getId()))
                .thenReturn(List.of(task));

        List<TaskResponse> result =
                taskService.getTasksByAssignee(assignee.getId());

        assertEquals(1, result.size());
        assertEquals(assignee.getId(), result.get(0).assigneeId());
    }

    // TEST 11: FILTER TASKS BY STATUS
    @Test
    void shouldReturnTasksByStatus() {
        Project project = createProject();
        Task task = createTask(project, null);

        when(taskRepository.findByStatus(TaskStatus.TODO))
                .thenReturn(List.of(task));

        List<TaskResponse> result =
                taskService.getTasksByStatus(TaskStatus.TODO);

        assertEquals(1, result.size());
        assertEquals(TaskStatus.TODO, result.get(0).status());
    }

    // TEST 12: FILTER TASKS BY PRIORITY
    @Test
    void shouldReturnTasksByPriority() {
        Project project = createProject();
        Task task = createTask(project, null);

        when(taskRepository.findByPriority(TaskPriority.HIGH))
                .thenReturn(List.of(task));

        List<TaskResponse> result =
                taskService.getTasksByPriority(TaskPriority.HIGH);

        assertEquals(1, result.size());
        assertEquals(TaskPriority.HIGH, result.get(0).priority());
    }

    // TEST 13: UPDATE TASK SUCCESSFULLY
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

        TaskResponse result =
                taskService.updateTask(task.getId(), request);

        assertEquals("Updated authentication", result.title());
        assertEquals(TaskStatus.IN_PROGRESS, result.status());
        assertEquals(TaskPriority.CRITICAL, result.priority());

        verify(taskRepository).save(task);
    }

    // TEST 14: REJECT INVALID WORKFLOW TRANSITION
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

        assertThrows(
                TaskWorkflowException.class,
                () -> taskService.updateTask(task.getId(), request)
        );

        verify(taskRepository, never()).save(any(Task.class));
    }

    // TEST 15: DELETE TASK SUCCESSFULLY
    @Test
    void shouldDeleteTaskSuccessfully() {
        Project project = createProject();
        Task task = createTask(project, null);

        when(taskRepository.findById(task.getId()))
                .thenReturn(Optional.of(task));

        taskService.deleteTask(task.getId());

        verify(taskRepository).delete(task);
    }

    // TEST 16: REJECT DELETION OF NON-EXISTING TASK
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
