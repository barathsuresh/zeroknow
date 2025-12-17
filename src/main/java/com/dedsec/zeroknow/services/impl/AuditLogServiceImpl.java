package com.dedsec.zeroknow.services.impl;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.dedsec.zeroknow.model.AuditLog;
import com.dedsec.zeroknow.model.Note;
import com.dedsec.zeroknow.repository.AuditLogRepository;
import com.dedsec.zeroknow.services.AuditLogService;

@Service
public class AuditLogServiceImpl implements AuditLogService {
    @Autowired
    private AuditLogRepository auditLogRepository;

    @Override
    public void logNoteCreation(String userName, Note note) {
        // Implementation for logging note creation
        AuditLog log = new AuditLog();
        log.setAction("CREATE_NOTE");
        log.setUsername(userName);
        log.setNoteId(note.getId());
        log.setNoteContent(note.getContent());
        log.setTimestamp(LocalDateTime.now());
        auditLogRepository.save(log);
    }

    @Override
    public void logNoteUpdate(String userName, Note note) {
        // Implementation for logging note update
        AuditLog log = new AuditLog();
        log.setAction("UPDATE_NOTE");
        log.setUsername(userName);
        log.setNoteId(note.getId());
        log.setNoteContent(note.getContent());
        log.setTimestamp(LocalDateTime.now());
        auditLogRepository.save(log);
    }

    @Override
    public void logNoteDeletion(String userName, Long noteId) {
        // Implementation for logging note deletion
        AuditLog log = new AuditLog();
        log.setAction("DELETE_NOTE");
        log.setUsername(userName);
        log.setNoteId(noteId);
        log.setTimestamp(LocalDateTime.now());
        auditLogRepository.save(log);
    }

    @Override
    public List<AuditLog> getAllAuditLogs() {
        // Implementation to retrieve all audit logs
        return auditLogRepository.findAll();
    }

    @Override
    public List<AuditLog> getAuditLogsForNote(Long noteId) {
        return auditLogRepository.findByNoteId(noteId);
    }

}
