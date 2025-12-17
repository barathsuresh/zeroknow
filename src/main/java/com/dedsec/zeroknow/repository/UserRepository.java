package com.dedsec.zeroknow.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.dedsec.zeroknow.model.User;

/**
 * USER REPOSITORY - Database access layer for User entity
 * 
 * Extends JpaRepository for automatic CRUD operations:
 * - save(), findById(), findAll(), delete(), etc.
 * 
 * Custom query methods follow Spring Data naming conventions:
 * - findBy{FieldName} automatically generates SELECT query
 * - existsBy{FieldName} generates EXISTS query
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    // Find user by username (used during login)
    Optional<User> findByUserName(String username);

    // Check if username exists (used during registration validation)
    boolean existsByUserName(String username);

    // Check if email exists (used during registration validation)
    Boolean existsByEmail(String email);

    // Find user by email (used for OAuth2 and password reset)
    Optional<User> findByEmail(String email);
}
