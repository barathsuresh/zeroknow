package com.dedsec.zeroknow.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * WEB CONFIGURATION - Configures CORS (Cross-Origin Resource Sharing)
 * 
 * CORS allows frontend (localhost:3000) to communicate with backend
 * (localhost:8080)
 * Without CORS, browsers block requests between different origins (security
 * feature)
 * 
 * WORKFLOW:
 * 1. Browser sends preflight OPTIONS request
 * 2. Server responds with allowed origins/methods/headers
 * 3. Browser allows/blocks actual request based on response
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    // Frontend URL from application.yaml (e.g., http://localhost:3000)
    @Value("${frontend.url}")
    private String frontendUrl;

    /**
     * Configures CORS for all API endpoints
     * Allows frontend to make requests to backend
     */
    @Bean
    public WebMvcConfigurer corsConfigurer() {
        return new WebMvcConfigurer() {
            @Override
            public void addCorsMappings(CorsRegistry registry) {
                // NOTES API - Configure CORS for note endpoints
                registry.addMapping("/api/notes/**")
                        .allowedOrigins(frontendUrl) // Allow requests from frontend only
                        .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS") // HTTP methods
                        .allowedHeaders("*") // Allow all headers (Authorization, Content-Type, etc.)
                        .allowCredentials(true) // Allow cookies/credentials
                        .maxAge(3600); // Cache preflight response for 1 hour

                // OTHER API - Additional API endpoints
                registry.addMapping("/api/other/**")
                        .allowedOrigins(frontendUrl)
                        .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                        .allowedHeaders("*")
                        .allowCredentials(true)
                        .maxAge(3600);

                // GLOBAL CORS - Apply to all endpoints
                registry.addMapping("/**")
                        .allowedOrigins(frontendUrl) // Only allow configured frontend
                        .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                        .allowedHeaders("*") // Include Authorization header for JWT
                        .allowCredentials(true) // Required for cookies and Authorization header
                        .maxAge(3600); // Cache for 1 hour to reduce preflight requests
            }
        };
    }
}
