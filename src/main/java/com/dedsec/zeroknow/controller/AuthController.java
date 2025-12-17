package com.dedsec.zeroknow.controller;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.dedsec.zeroknow.dto.LoginRequestDTO;
import com.dedsec.zeroknow.dto.LoginResponseDTO;
import com.dedsec.zeroknow.dto.MessageResponse;
import com.dedsec.zeroknow.dto.SignupRequest;
import com.dedsec.zeroknow.dto.UserInfoResponse;
import com.dedsec.zeroknow.model.AppRole;
import com.dedsec.zeroknow.model.Role;
import com.dedsec.zeroknow.model.User;
import com.dedsec.zeroknow.repository.RoleRepository;
import com.dedsec.zeroknow.repository.UserRepository;
import com.dedsec.zeroknow.security.jwt.JwtUtils;
import com.dedsec.zeroknow.security.services.UserPrincipal;
import com.dedsec.zeroknow.services.TotpService;
import com.dedsec.zeroknow.services.UserService;
import com.dedsec.zeroknow.utils.AuthUtil;
import com.warrenstrange.googleauth.GoogleAuthenticatorKey;

import jakarta.validation.Valid;

/**
 * AUTHENTICATION CONTROLLER - Handles user registration, login, password reset,
 * and 2FA
 * 
 * ENDPOINTS:
 * - POST /api/auth/public/signin - Login (public)
 * - POST /api/auth/public/signup - Register new user (public)
 * - POST /api/auth/public/forgot-password - Request password reset (public)
 * - POST /api/auth/public/reset-password - Reset password with token (public)
 * - GET /api/auth/user - Get current user details (authenticated)
 * - POST /api/auth/enable-2fa - Enable two-factor authentication
 * - POST /api/auth/disable-2fa - Disable two-factor authentication
 * - POST /api/auth/verify-2fa - Verify 2FA code
 * 
 * WORKFLOW: Client → Controller → AuthenticationManager → UserDetailsService →
 * Database
 */
@RestController
@RequestMapping("/api/auth")
// @CrossOrigin - CORS configured globally in WebConfig.java
public class AuthController {
    private static final Logger logger = LoggerFactory.getLogger(AuthController.class);

    // Authenticates username/password during login
    @Autowired
    AuthenticationManager authenticationManager;

    // Generates and validates JWT tokens
    @Autowired
    JwtUtils jwtUtils;

    // Database access for user operations
    @Autowired
    UserRepository userRepository;

    // Encrypts passwords using BCrypt
    @Autowired
    PasswordEncoder encoder;

    // Manages user roles (USER, ADMIN)
    @Autowired
    RoleRepository roleRepository;

    // Business logic for user management
    @Autowired
    UserService userService;

    // Utility to get currently logged-in user
    @Autowired
    AuthUtil authUtil;

    // Two-factor authentication service
    @Autowired
    TotpService totpService;

    /**
     * LOGIN ENDPOINT - Authenticates user and returns JWT token
     * 
     * WORKFLOW:
     * 1. Receive username and password
     * 2. Authenticate with AuthenticationManager
     * 3. Generate JWT token
     * 4. Return token + user details
     */
    @PostMapping("/public/signin")
    public ResponseEntity<?> authenticateUser(@RequestBody LoginRequestDTO loginRequest) {
        Authentication authentication;
        try {
            // Step 1: Authenticate username/password
            // This calls UserDetailsServiceImpl to load user and verify password
            authentication = authenticationManager
                    .authenticate(new UsernamePasswordAuthenticationToken(loginRequest.getUsername(),
                            loginRequest.getPassword()));
        } catch (AuthenticationException exception) {
            // Login failed - invalid credentials
            Map<String, Object> map = new HashMap<>();
            map.put("message", "Bad credentials");
            map.put("status", false);
            return new ResponseEntity<Object>(map, HttpStatus.NOT_FOUND);
        }

        // Step 2: Set authentication in SecurityContext
        SecurityContextHolder.getContext().setAuthentication(authentication);

        // Step 3: Get authenticated user details
        UserPrincipal userDetails = (UserPrincipal) authentication.getPrincipal();

        // Step 4: Generate JWT token
        String jwtToken = jwtUtils.generateTokenFromUsername(userDetails);

        // Step 5: Extract user roles
        List<String> roles = userDetails.getAuthorities().stream()
                .map(item -> item.getAuthority())
                .collect(Collectors.toList());

        // Step 6: Build response with token and user info
        LoginResponseDTO response = new LoginResponseDTO(userDetails.getUsername(), roles, jwtToken);

        // Step 7: Return JWT token to client
        // Client should store this and send it in Authorization header for future
        // requests
        return ResponseEntity.ok(response);
    }

