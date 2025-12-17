package com.dedsec.zeroknow.security.filters;

import java.io.IOException;

import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * CUSTOM LOGGING FILTER - Logs all incoming requests and responses
 * 
 * WORKFLOW:
 * 1. Log incoming request URI
 * 2. Pass request to next filter
 * 3. Log response status code
 * 
 * Useful for debugging and monitoring application traffic
 */
@Component
public class CustomLoggingFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        // Log incoming request
        System.out.println("CustomLoggingFilter - Request URI: " + request.getRequestURI());

        // Continue filter chain
        filterChain.doFilter(request, response);

        // Log response status
        System.out.println("CustomLoggingFilter - Response Status: " + response.getStatus());
    }
}
