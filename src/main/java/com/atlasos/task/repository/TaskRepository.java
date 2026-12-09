
package com.atlasos.task.repository;

import com.atlasos.task.entity.Task;
import com.atlasos.task.entity.TaskStatus;
import com.atlasos.task.entity.TaskPriority;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface TaskRepository extends JpaRepository<Task, UUID> {

    // Find paginated tasks belonging to a project
    Page<Task> findByProjectId(UUID projectId, Pageable pageable);

    // Find paginated tasks assigned to a particular user
    Page<Task> findByAssigneeId(UUID assigneeId, Pageable pageable);

    // Find paginated tasks by their status
    Page<Task> findByStatus(TaskStatus status, Pageable pageable);

    // Find paginated tasks by their priority
    Page<Task> findByPriority(TaskPriority priority, Pageable pageable);
}
