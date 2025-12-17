package com.dedsec.zeroknow.services.impl;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import com.dedsec.zeroknow.model.Note;
import com.dedsec.zeroknow.repository.NoteRepository;
import com.dedsec.zeroknow.services.AuditLogService;
import com.dedsec.zeroknow.services.NoteService;

/**
 * NOTE SERVICE IMPLEMENTATION - Business logic for note operations
 * 
 * RESPONSIBILITIES:
 * - Create, read, update, delete notes
 * - Ensure users can only access their own notes
 * - Log audit trail for note operations
 * 
 * @Primary marks this as default implementation if multiple exist
 */
@Service("note")
@Primary
public class NoteServiceImpl implements NoteService {

    @Autowired
    private NoteRepository noteRepository;

    // Logs all note operations for audit trail
    @Autowired
    private AuditLogService auditLogService;

    /**
     * CREATE NOTE - Saves new note and logs creation
     * Associates note with username for ownership
     */
    @Override
    public Note createNoteForUser(String username, String content) {
        Note note = new Note();
        note.setContent(content);
        note.setOwnerUsername(username); // Associate with user
        // Log creation for security audit
        auditLogService.logNoteCreation(username, note);
        return noteRepository.save(note);
    }

    /**
     * UPDATE NOTE - Modifies existing note content
     * Should verify note belongs to user (add validation if needed)
     */
    @Override
    public Note updateNoteForUser(Long noteId, String content, String username) {
        Note note = noteRepository.findById(noteId).orElseThrow(() -> new RuntimeException("Note not found"));
        note.setContent(content);
        // Log update for audit trail
        auditLogService.logNoteUpdate(username, note);
        return noteRepository.save(note);
    }

    /**
     * DELETE NOTE - Removes note from database
     * Should verify note belongs to user (add validation if needed)
     */
    @Override
    public void deleteNoteForUser(Long noteId, String username) {
        Note note = noteRepository.findById(noteId).orElseThrow(
                () -> new RuntimeException("Note not found"));
        // Log deletion before removing
        auditLogService.logNoteDeletion(username, noteId);
        noteRepository.delete(note);
    }

    /**
     * GET NOTES - Returns all notes for specific user
     * Filters by username to ensure users only see their own notes
     */
    @Override
    public List<Note> getNotesForUser(String username) {
        return noteRepository
                .findByOwnerUsername(username); // Query by owner
    }
}