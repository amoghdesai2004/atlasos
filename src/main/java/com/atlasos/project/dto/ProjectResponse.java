
package com.atlasos.project.dto;

import com.atlasos.project.entity.ProjectStatus;

import java.time.Instant;
import java.util.UUID;

public record ProjectResponse(
        UUID id,
        String name,
        String description,
        ProjectStatus status,
        UUID ownerId,
        String ownerName,
        Instant createdAt,
        Instant updatedAt
) {
}
