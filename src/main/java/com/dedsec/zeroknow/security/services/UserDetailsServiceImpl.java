package com.dedsec.zeroknow.security.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.dedsec.zeroknow.model.User;
import com.dedsec.zeroknow.repository.UserRepository;

import jakarta.transaction.Transactional;

/**
 * USER DETAILS SERVICE - Loads user from database for authentication
 * 
 * WORKFLOW:
 * 1. Spring Security calls this during login/JWT validation
 * 2. Receives username as parameter
 * 3. Queries database for user
 * 4. Converts User entity to UserDetails (Spring Security format)
 * 5. Returns UserDetails with username, password, and authorities
 * 
 * Used by: AuthenticationManager (login) and AuthTokenFilter (JWT validation)
 */
@Service
public class UserDetailsServiceImpl implements UserDetailsService {
    @Autowired
    UserRepository userRepository;

    /**
     * Loads user by username from database
     * Called automatically by Spring Security during authentication
     */
    @Override
    @Transactional
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        // Find user in database
        User user = userRepository.findByUserName(username)
                .orElseThrow(() -> new UsernameNotFoundException("User Not Found with username: " + username));

        // Convert to Spring Security UserDetails format
        return UserPrincipal.build(user);
    }
}