    /**
     * SIGNUP ENDPOINT - Registers new user account
     * 
     * WORKFLOW:
     * 1. Validate username/email uniqueness
     * 2. Create user with encrypted password
     * 3. Assign role (default: ROLE_USER)
     * 4. Set account status flags
     * 5. Save to database
     */
    @PostMapping("/public/signup")
    public ResponseEntity<?> registerUser(@Valid @RequestBody SignupRequest signUpRequest) {
        // Validation: Check if username already exists
        if (userRepository.existsByUserName(signUpRequest.getUsername())) {
            return ResponseEntity.badRequest().body(new MessageResponse("Error: Username is already taken!"));
        }

        // Validation: Check if email already registered
        if (userRepository.existsByEmail(signUpRequest.getEmail())) {
            return ResponseEntity.badRequest().body(new MessageResponse("Error: Email is already in use!"));
        }

        // Create new user with encrypted password (BCrypt)
        User user = new User(signUpRequest.getUsername(),
                signUpRequest.getEmail(),
                encoder.encode(signUpRequest.getPassword())); // Never store plain text password

        // Determine user role (default: USER)
        Set<String> strRoles = signUpRequest.getRole();
        Role role;

        // Assign role based on request (default: ROLE_USER)
        if (strRoles == null || strRoles.isEmpty()) {
            // No role specified - assign default USER role
            role = roleRepository.findByRoleName(AppRole.ROLE_USER)
                    .orElseThrow(() -> new RuntimeException("Error: Role is not found."));
        } else {
            // Role specified in request
            String roleStr = strRoles.iterator().next();
            if (roleStr.equals("admin")) {
                // Assign ADMIN role (typically restricted)
                role = roleRepository.findByRoleName(AppRole.ROLE_ADMIN)
                        .orElseThrow(() -> new RuntimeException("Error: Role is not found."));
            } else {
                // Assign USER role for any other value
                role = roleRepository.findByRoleName(AppRole.ROLE_USER)
                        .orElseThrow(() -> new RuntimeException("Error: Role is not found."));
            }
        }

        // Set account status flags (all enabled by default)
        user.setAccountNonLocked(true); // Account not locked
        user.setAccountNonExpired(true); // Account not expired
        user.setCredentialsNonExpired(true); // Password not expired
        user.setEnabled(true); // Account is active

        // Set expiry dates (1 year from now)
        user.setCredentialsExpiryDate(LocalDate.now().plusYears(1));
        user.setAccountExpiryDate(LocalDate.now().plusYears(1));

        // Security settings
        user.setTwoFactorEnabled(false); // 2FA disabled by default
        user.setSignUpMethod("email"); // Signup method (email vs oauth2)
        user.setRole(role);

        // Save new user to database
        userRepository.save(user);

        return ResponseEntity.ok(new MessageResponse("User registered successfully!"));
    }

    /**
     * GET USER DETAILS - Returns current logged-in user information
     * 
     * @AuthenticationPrincipal automatically injects authenticated user details
     *                          Spring Security populates this from SecurityContext
     *                          after JWT validation
     */
    @GetMapping("/user")
    public ResponseEntity<?> getUserDetails(@AuthenticationPrincipal UserDetails userDetails) {
        // Fetch full user details from database
        User user = userService.findByUsername(userDetails.getUsername());

        // Extract user roles as string list
        List<String> roles = userDetails.getAuthorities().stream()
                .map(item -> item.getAuthority())
                .collect(Collectors.toList());

        // Build response with user information (excluding sensitive data like password)
        UserInfoResponse response = new UserInfoResponse(
                user.getUserId(),
                user.getUserName(),
                user.getEmail(),
                user.isAccountNonLocked(), // Account lock status
                user.isAccountNonExpired(), // Account expiry status
                user.isCredentialsNonExpired(), // Password expiry status
                user.isEnabled(), // Account enabled status
                user.getCredentialsExpiryDate(),
                user.getAccountExpiryDate(),
                user.isTwoFactorEnabled(), // 2FA status
                roles);

        return ResponseEntity.ok().body(response);
    }

    /**
     * GET CURRENT USERNAME - Returns username of authenticated user
     * Returns empty string if not authenticated
     */
    @GetMapping("/username")
    public String currentUserName(@AuthenticationPrincipal UserDetails userDetails) {
        return (userDetails != null) ? userDetails.getUsername() : "";
    }

