package com.dedsec.zeroknow.services;

import java.util.List;

import com.dedsec.zeroknow.model.AuditLog;
import com.dedsec.zeroknow.model.Note;

public interface AuditLogService {

    void logNoteCreation(String userName, Note note);

    void logNoteUpdate(String userName, Note note);

    void logNoteDeletion(String userName, Long noteId);

    List<AuditLog> getAllAuditLogs();

    List<AuditLog> getAuditLogsForNote(Long noteId);

}
