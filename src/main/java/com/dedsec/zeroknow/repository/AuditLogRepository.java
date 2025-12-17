package com.dedsec.zeroknow.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.dedsec.zeroknow.model.AuditLog;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    List<AuditLog> findByNoteId(Long noteId);
}
