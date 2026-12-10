
package com.atlasos.task.dto;

import com.atlasos.task.entity.TaskStatus;
import com.atlasos.task.entity.TaskPriority;

import java.time.LocalDate;
import java.util.UUID;

public record TaskSearchRequest(

        String keyword,

        TaskStatus status,

        TaskPriority priority,

        UUID projectId,

        UUID assigneeId,

        LocalDate dueDate

) {
}
