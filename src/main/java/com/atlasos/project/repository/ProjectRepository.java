
package com.atlasos.project.repository;

import com.atlasos.project.entity.Project;
import com.atlasos.project.entity.ProjectStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface ProjectRepository extends JpaRepository<Project, UUID> {

    // Count projects grouped by status
    @Query("""
            SELECT p.status, COUNT(p)
            FROM Project p
            GROUP BY p.status
            """)
    List<Object[]> countProjectsByStatus();
}