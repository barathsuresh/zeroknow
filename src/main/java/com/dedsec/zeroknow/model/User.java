package com.dedsec.zeroknow.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

/**
 * USER ENTITY - Represents application user in database
 * 
 * SECURITY FEATURES:
 * - Password stored as BCrypt hash (never plain text)
 * - Account status flags (locked, expired, enabled)
 * - Two-factor authentication support
 * - Role-based access control (RBAC)
 * - Audit timestamps (created/updated dates)
 * 
 * Used by: Spring Security, UserDetailsService, Controllers
 */
@Entity
@Data
@NoArgsConstructor
@Table(name = "users", uniqueConstraints = {
        @UniqueConstraint(columnNames = "username"),
        @UniqueConstraint(columnNames = "email")
})
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "user_id")
    private Long userId;

    // Username for login (unique, max 20 characters)
    @NotBlank
    @Size(max = 20)
    @Column(name = "username")
    private String userName;

    // Email address (unique, validated format)
    @NotBlank
    @Size(max = 50)
    @Email
    @Column(name = "email")
    private String email;

    // Password hash (BCrypt) - never returned in API responses
    @Size(max = 120)
    @Column(name = "password")
    @JsonIgnore // Exclude from JSON serialization
    private String password;

    // ACCOUNT STATUS FLAGS - Checked by Spring Security during authentication
    private boolean accountNonLocked = true; // False = account locked by admin
    private boolean accountNonExpired = true; // False = account expired
    private boolean credentialsNonExpired = true; // False = password expired
    private boolean enabled = true; // False = account disabled

    // Expiry dates for account and credentials
    private LocalDate credentialsExpiryDate;
    private LocalDate accountExpiryDate;

    // TWO-FACTOR AUTHENTICATION (2FA)
    private String twoFactorSecret; // TOTP secret key for 2FA
    private boolean isTwoFactorEnabled = false; // 2FA enabled flag

    // Signup method tracking ("email" vs "google" vs "github")
    private String signUpMethod;

    // ROLE RELATIONSHIP - Defines user permissions (USER or ADMIN)
    @ManyToOne(fetch = FetchType.EAGER, cascade = { CascadeType.MERGE })
    @JoinColumn(name = "role_id", referencedColumnName = "role_id")
    @JsonBackReference // Prevents circular JSON serialization
    @ToString.Exclude
    private Role role;

    // AUDIT TIMESTAMPS - Automatically managed by Hibernate
    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdDate; // Set once on creation

    @UpdateTimestamp
    private LocalDateTime updatedDate; // Updated on every save

    // Constructor for email/password signup
    public User(String userName, String email, String password) {
        this.userName = userName;
        this.email = email;
        this.password = password;
    }

    // Constructor for OAuth2 signup (no password)
    public User(String userName, String email) {
        this.userName = userName;
        this.email = email;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (!(o instanceof User))
            return false;
        return userId != null && userId.equals(((User) o).getUserId());
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
