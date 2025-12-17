package com.dedsec.zeroknow.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.dedsec.zeroknow.model.AuditLog;
import com.dedsec.zeroknow.services.AuditLogService;

@RestController
@RequestMapping("/api/audit")
public class AuditLogController {
    @Autowired
    private AuditLogService auditLogService;


    @GetMapping
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public List<AuditLog> getAuditLogs() {
        // Implementation to retrieve audit logs can be added here
        return auditLogService.getAllAuditLogs();
    }

    @GetMapping("/note/{noteId}")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public List<AuditLog> getNoteAuditLogs(@PathVariable Long noteId) {
        // Implementation to retrieve audit logs for a specific note can be added here
        return auditLogService.getAuditLogsForNote(noteId);
    }
}
