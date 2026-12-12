
package com.atlasos.task.repository;

import com.atlasos.task.entity.Task;
import com.atlasos.task.entity.TaskStatus;
import com.atlasos.task.entity.TaskPriority;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface TaskRepository extends JpaRepository<Task, UUID>,
        JpaSpecificationExecutor<Task> {

    Page<Task> findByProjectId(UUID projectId, Pageable pageable);

    Page<Task> findByAssigneeId(UUID assigneeId, Pageable pageable);

    Page<Task> findByStatus(TaskStatus status, Pageable pageable);

    Page<Task> findByPriority(TaskPriority priority, Pageable pageable);

    // Count tasks grouped by status
    @Query("""
            SELECT t.status, COUNT(t)
            FROM Task t
            GROUP BY t.status
            """)
    List<Object[]> countTasksByStatus();

    // Count tasks grouped by priority
    @Query("""
            SELECT t.priority, COUNT(t)
            FROM Task t
            GROUP BY t.priority
            """)
    List<Object[]> countTasksByPriority();

    // Count overdue tasks that are not completed
    @Query("""
            SELECT COUNT(t)
            FROM Task t
            WHERE t.dueDate < :today
            AND t.status <> :completedStatus
            """)
    long countOverdueTasks(
            @Param("today") LocalDate today,
            @Param("completedStatus") TaskStatus completedStatus
    );

    // Count tasks assigned to each engineer
    @Query("""
            SELECT t.assignee.id, t.assignee.name, COUNT(t)
            FROM Task t
            WHERE t.assignee IS NOT NULL
            GROUP BY t.assignee.id, t.assignee.name
            """)
    List<Object[]> countTasksByAssignee();
}