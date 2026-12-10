
package com.atlasos.task.specification;

import com.atlasos.task.dto.TaskSearchRequest;
import com.atlasos.task.entity.Task;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

@Component
public class TaskSpecificationBuilder {

    public Specification<Task> build(TaskSearchRequest request) {

        Specification<Task> specification =
                (root, query, criteriaBuilder) ->
                        criteriaBuilder.conjunction();

        if (request.keyword() != null &&
                !request.keyword().isBlank()) {

            specification = specification.and(
                    TaskSpecification.hasTitle(request.keyword())
            );
        }

        if (request.status() != null) {

            specification = specification.and(
                    TaskSpecification.hasStatus(request.status())
            );
        }

        if (request.priority() != null) {

            specification = specification.and(
                    TaskSpecification.hasPriority(request.priority())
            );
        }

        if (request.projectId() != null) {

            specification = specification.and(
                    TaskSpecification.hasProjectId(request.projectId())
            );
        }

        if (request.assigneeId() != null) {

            specification = specification.and(
                    TaskSpecification.hasAssigneeId(request.assigneeId())
            );
        }

        if (request.dueDate() != null) {

            specification = specification.and(
                    TaskSpecification.hasDueDate(request.dueDate())
            );
        }

        return specification;
    }
}
