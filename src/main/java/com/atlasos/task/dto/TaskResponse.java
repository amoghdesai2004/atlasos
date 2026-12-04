
package com.atlasos.task.dto;

import com.atlasos.task.entity.TaskPriority;
import com.atlasos.task.entity.TaskStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record TaskResponse(
        UUID id,
        String title,
        String description,
        TaskStatus status,
        TaskPriority priority,
        UUID projectId,
        String projectName,
        UUID assigneeId,
        String assigneeName,
        LocalDate dueDate,
        Instant createdAt,
        Instant updatedAt
) {
}
