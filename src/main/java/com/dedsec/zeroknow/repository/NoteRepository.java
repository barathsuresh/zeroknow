package com.dedsec.zeroknow.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.dedsec.zeroknow.model.Note;

/**
 * NOTE REPOSITORY - Database access layer for Note entity
 * 
 * Provides CRUD operations and custom queries for notes
 * Spring Data JPA automatically implements these methods
 */
public interface NoteRepository extends JpaRepository<Note, Long> {
    /**
     * Find all notes belonging to specific user
     * Query generated: SELECT * FROM note WHERE owner_username = ?
     * Used to ensure users only see their own notes
     */
    List<Note> findByOwnerUsername(String ownerUsername);
}
