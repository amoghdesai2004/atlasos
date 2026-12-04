
package com.atlasos.task.repository;

import com.atlasos.task.entity.Task;
import com.atlasos.task.entity.TaskStatus;
import com.atlasos.task.entity.TaskPriority;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TaskRepository extends JpaRepository<Task, UUID> {

    // Find all tasks belonging to a project
    List<Task> findByProjectId(UUID projectId);

    // Find all tasks assigned to a particular user
    List<Task> findByAssigneeId(UUID assigneeId);

    // Find tasks by their status
    List<Task> findByStatus(TaskStatus status);

    // Find tasks by their priority
    List<Task> findByPriority(TaskPriority priority);
}
