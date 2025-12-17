package com.dedsec.zeroknow.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import lombok.Data;

/**
 * NOTE ENTITY - Represents user notes in database
 * 
 * FEATURES:
 * - Stores long text content
 * - Associates notes with username for ownership
 * - Simple structure for demonstration
 * 
 * SECURITY: Controllers ensure users can only access their own notes
 */
@Entity
@Data // Lombok: Auto-generates getters, setters, toString, equals, hashCode
public class Note {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Lob // Large Object - supports long text content
    private String content;

    // Username of note owner - used for authorization
    private String ownerUsername;
}
