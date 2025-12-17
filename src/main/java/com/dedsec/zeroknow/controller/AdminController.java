package com.dedsec.zeroknow.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.dedsec.zeroknow.dto.UserDTO;
import com.dedsec.zeroknow.model.Role;
import com.dedsec.zeroknow.model.User;
import com.dedsec.zeroknow.repository.RoleRepository;
import com.dedsec.zeroknow.services.UserService;

/**
 * ADMIN CONTROLLER - Manages user accounts and permissions (Admin only)
 * 
 * SECURITY: All endpoints require ROLE_ADMIN (configured in
 * SecurityConfiguration)
 * Authorization: @PreAuthorize can be applied at class or method level
 * 
 * ENDPOINTS:
 * - GET /api/admin/getusers - List all users
 * - GET /api/admin/user/{id} - Get user details
 * - PUT /api/admin/update-role - Change user role
 * - PUT /api/admin/update-lock-status - Lock/unlock account
 * - PUT /api/admin/update-expiry-status - Set account expiration
 * - PUT /api/admin/update-enabled-status - Enable/disable account
 * - PUT /api/admin/update-credentials-expiry-status - Expire password
 * - GET /api/admin/roles - Get all available roles
 */
@RestController
@RequestMapping("/api/admin")
// @PreAuthorize("hasRole('ROLE_ADMIN')") // Can enforce at class level
public class AdminController {

    @Autowired
    UserService userService;

    @Autowired
    RoleRepository roleRepository;

    /**
     * GET ALL USERS - Returns list of all registered users
     * Admin can view all user accounts for management
     */
    // @PreAuthorize("hasRole('ROLE_ADMIN')") // Can enforce at method level
    @GetMapping("/getusers")
    public ResponseEntity<List<User>> getAllUsers() {
        return new ResponseEntity<>(userService.getAllUsers(), HttpStatus.OK);
    }

    /**
     * UPDATE USER ROLE - Changes user's role (USER → ADMIN or ADMIN → USER)
     * Affects user's access permissions throughout application
     */
    @PutMapping("/update-role")
    public ResponseEntity<String> updateUserRole(@RequestParam Long userId,
            @RequestParam String roleName) {
        userService.updateUserRole(userId, roleName);
        return ResponseEntity.ok("User role updated");
    }

    /**
     * GET USER DETAILS - Fetches detailed information for specific user
     * Returns DTO (Data Transfer Object) excluding sensitive fields
     */
    @GetMapping("/user/{id}")
    public ResponseEntity<UserDTO> getUser(@PathVariable Long id) {
        return new ResponseEntity<>(userService.getUserById(id), HttpStatus.OK);
    }

    /**
     * UPDATE LOCK STATUS - Locks or unlocks user account
     * Locked accounts cannot log in (UserDetailsService checks this)
     */
    @PutMapping("/update-lock-status")
    public ResponseEntity<String> updateAccountLockStatus(@RequestParam Long userId, @RequestParam boolean lock) {
        userService.updateAccountLockStatus(userId, lock);
        return ResponseEntity.ok("Account lock status updated");
    }

    /**
     * GET ALL ROLES - Returns available roles in system
     * Used by admin UI to show role options
     */
    @GetMapping("/roles")
    public List<Role> getAllRoles() {
        return roleRepository.findAll();
    }

    /**
     * UPDATE EXPIRY STATUS - Sets account expiration
     * Expired accounts cannot authenticate
     */
    @PutMapping("/update-expiry-status")
    public ResponseEntity<String> updateAccountExpiryStatus(@RequestParam Long userId, @RequestParam boolean expire) {
        userService.updateAccountExpiryStatus(userId, expire);
        return ResponseEntity.ok("Account expiry status updated");
    }

    /**
     * UPDATE ENABLED STATUS - Enables or disables account
     * Disabled accounts cannot log in
     */
    @PutMapping("/update-enabled-status")
    public ResponseEntity<String> updateAccountEnabledStatus(@RequestParam Long userId, @RequestParam boolean enabled) {
        userService.updateAccountEnabledStatus(userId, enabled);
        return ResponseEntity.ok("Account enabled status updated");
    }

    /**
     * UPDATE CREDENTIALS EXPIRY - Forces password expiration
     * User must reset password before next login
     */
    @PutMapping("/update-credentials-expiry-status")
    public ResponseEntity<String> updateCredentialsExpiryStatus(@RequestParam Long userId,
            @RequestParam boolean expire) {
        userService.updateCredentialsExpiryStatus(userId, expire);
        return ResponseEntity.ok("Credentials expiry status updated");
    }

    @PutMapping("/update-password")
    public ResponseEntity<String> updatePassword(@RequestParam Long userId, @RequestParam String password) {
        try {
            userService.updatePassword(userId, password);
            return ResponseEntity.ok("Password updated");
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }
}
