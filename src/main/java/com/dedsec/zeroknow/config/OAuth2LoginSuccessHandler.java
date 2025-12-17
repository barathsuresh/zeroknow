package com.dedsec.zeroknow.config;

import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import com.dedsec.zeroknow.model.AppRole;
import com.dedsec.zeroknow.model.Role;
import com.dedsec.zeroknow.model.User;
import com.dedsec.zeroknow.repository.RoleRepository;
import com.dedsec.zeroknow.security.jwt.JwtUtils;
import com.dedsec.zeroknow.security.services.UserPrincipal;
import com.dedsec.zeroknow.services.UserService;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

/**
 * OAUTH2 SUCCESS HANDLER - Handles successful OAuth2 login (Google/GitHub)
 * 
 * WORKFLOW:
 * 1. User clicks "Login with Google/GitHub"
 * 2. OAuth provider authenticates user
 * 3. This handler receives authentication data
 * 4. Check if user exists in database (create if not)
 * 5. Generate JWT token for our application
 * 6. Redirect to frontend with JWT token
 * 
 * This bridges OAuth2 authentication with our JWT-based system
 */
@Component
@RequiredArgsConstructor
public class OAuth2LoginSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {

    // Service to manage user data
    @Autowired
    private final UserService userService;

    // JWT utility for token generation
    @Autowired
    private final JwtUtils jwtUtils;

    // Repository to fetch user roles
    @Autowired
    RoleRepository roleRepository;

    // Frontend URL for redirect after OAuth2 login
    @Value("${frontend.url}")
    private String frontendUrl;

    // Username extracted from OAuth2 provider
    String username;
    // Attribute key for user ID (differs by provider)
    String idAttributeKey;

