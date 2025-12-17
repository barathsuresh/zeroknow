package com.dedsec.zeroknow.dto;

import lombok.Data;

/**
 * LOGIN REQUEST DTO - Data Transfer Object for login requests
 * 
 * Used by: AuthController.authenticateUser()
 * Contains: username and password from client
 * 
 * DTOs decouple API structure from internal entities
 */
@Data
public class LoginRequestDTO {
    // Username entered by user
    private String username;

    // Plain text password (will be compared with BCrypt hash)
    private String password;
}
