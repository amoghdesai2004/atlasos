
package com.atlasos.dashboard.dto;

import com.atlasos.project.entity.ProjectStatus;
import java.util.Map;

public record ProjectStatisticsResponse(
        long totalProjects,
        Map<ProjectStatus, Long> projectsByStatus
) {
}