    /**
     * FORGOT PASSWORD - Generates password reset token and sends email
     * 
     * WORKFLOW:
     * 1. User provides email address
     * 2. System generates unique reset token
     * 3. Token saved to database with expiration
     * 4. Email sent with reset link containing token
     */
    @PostMapping("/public/forgot-password")
    public ResponseEntity<?> forgotPassword(@RequestParam String email) {
        try {
            // Generate token and send email with reset link
            userService.generatePasswordResetToken(email);
            return ResponseEntity.ok(new MessageResponse("Password reset link sent to " + email));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new MessageResponse("Failed to send password reset link"));
        }
    }

    /**
     * RESET PASSWORD - Validates token and updates user password
     * 
     * WORKFLOW:
     * 1. Validate reset token (not expired, exists in database)
     * 2. Find user associated with token
     * 3. Hash new password using BCrypt
     * 4. Update user password
     * 5. Delete used reset token
     */
    @PostMapping("/public/reset-password")
    public ResponseEntity<?> resetPassword(@RequestParam String token, @RequestParam String newPassword) {
        try {
            // Validate token and update password
            userService.resetPassword(token, newPassword);
            return ResponseEntity.ok(new MessageResponse("Password has been reset successfully"));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new MessageResponse("Failed to reset password: " + e.getMessage()));
        }
    }

    /**
     * ENABLE 2FA - Generates secret key and returns QR code for authenticator app
     * 
     * User scans QR code with Google Authenticator or similar app
     * App generates time-based one-time passwords (TOTP)
     */
    @PostMapping("/enable-2fa")
    public ResponseEntity<String> enable2FA() {
        Long userId = Long.valueOf(authUtil.loggedInUserId());
        // Generate secret key for TOTP algorithm
        GoogleAuthenticatorKey key = userService.generate2FASecretKey(userId);
        // Create QR code URL for authenticator app setup
        String qrUrl = totpService.getQrCodeUrl(key, userService.getUserById(userId).getUserName());
        return ResponseEntity.ok(qrUrl);
    }

    /**
     * DISABLE 2FA - Turns off two-factor authentication for user
     */
    @PostMapping("/disable-2fa")
    public ResponseEntity<String> disable2FA() {
        Long userId = Long.valueOf(authUtil.loggedInUserId());
        userService.disable2FAForUser(userId);
        return ResponseEntity.ok("2FA disabled successfully");
    }

    /**
     * VERIFY 2FA - Validates 6-digit code from authenticator app
     * 
     * TOTP codes are time-based (30-second window)
     */
    @PostMapping("/verify-2fa")
    public ResponseEntity<String> verify2FA(@RequestParam int code) {
        Long userId = Long.valueOf(authUtil.loggedInUserId());
        // Validate code against user's secret key
        boolean isValid = userService.verify2FACode(userId, code);
        if (isValid) {
            return ResponseEntity.ok("2FA verified successfully");
        } else {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid 2FA code");
        }
    }

    /**
     * GET 2FA STATUS - Returns whether user has 2FA enabled
     */
    @GetMapping("/user/2fa-status")
    public ResponseEntity<?> get2FAStatus() {
        User user = authUtil.loggedInUser();
        if (user != null) {
            return ResponseEntity.ok().body(Map.of("is2faEnabled", user.isTwoFactorEnabled()));
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body("User not found");
    }

    /**
     * VERIFY 2FA LOGIN - Validates 2FA code during login process
     * 
     * WORKFLOW:
     * 1. After username/password authentication succeeds
     * 2. Frontend receives JWT token with is2faEnabled=true claim
     * 3. Frontend shows 2FA code input form
     * 4. User enters 6-digit code from authenticator app
     * 5. This endpoint validates the code
     * 6. If valid, user is granted full access
     */
    @PostMapping("/public/verify-2fa-login")
    public ResponseEntity<?> verify2FALogin(@RequestParam int code, @RequestParam String jwtToken) {
        try {
            // Extract username from JWT token
            String username = jwtUtils.getUserNameFromJwtToken(jwtToken);
            logger.debug("Verifying 2FA for user: {}", username);

            User user = userService.findByUsername(username);

            // Check if user has 2FA enabled
            if (!user.isTwoFactorEnabled()) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(Map.of("message", "2FA is not enabled for this user"));
            }

            // Verify 2FA code against user's secret key
            boolean isValid = userService.verify2FACode(user.getUserId(), code);

            if (isValid) {
                logger.info("2FA verification successful for user: {}", username);
                return ResponseEntity.ok(Map.of("message", "2FA login verified successfully"));
            } else {
                logger.warn("Invalid 2FA code provided for user: {}", username);
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("message", "Invalid 2FA code"));
            }
        } catch (Exception e) {
            logger.error("Error during 2FA verification: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "Error verifying 2FA code: " + e.getMessage()));
        }
    }
}
