
package com.atlasos.audit.dto;

import java.time.Instant;
import java.util.UUID;

public record AuditLogResponse(
        UUID id,
        String actorEmail,
        String action,
        String entityType,
        UUID entityId,
        String description,
        Instant createdAt
) {
}
