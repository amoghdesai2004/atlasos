
package com.atlasos.project.controller;

import com.atlasos.project.dto.CreateProjectRequest;
import com.atlasos.project.dto.ProjectResponse;
import com.atlasos.project.dto.UpdateProjectRequest;
import com.atlasos.project.service.ProjectService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/projects")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    // GET ALL PROJECTS WITH PAGINATION
    @GetMapping
    public Page<ProjectResponse> getAllProjects(
            @PageableDefault(
                    size = 10,
                    sort = "createdAt",
                    direction = Sort.Direction.DESC
            ) Pageable pageable) {

        return projectService.getAllProjects(pageable);
    }

    // GET PROJECT BY ID
    @GetMapping("/{id}")
    public ProjectResponse getProjectById(
            @PathVariable UUID id) {

        return projectService.getProjectById(id);
    }

    // CREATE PROJECT
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProjectResponse createProject(
            @Valid @RequestBody CreateProjectRequest request) {

        return projectService.createProject(request);
    }

    // UPDATE PROJECT
    @PutMapping("/{id}")
    public ProjectResponse updateProject(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateProjectRequest request) {

        return projectService.updateProject(id, request);
    }

    // DELETE PROJECT
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteProject(
            @PathVariable UUID id) {

        projectService.deleteProject(id);
    }
}
