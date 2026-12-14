
package com.atlasos.audit.controller;

import com.atlasos.audit.dto.AuditLogResponse;
import com.atlasos.audit.service.AuditLogService;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;

import org.springframework.security.access.prepost.PreAuthorize;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/audit-logs")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AuditLogController {

    private final AuditLogService auditLogService;

    // GET ALL AUDIT LOGS
    @GetMapping
    public Page<AuditLogResponse> getAllAuditLogs(
            @PageableDefault(
                    size = 10,
                    sort = "createdAt",
                    direction = Sort.Direction.DESC
            ) Pageable pageable) {

        return auditLogService.getAllAuditLogs(pageable);
    }

    // FILTER AUDIT LOGS BY ACTOR EMAIL
    @GetMapping("/actor")
    public Page<AuditLogResponse> getAuditLogsByActor(
            @RequestParam String email,
            Pageable pageable) {

        return auditLogService.getAuditLogsByActor(email, pageable);
    }

    // FILTER AUDIT LOGS BY ACTION
    @GetMapping("/action")
    public Page<AuditLogResponse> getAuditLogsByAction(
            @RequestParam String action,
            Pageable pageable) {

        return auditLogService.getAuditLogsByAction(action, pageable);
    }
}
