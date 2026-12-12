
package com.atlasos.dashboard.dto;

import java.util.UUID;

public record EngineerWorkloadResponse(
        UUID engineerId,
        String engineerName,
        long assignedTasks
) {
}
