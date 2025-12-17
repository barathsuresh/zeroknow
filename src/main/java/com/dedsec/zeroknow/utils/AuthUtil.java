package com.dedsec.zeroknow.utils;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import com.dedsec.zeroknow.model.User;
import com.dedsec.zeroknow.repository.UserRepository;

/**
 * AUTH UTILITY - Helper class to get currently authenticated user
 * 
 * USAGE:
 * - Get user ID of logged-in user
 * - Get full User entity of logged-in user
 * 
 * HOW IT WORKS:
 * 1. Spring Security stores authentication in SecurityContext
 * 2. AuthTokenFilter sets this during JWT validation
 * 3. This utility extracts username from SecurityContext
 * 4. Queries database to get full user details
 */
@Component
public class AuthUtil {

    @Autowired
    UserRepository userRepository;

    /**
     * Returns user ID of currently authenticated user
     * Throws exception if user not found (shouldn't happen if authenticated)
     */
    public Long loggedInUserId() {
        // Get authentication from SecurityContext (set by AuthTokenFilter)
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        // Find user by username
        User user = userRepository.findByUserName(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        return user.getUserId();
    }

    /**
     * Returns full User entity of currently authenticated user
     * Used when you need more than just user ID
     */
    public User loggedInUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return userRepository.findByUserName(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
    }
}
