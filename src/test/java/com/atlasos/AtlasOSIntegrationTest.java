
package com.atlasos;

import com.atlasos.user.dto.CreateUserRequest;
import com.atlasos.user.dto.UserResponse;
import com.atlasos.user.entity.UserRole;
import com.atlasos.user.service.UserService;

import com.atlasos.project.dto.CreateProjectRequest;
import com.atlasos.project.dto.ProjectResponse;
import com.atlasos.project.service.ProjectService;

import com.atlasos.task.dto.CreateTaskRequest;
import com.atlasos.task.dto.TaskResponse;
import com.atlasos.task.dto.UpdateTaskRequest;
import com.atlasos.task.entity.TaskPriority;
import com.atlasos.task.entity.TaskStatus;
import com.atlasos.task.service.TaskService;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("test")
@Transactional
class AtlasOSIntegrationTest {

    @Autowired
    private UserService userService;

    @Autowired
    private ProjectService projectService;

    @Autowired
    private TaskService taskService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldCompleteUserProjectTaskWorkflow() {

        // STEP 1: CREATE USER

        CreateUserRequest userRequest = new CreateUserRequest(
                "Integration Test User",
                "integration-" + java.util.UUID.randomUUID()
                        + "@atlasos.com",
                UserRole.ENGINEER
        );

        UserResponse createdUser =
                userService.createUser(userRequest);

        assertNotNull(createdUser.id());
        assertEquals("Integration Test User", createdUser.name());

        // STEP 2: CREATE PROJECT

        CreateProjectRequest projectRequest =
                new CreateProjectRequest(
                        "Integration Test Project",
                        "Testing complete AtlasOS workflow",
                        createdUser.id()
                );

        ProjectResponse createdProject =
                projectService.createProject(projectRequest);

        assertNotNull(createdProject.id());
        assertEquals("Integration Test Project",
                createdProject.name());

        assertEquals(createdUser.id(), createdProject.ownerId());

        // STEP 3: CREATE TASK

        CreateTaskRequest taskRequest = new CreateTaskRequest(
                "Integration Test Task",
                "Verify User, Project and Task relationships",
                TaskPriority.HIGH,
                createdProject.id(),
                createdUser.id(),
                LocalDate.now().plusDays(7)
        );

        TaskResponse createdTask =
                taskService.createTask(taskRequest);

        assertNotNull(createdTask.id());
        assertEquals("Integration Test Task", createdTask.title());

        assertEquals(TaskStatus.TODO, createdTask.status());
        assertEquals(TaskPriority.HIGH, createdTask.priority());

        assertEquals(createdProject.id(), createdTask.projectId());
        assertEquals(createdUser.id(), createdTask.assigneeId());

        // STEP 4: RETRIEVE TASK FROM DATABASE

        TaskResponse retrievedTask =
                taskService.getTaskById(createdTask.id());

        assertEquals(createdTask.id(), retrievedTask.id());
        assertEquals("Integration Test Task", retrievedTask.title());
        assertEquals("Integration Test Project",
                retrievedTask.projectName());
        assertEquals("Integration Test User",
                retrievedTask.assigneeName());

        // STEP 5: AUTHENTICATE THE ENGINEER

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        createdUser.email(),
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_ENGINEER"))
                )
        );

        // STEP 6: UPDATE TASK STATUS

        UpdateTaskRequest updateRequest = new UpdateTaskRequest(
                "Integration Test Task",
                "Task successfully moved to progress",
                TaskStatus.IN_PROGRESS,
                TaskPriority.HIGH,
                createdUser.id(),
                LocalDate.now().plusDays(7)
        );

        TaskResponse updatedTask =
                taskService.updateTask(createdTask.id(), updateRequest);

        assertEquals(TaskStatus.IN_PROGRESS, updatedTask.status());

        // STEP 7: VERIFY PERSISTED UPDATE

        TaskResponse finalTask =
                taskService.getTaskById(createdTask.id());

        assertEquals(TaskStatus.IN_PROGRESS, finalTask.status());
        assertEquals(createdProject.id(), finalTask.projectId());
        assertEquals(createdUser.id(), finalTask.assigneeId());
    }
}
