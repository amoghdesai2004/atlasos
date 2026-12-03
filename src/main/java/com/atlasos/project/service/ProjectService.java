
package com.atlasos.project.service;

import com.atlasos.common.exception.ResourceNotFoundException;
import com.atlasos.project.dto.CreateProjectRequest;
import com.atlasos.project.dto.ProjectResponse;
import com.atlasos.project.entity.Project;
import com.atlasos.project.entity.ProjectStatus;
import com.atlasos.project.repository.ProjectRepository;
import com.atlasos.user.entity.User;
import com.atlasos.user.repository.UserRepository;
import com.atlasos.project.dto.UpdateProjectRequest;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;

    public ProjectService(
            ProjectRepository projectRepository,
            UserRepository userRepository) {
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
    }

    // Get all projects
    @Transactional(readOnly = true)
    public List<ProjectResponse> getAllProjects() {
        return projectRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // Get project by ID
    @Transactional(readOnly = true)
    public ProjectResponse getProjectById(UUID id) {

        Project project = projectRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Project not found with ID: " + id));

        return toResponse(project);
    }

    // Create a new project
    @Transactional
    public ProjectResponse createProject(CreateProjectRequest request) {

        User owner = userRepository.findById(request.ownerId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found with ID: " + request.ownerId()));

        Project project = new Project();

        project.setName(request.name());
        project.setDescription(request.description());
        project.setStatus(ProjectStatus.PLANNED);
        project.setOwner(owner);

        Project savedProject = projectRepository.save(project);

        return toResponse(savedProject);
    }

    // Convert Entity into Response DTO
    private ProjectResponse toResponse(Project project) {

        return new ProjectResponse(
                project.getId(),
                project.getName(),
                project.getDescription(),
                project.getStatus(),
                project.getOwner().getId(),
                project.getOwner().getName(),
                project.getCreatedAt(),
                project.getUpdatedAt()
        );
    }

    
    // Update an existing project
    @Transactional
    public ProjectResponse updateProject(
            UUID id,
            UpdateProjectRequest request) {

        Project project = projectRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Project not found with ID: " + id));

        project.setName(request.name());
        project.setDescription(request.description());
        project.setStatus(request.status());

        Project updatedProject = projectRepository.save(project);

        return toResponse(updatedProject);
    }

    // Delete a project
    @Transactional
    public void deleteProject(UUID id) {

        Project project = projectRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Project not found with ID: " + id));

        projectRepository.delete(project);
    }



}
