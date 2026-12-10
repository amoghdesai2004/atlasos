
package com.atlasos.task.specification;

import com.atlasos.task.entity.Task;
import com.atlasos.task.entity.TaskStatus;
import com.atlasos.task.entity.TaskPriority;

import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.UUID;

public class TaskSpecification {

    // Search tasks by title
    public static Specification<Task> hasTitle(String keyword) {

        return (root, query, criteriaBuilder) ->
                criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("title")),
                        "%" + keyword.toLowerCase() + "%"
                );
    }

    // Filter tasks by status
    public static Specification<Task> hasStatus(TaskStatus status) {

        return (root, query, criteriaBuilder) ->
                criteriaBuilder.equal(root.get("status"), status);
    }

    // Filter tasks by priority
    public static Specification<Task> hasPriority(TaskPriority priority) {

        return (root, query, criteriaBuilder) ->
                criteriaBuilder.equal(root.get("priority"), priority);
    }

    // Filter tasks by project ID
    public static Specification<Task> hasProjectId(UUID projectId) {

        return (root, query, criteriaBuilder) ->
                criteriaBuilder.equal(
                        root.get("project").get("id"),
                        projectId
                );
    }

    // Filter tasks by assignee ID
    public static Specification<Task> hasAssigneeId(UUID assigneeId) {

        return (root, query, criteriaBuilder) ->
                criteriaBuilder.equal(
                        root.get("assignee").get("id"),
                        assigneeId
                );
    }

    // Filter tasks by due date
    public static Specification<Task> hasDueDate(LocalDate dueDate) {

        return (root, query, criteriaBuilder) ->
            criteriaBuilder.equal(root.get("dueDate"), dueDate);
    }
}
