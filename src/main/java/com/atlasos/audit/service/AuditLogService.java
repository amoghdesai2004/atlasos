
package com.atlasos.audit.service;

import com.atlasos.audit.dto.AuditLogResponse;
import com.atlasos.audit.entity.AuditLog;
import com.atlasos.audit.repository.AuditLogRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    // RECORD AN ACTIVITY
    @Transactional
    public void log(
            String action,
            String entityType,
            UUID entityId,
            String description) {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String actorEmail = "SYSTEM";

        if (authentication != null
                && authentication.isAuthenticated()
                && !"anonymousUser".equals(authentication.getPrincipal())) {

            actorEmail = authentication.getName();
        }

        AuditLog auditLog = AuditLog.builder()
                .actorEmail(actorEmail)
                .action(action)
                .entityType(entityType)
                .entityId(entityId)
                .description(description)
                .build();

        auditLogRepository.save(auditLog);
    }

    // GET ALL AUDIT LOGS WITH PAGINATION
    @Transactional(readOnly = true)
    public Page<AuditLogResponse> getAllAuditLogs(Pageable pageable) {

        return auditLogRepository.findAll(pageable)
                .map(this::toResponse);
    }

    // GET AUDIT LOGS BY ACTOR EMAIL
    @Transactional(readOnly = true)
    public Page<AuditLogResponse> getAuditLogsByActor(
            String actorEmail,
            Pageable pageable) {

        return auditLogRepository
                .findByActorEmailContainingIgnoreCase(actorEmail, pageable)
                .map(this::toResponse);
    }

    // GET AUDIT LOGS BY ACTION
    @Transactional(readOnly = true)
    public Page<AuditLogResponse> getAuditLogsByAction(
            String action,
            Pageable pageable) {

        return auditLogRepository
                .findByAction(action, pageable)
                .map(this::toResponse);
    }

    // CONVERT ENTITY INTO RESPONSE DTO
    private AuditLogResponse toResponse(AuditLog log) {

        return new AuditLogResponse(
                log.getId(),
                log.getActorEmail(),
                log.getAction(),
                log.getEntityType(),
                log.getEntityId(),
                log.getDescription(),
                log.getCreatedAt()
        );
    }
}
