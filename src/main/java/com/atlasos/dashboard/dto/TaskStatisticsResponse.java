
package com.atlasos.dashboard.dto;

import com.atlasos.task.entity.TaskStatus;
import com.atlasos.task.entity.TaskPriority;
import java.util.Map;

public record TaskStatisticsResponse(
        long totalTasks,
        Map<TaskStatus, Long> tasksByStatus,
        Map<TaskPriority, Long> tasksByPriority,
        long overdueTasks,
        double completionRate
) {
}
