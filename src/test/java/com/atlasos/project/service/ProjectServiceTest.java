
package com.atlasos.project.service;

import com.atlasos.common.exception.ResourceNotFoundException;
import com.atlasos.project.dto.CreateProjectRequest;
import com.atlasos.project.dto.ProjectResponse;
import com.atlasos.project.dto.UpdateProjectRequest;
import com.atlasos.project.entity.Project;
import com.atlasos.project.entity.ProjectStatus;
import com.atlasos.project.repository.ProjectRepository;
import com.atlasos.user.entity.User;
import com.atlasos.user.entity.UserRole;
import com.atlasos.user.repository.UserRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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
import com.atlasos.audit.service.AuditLogService;

// Enable Mockito
@ExtendWith(MockitoExtension.class)
class ProjectServiceTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ProjectService projectService;

    @Mock
    private AuditLogService auditLogService;

    // Helper method to create a sample owner
    private User createOwner() {

        User owner = new User();

        owner.setId(UUID.randomUUID());
        owner.setName("Amogh");
        owner.setEmail("amogh@gmail.com");
        owner.setRole(UserRole.ENGINEER);

        return owner;
    }

    // Helper method to create a sample project
    private Project createProject(User owner) {

        Project project = new Project();

        project.setId(UUID.randomUUID());
        project.setName("AtlasOS");
        project.setDescription("Engineering Operations Platform");
        project.setStatus(ProjectStatus.PLANNED);
        project.setOwner(owner);

        return project;
    }

    // TEST 1: GET ALL PROJECTS WITH PAGINATION
    @Test
    void shouldReturnAllProjects() {

        User owner = createOwner();
        Project project = createProject(owner);

        Pageable pageable = PageRequest.of(0, 10);

        Page<Project> projectPage = new PageImpl<>(
                List.of(project),
                pageable,
                1
        );

        when(projectRepository.findAll(pageable))
                .thenReturn(projectPage);

        Page<ProjectResponse> result =
                projectService.getAllProjects(pageable);

        assertEquals(1, result.getTotalElements());
        assertEquals(1, result.getContent().size());
        assertEquals("AtlasOS", result.getContent().get(0).name());
        assertEquals("Amogh", result.getContent().get(0).ownerName());

        verify(projectRepository).findAll(pageable);
    }

    // TEST 2: GET PROJECT BY ID
    @Test
    void shouldReturnProjectById() {

        User owner = createOwner();
        Project project = createProject(owner);

        UUID projectId = project.getId();

        when(projectRepository.findById(projectId))
                .thenReturn(Optional.of(project));

        ProjectResponse result =
                projectService.getProjectById(projectId);

        assertEquals(projectId, result.id());
        assertEquals("AtlasOS", result.name());
        assertEquals(owner.getId(), result.ownerId());
    }

    // TEST 3: PROJECT NOT FOUND
    @Test
    void shouldThrowExceptionWhenProjectDoesNotExist() {

        UUID projectId = UUID.randomUUID();

        when(projectRepository.findById(projectId))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> projectService.getProjectById(projectId)
        );
    }

    // TEST 4: CREATE PROJECT SUCCESSFULLY
    @Test
    void shouldCreateProjectSuccessfully() {

        User owner = createOwner();

        CreateProjectRequest request = new CreateProjectRequest(
                "AtlasOS",
                "Engineering Operations Platform",
                owner.getId()
        );

        when(userRepository.findById(owner.getId()))
                .thenReturn(Optional.of(owner));

        when(projectRepository.save(any(Project.class)))
                .thenAnswer(invocation -> {
                    Project project = invocation.getArgument(0);
                    project.setId(UUID.randomUUID());
                    return project;
                });

        ProjectResponse result =
                projectService.createProject(request);

        assertNotNull(result.id());
        assertEquals("AtlasOS", result.name());
        assertEquals("Engineering Operations Platform",
                result.description());
        assertEquals(ProjectStatus.PLANNED, result.status());
        assertEquals(owner.getId(), result.ownerId());

        verify(projectRepository).save(any(Project.class));
    }

    // TEST 5: CREATE PROJECT WITH INVALID OWNER
    @Test
    void shouldThrowExceptionWhenOwnerDoesNotExist() {

        UUID ownerId = UUID.randomUUID();

        CreateProjectRequest request = new CreateProjectRequest(
                "AtlasOS",
                "Engineering Operations Platform",
                ownerId
        );

        when(userRepository.findById(ownerId))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> projectService.createProject(request)
        );

        verify(projectRepository, never())
                .save(any(Project.class));
    }

    // TEST 6: UPDATE PROJECT SUCCESSFULLY
    @Test
    void shouldUpdateProjectSuccessfully() {

        User owner = createOwner();
        Project project = createProject(owner);

        UUID projectId = project.getId();

        UpdateProjectRequest request = new UpdateProjectRequest(
                "AtlasOS Updated",
                "Updated engineering platform",
                ProjectStatus.ACTIVE
        );

        when(projectRepository.findById(projectId))
                .thenReturn(Optional.of(project));

        when(projectRepository.save(any(Project.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ProjectResponse result =
                projectService.updateProject(projectId, request);

        assertEquals("AtlasOS Updated", result.name());
        assertEquals("Updated engineering platform",
                result.description());
        assertEquals(ProjectStatus.ACTIVE, result.status());

        verify(projectRepository).save(project);
    }

    // TEST 7: UPDATE PROJECT THAT DOES NOT EXIST
    @Test
    void shouldThrowExceptionWhenUpdatingNonExistingProject() {

        UUID projectId = UUID.randomUUID();

        UpdateProjectRequest request = new UpdateProjectRequest(
                "Updated Project",
                "Updated description",
                ProjectStatus.ACTIVE
        );

        when(projectRepository.findById(projectId))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> projectService.updateProject(projectId, request)
        );

        verify(projectRepository, never())
                .save(any(Project.class));
    }

    // TEST 8: DELETE PROJECT SUCCESSFULLY
    @Test
    void shouldDeleteProjectSuccessfully() {

        User owner = createOwner();
        Project project = createProject(owner);

        UUID projectId = project.getId();

        when(projectRepository.findById(projectId))
                .thenReturn(Optional.of(project));

        projectService.deleteProject(projectId);

        verify(projectRepository).delete(project);
    }

    // TEST 9: DELETE PROJECT THAT DOES NOT EXIST
    @Test
    void shouldThrowExceptionWhenDeletingNonExistingProject() {

        UUID projectId = UUID.randomUUID();

        when(projectRepository.findById(projectId))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> projectService.deleteProject(projectId)
        );

        verify(projectRepository, never())
                .delete(any(Project.class));
    }
}
