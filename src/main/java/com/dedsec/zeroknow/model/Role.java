package com.dedsec.zeroknow.model;

import java.util.HashSet;
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonBackReference;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

/**
 * ROLE ENTITY - Defines user roles and permissions
 * 
 * ROLE-BASED ACCESS CONTROL (RBAC):
 * - Each user has ONE role
 * - Each role has specific permissions
 * - Roles defined in AppRole enum (ROLE_USER, ROLE_ADMIN)
 * 
 * Used by: Spring Security for authorization (@PreAuthorize, hasRole())
 */
@Entity
@NoArgsConstructor
@AllArgsConstructor
@Data
@Table(name = "roles")
public class Role {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "role_id")
    private Integer roleId;

    // Role name from AppRole enum (ROLE_USER or ROLE_ADMIN)
    @ToString.Exclude
    @Enumerated(EnumType.STRING) // Store as string in database
    @Column(length = 20, name = "role_name")
    private AppRole roleName;

    // One role can be assigned to many users
    @OneToMany(mappedBy = "role", fetch = FetchType.LAZY, cascade = { CascadeType.MERGE })
    @JsonBackReference // Prevents circular reference in JSON
    @ToString.Exclude
    private Set<User> users = new HashSet<>();

    // Constructor for role creation (used in SecurityConfiguration.initData)
    public Role(AppRole roleName) {
        this.roleName = roleName;
    }
}
