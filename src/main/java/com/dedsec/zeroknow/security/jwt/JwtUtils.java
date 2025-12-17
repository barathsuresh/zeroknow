package com.dedsec.zeroknow.security.jwt;

import java.security.Key;
import java.util.Date;
import java.util.stream.Collectors;

import javax.crypto.SecretKey;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.dedsec.zeroknow.security.services.UserPrincipal;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.UnsupportedJwtException;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.http.HttpServletRequest;

/**
 * JWT UTILITY CLASS - Handles JWT token generation, validation, and parsing
 * 
 * JWT (JSON Web Token) is used for stateless authentication:
 * - User logs in → Server generates JWT → Client stores JWT
 * - Client sends JWT in Authorization header → Server validates JWT
 * - No session storage needed on server
 */
@Component
public class JwtUtils {
    private static final Logger logger = LoggerFactory.getLogger(JwtUtils.class);

    // Secret key from application.yaml (must be 256+ bits)
    @Value("${spring.app.jwtSecret}")
    private String jwtSecret;

    // Token expiration time in milliseconds (2 days)
    @Value("${spring.app.jwtExpirationMs}")
    private int jwtExpirationMs;

    /** Extracts JWT token from Authorization header (format: "Bearer <token>") */
    public String getJwtFromHeader(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        logger.debug("Authorization Header: {}", bearerToken);
        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7); // Remove "Bearer " prefix
        }
        return null;
    }

    /**
     * Generates JWT token after successful login
     * Token contains: username, roles, 2FA status, issued time, expiration time
     */
    public String generateTokenFromUsername(UserPrincipal userDetails) {
        String username = userDetails.getUsername();
        String roles = userDetails.getAuthorities().stream()
                .map(auth -> auth.getAuthority())
                .collect(Collectors.joining(","));
        return Jwts.builder()
                .subject(username) // Store username in token
                .claim("roles", roles)
                .claim("is2faEnabled", userDetails.is2faEnabled()) // Fixed: was "is2faEnable"
                .issuedAt(new Date()) // Current timestamp
                .expiration(new Date((new Date()).getTime() + jwtExpirationMs)) // Expiry time
                .signWith(key()) // Sign with secret key
                .compact();
    }

    /** Extracts username from JWT token */
    public String getUserNameFromJwtToken(String token) {
        return Jwts.parser()
                .verifyWith((SecretKey) key())
                .build().parseSignedClaims(token)
                .getPayload().getSubject(); // Returns username
    }

    /** Generates signing key from Base64-encoded secret */
    private Key key() {
        return Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtSecret));
    }

    /**
     * Validates JWT token
     * Checks: signature, expiration, format
     * Returns: true if valid, false if invalid/expired
     */
    public boolean validateJwtToken(String authToken) {
        try {
            Jwts.parser().verifyWith((SecretKey) key()).build().parseSignedClaims(authToken);
            return true; // Token is valid
        } catch (MalformedJwtException e) {
            logger.error("Invalid JWT token: {}", e.getMessage());
        } catch (ExpiredJwtException e) {
            logger.error("JWT token is expired: {}", e.getMessage());
        } catch (UnsupportedJwtException e) {
            logger.error("JWT token is unsupported: {}", e.getMessage());
        } catch (IllegalArgumentException e) {
            logger.error("JWT claims string is empty: {}", e.getMessage());
        }
        return false; // Token validation failed
    }
}
