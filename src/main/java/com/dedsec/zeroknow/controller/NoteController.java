package com.dedsec.zeroknow.controller;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.dedsec.zeroknow.model.Note;
import com.dedsec.zeroknow.services.NoteService;

/**
 * NOTE CONTROLLER - Handles CRUD operations for user notes
 * 
 * ENDPOINTS (all require authentication):
 * - POST /api/notes - Create new note
 * - GET /api/notes - Get all notes for current user
 * - PUT /api/notes/{noteId} - Update existing note
 * - DELETE /api/notes/{noteId} - Delete note
 * 
 * @AuthenticationPrincipal injects currently authenticated user
 *                          Spring Security automatically provides this after
 *                          JWT validation
 */
@RestController
@RequestMapping("/api/notes")
public class NoteController {

    private final NoteService noteService;

    public NoteController(NoteService noteService) {
        this.noteService = noteService;
    }

    /**
     * CREATE NOTE - Saves new note for authenticated user
     * 
     * @AuthenticationPrincipal injects user details from SecurityContext
     */
    @PostMapping
    public Note createNote(@RequestBody String content,
            @AuthenticationPrincipal UserDetails userDetails) {
        // Extract username from authenticated user
        String username = userDetails.getUsername();
        System.out.println("USER DETAILS: " + username);
        // Create note associated with this user
        return noteService.createNoteForUser(username, content);
    }

    /**
     * GET NOTES - Returns all notes belonging to current user
     * Users can only see their own notes (authorization by username)
     */
    @GetMapping
    public List<Note> getUserNotes(@AuthenticationPrincipal UserDetails userDetails) {
        String username = userDetails.getUsername();
        System.out.println("USER DETAILS: " + username);
        // Fetch only notes owned by this user
        return noteService.getNotesForUser(username);
    }

    /**
     * UPDATE NOTE - Modifies existing note content
     * Service layer verifies note belongs to requesting user
     */
    @PutMapping("/{noteId}")
    public Note updateNote(@PathVariable Long noteId,
            @RequestBody String content,
            @AuthenticationPrincipal UserDetails userDetails) {
        String username = userDetails.getUsername();
        // Update only if note belongs to this user
        return noteService.updateNoteForUser(noteId, content, username);
    }

    /**
     * DELETE NOTE - Removes note from database
     * Service layer ensures user owns the note before deletion
     */
    @DeleteMapping("/{noteId}")
    public void deleteNote(@PathVariable Long noteId,
            @AuthenticationPrincipal UserDetails userDetails) {
        String username = userDetails.getUsername();
        // Delete only if note belongs to this user
        noteService.deleteNoteForUser(noteId, username);
    }
}