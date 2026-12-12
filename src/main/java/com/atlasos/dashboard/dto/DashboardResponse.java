
package com.atlasos.dashboard.dto;

import java.util.List;

public record DashboardResponse(
        ProjectStatisticsResponse projectStatistics,
        TaskStatisticsResponse taskStatistics,
        List<EngineerWorkloadResponse> engineerWorkload
) {
}
