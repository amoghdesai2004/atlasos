
package com.atlasos.project.service;

import com.atlasos.common.exception.ResourceNotFoundException;
import com.atlasos.project.dto.CreateProjectRequest;
import com.atlasos.project.dto.ProjectResponse;
import com.atlasos.project.dto.UpdateProjectRequest;
import com.atlasos.project.entity.Project;
import com.atlasos.project.entity.ProjectStatus;
import com.atlasos.project.repository.ProjectRepository;
import com.atlasos.user.entity.User;
import com.atlasos.user.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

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

    // GET ALL PROJECTS WITH PAGINATION
    @Transactional(readOnly = true)
    public Page<ProjectResponse> getAllProjects(Pageable pageable) {

        return projectRepository.findAll(pageable)
                .map(this::toResponse);
    }

    // GET PROJECT BY ID
    @Transactional(readOnly = true)
    public ProjectResponse getProjectById(UUID id) {

        Project project = projectRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Project not found with ID: " + id));

        return toResponse(project);
    }

    // CREATE A NEW PROJECT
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

    // UPDATE AN EXISTING PROJECT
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

    // DELETE A PROJECT
    @Transactional
    public void deleteProject(UUID id) {

        Project project = projectRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Project not found with ID: " + id));

        projectRepository.delete(project);
    }

    // ENTITY TO DTO MAPPING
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
}