    /**
     * Called when OAuth2 login succeeds
     * Processes user data, creates account if needed, generates JWT, and redirects
     * to frontend
     */
    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
            Authentication authentication) throws ServletException, IOException {
        // Cast authentication to OAuth2 token
        OAuth2AuthenticationToken oAuth2AuthenticationToken = (OAuth2AuthenticationToken) authentication;

        // Check if login is from GitHub or Google
        if ("github".equals(oAuth2AuthenticationToken.getAuthorizedClientRegistrationId())
                || "google".equals(oAuth2AuthenticationToken.getAuthorizedClientRegistrationId())) {
            // Extract user attributes from OAuth2 provider
            DefaultOAuth2User principal = (DefaultOAuth2User) authentication.getPrincipal();
            Map<String, Object> attributes = principal.getAttributes();
            String email = attributes.getOrDefault("email", "").toString();
            String name = attributes.getOrDefault("name", "").toString();
            // Extract username based on provider (GitHub vs Google)
            if ("github".equals(oAuth2AuthenticationToken.getAuthorizedClientRegistrationId())) {
                username = attributes.getOrDefault("login", "").toString(); // GitHub uses 'login'
                idAttributeKey = "id"; // GitHub's unique identifier
            } else if ("google".equals(oAuth2AuthenticationToken.getAuthorizedClientRegistrationId())) {
                username = email.split("@")[0]; // Google: extract from email
                idAttributeKey = "sub"; // Google's unique identifier (subject)
            } else {
                username = "";
                idAttributeKey = "id";
            }
            System.out.println("HELLO OAUTH: " + email + " : " + name + " : " + username);

            // Check if user already exists in database
            userService.findByEmail(email)
                    .ifPresentOrElse(user -> {
                        // USER EXISTS - Update authentication with existing user's role
                        DefaultOAuth2User oauthUser = new DefaultOAuth2User(
                                List.of(new SimpleGrantedAuthority(user.getRole().getRoleName().name())),
                                attributes,
                                idAttributeKey);
                        Authentication securityAuth = new OAuth2AuthenticationToken(
                                oauthUser,
                                List.of(new SimpleGrantedAuthority(user.getRole().getRoleName().name())),
                                oAuth2AuthenticationToken.getAuthorizedClientRegistrationId());
                        // Set authentication in SecurityContext
                        SecurityContextHolder.getContext().setAuthentication(securityAuth);
                    }, () -> {
                        // USER DOES NOT EXIST - Create new user account
                        // Create new user from OAuth2 data
                        User newUser = new User();
                        // Fetch default ROLE_USER from database
                        Optional<Role> userRole = roleRepository.findByRoleName(AppRole.ROLE_USER);
                        if (userRole.isPresent()) {
                            newUser.setRole(userRole.get()); // Assign default user role
                        } else {
                            // Role must exist (created in SecurityConfiguration.initData)
                            throw new RuntimeException("Default role not found");
                        }
                        // Set user details from OAuth2 provider
                        newUser.setEmail(email);
                        newUser.setUserName(username);
                        newUser.setSignUpMethod(oAuth2AuthenticationToken.getAuthorizedClientRegistrationId()); // 'github'
                                                                                                                // or
                                                                                                                // 'google'
                        // Save new user to database
                        userService.registerUser(newUser);
                        // Create OAuth2 user with new user's role
                        DefaultOAuth2User oauthUser = new DefaultOAuth2User(
                                List.of(new SimpleGrantedAuthority(newUser.getRole().getRoleName().name())),
                                attributes,
                                idAttributeKey);
                        // Create authentication token
                        Authentication securityAuth = new OAuth2AuthenticationToken(
                                oauthUser,
                                List.of(new SimpleGrantedAuthority(newUser.getRole().getRoleName().name())),
                                oAuth2AuthenticationToken.getAuthorizedClientRegistrationId());
                        // Set authentication in SecurityContext
                        SecurityContextHolder.getContext().setAuthentication(securityAuth);
                    });
        }
        // Always use default target URL (frontend with JWT)
        this.setAlwaysUseDefaultTargetUrl(true);

        // GENERATE JWT TOKEN - Convert OAuth2 authentication to JWT for our app
        DefaultOAuth2User oauth2User = (DefaultOAuth2User) authentication.getPrincipal();
        Map<String, Object> attributes = oauth2User.getAttributes();

        // Extract user email from OAuth2 attributes
        String email = (String) attributes.get("email");
        System.out.println("OAuth2LoginSuccessHandler: " + username + " : " + email);

        // Get user authorities from OAuth2
        Set<SimpleGrantedAuthority> authorities = new HashSet<>(oauth2User.getAuthorities().stream()
                .map(authority -> new SimpleGrantedAuthority(authority.getAuthority()))
                .collect(Collectors.toList()));

        // Fetch user from database to get our application's role
        User user = userService.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found after OAuth2 login"));

        // Add our application's role to authorities
        authorities.add(new SimpleGrantedAuthority(user.getRole().getRoleName().name()));

        // Create UserPrincipal for JWT generation
        UserPrincipal userDetails = new UserPrincipal(
                null, // User ID (not needed for JWT)
                username,
                email,
                null, // Password (not needed for OAuth2)
                user.isTwoFactorEnabled(), // Use actual user's 2FA status
                authorities); // User roles

        // Generate JWT token for our application
        String jwtToken = jwtUtils.generateTokenFromUsername(userDetails);

        // Check if user has 2FA enabled
        if (user.isTwoFactorEnabled()) {
            // Redirect to 2FA verification page with token
            String targetUrl = UriComponentsBuilder.fromUriString(frontendUrl + "/oauth2/redirect")
                    .queryParam("token", jwtToken)
                    .queryParam("requires2fa", "true") // Flag for 2FA requirement
                    .build().toUriString();
            this.setDefaultTargetUrl(targetUrl);
            super.onAuthenticationSuccess(request, response, authentication);
            return;
        }

        // Build redirect URL with JWT token as query parameter
        // Frontend will extract token and store it (localStorage/cookie)
        String targetUrl = UriComponentsBuilder.fromUriString(frontendUrl + "/oauth2/redirect")
                .queryParam("token", jwtToken) // Pass JWT to frontend
                .build().toUriString();

        // Set redirect URL
        this.setDefaultTargetUrl(targetUrl);

        // Execute redirect to frontend
        super.onAuthenticationSuccess(request, response, authentication);
    }
}