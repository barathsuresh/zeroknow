package com.dedsec.zeroknow.security;

import java.time.LocalDate;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;

import com.dedsec.zeroknow.config.OAuth2LoginSuccessHandler;
import com.dedsec.zeroknow.model.AppRole;
import com.dedsec.zeroknow.model.Role;
import com.dedsec.zeroknow.model.User;
import com.dedsec.zeroknow.repository.RoleRepository;
import com.dedsec.zeroknow.repository.UserRepository;
import com.dedsec.zeroknow.security.filters.AuthTokenFilter;
import com.dedsec.zeroknow.security.filters.CustomLoggingFilter;
import com.dedsec.zeroknow.security.jwt.AuthEntryPointJwt;

/**
 * MAIN SECURITY CONFIGURATION - Controls all authentication & authorization
 * <p>
 * WORKFLOW: Request → Filters → Authentication → Authorization → Controller
 *
 * @EnableWebSecurity: Activates Spring Security
 * @EnableMethodSecurity: Allows @PreAuthorize, @Secured annotations on methods
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity(securedEnabled = true, prePostEnabled = true, jsr250Enabled = true)
public class SecurityConfiguration {

    // Logs incoming requests for debugging
    @Autowired
    CustomLoggingFilter customLoggingFilter;

    // Handles unauthorized access (returns 401 error)
    @Autowired
    private AuthEntryPointJwt unauthorizedHandler;

    @Autowired
    @Lazy
    private OAuth2LoginSuccessHandler oAuth2LoginSuccessHandler;

    /**
     * Creates JWT filter that validates tokens on each request
     */
    @Bean
    public AuthTokenFilter authenticationJwtTokenFilter() {
        return new AuthTokenFilter();
    }

    /**
     * Authenticates users during login (username/password validation)
     */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authenticationConfiguration)
            throws Exception {
        return authenticationConfiguration.getAuthenticationManager();
    }

    /**
     * SECURITY FILTER CHAIN - Defines access rules & filter order
     * <p>
     * FILTER EXECUTION ORDER:
     * 1. CustomLoggingFilter → Logs request
     * 2. AuthTokenFilter → Validates JWT & sets authentication
     * 3. UsernamePasswordAuthenticationFilter → Handles login
     * 4. Authorization check → Verifies user permissions
     */
    @Bean
    SecurityFilterChain defaultSecurityFilterChain(HttpSecurity http) throws Exception {
        // CORS CONFIGURATION - Allow requests from frontend (localhost:3000)
        // Must be configured in Spring Security to handle preflight OPTIONS requests
        http.cors(Customizer.withDefaults());

        // AUTHORIZATION RULES - Who can access what
        http.authorizeHttpRequests((requests) -> requests
                        .requestMatchers("/public/**", "/api/csrf-token", "/api/auth/public/**", "/error")
                        .permitAll() // Public endpoints - no authentication needed

                        .requestMatchers("/api/admin/**")
                        .hasRole("ADMIN") // Admin-only endpoints

                        .requestMatchers("/oauth2/**")
                        .permitAll() // Allow OAuth2 endpoints

                        .anyRequest()
                        .authenticated()// All other endpoints require login
                )
                .oauth2Login(oauth -> {
                    oauth.successHandler(oAuth2LoginSuccessHandler);
                });

        // CSRF PROTECTION - Prevents cross-site request forgery attacks
        http.csrf(csrf -> csrf
                .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse()) // Store token in cookie
                .ignoringRequestMatchers("/api/auth/public/**") // Skip CSRF for login endpoints
        );

        // Enable form-based login
        http.formLogin(Customizer.withDefaults());

        // Handle unauthorized access - returns custom 401 error
        http.exceptionHandling(exception -> exception.authenticationEntryPoint(unauthorizedHandler));

        // ADD CUSTOM FILTERS - Execute before standard authentication
        http.addFilterBefore(customLoggingFilter, UsernamePasswordAuthenticationFilter.class);
        http.addFilterBefore(authenticationJwtTokenFilter(), UsernamePasswordAuthenticationFilter.class);

        // Enable HTTP Basic authentication (for testing with Postman)
        http.httpBasic(Customizer.withDefaults());
        return http.build();
    }

    /**
     * BCrypt password encoder - Securely hashes passwords
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * DATABASE INITIALIZATION - Runs on application startup
     * Creates default roles and test users for development
     */
    @Bean
    public CommandLineRunner initData(RoleRepository roleRepository, UserRepository userRepository,
                                      PasswordEncoder passwordEncoder) {
        return args -> {
            // Create roles
            Role userRole = roleRepository.findByRoleName(AppRole.ROLE_USER)
                    .orElseGet(() -> roleRepository.save(new Role(AppRole.ROLE_USER)));

            Role adminRole = roleRepository.findByRoleName(AppRole.ROLE_ADMIN)
                    .orElseGet(() -> roleRepository.save(new Role(AppRole.ROLE_ADMIN)));

            // Create test user (account locked for testing)
            if (!userRepository.existsByUserName("user1")) {
                User user1 = new User("user1", "user1@example.com", passwordEncoder.encode("password"));
                user1.setAccountNonLocked(false); // Locked account
                user1.setAccountNonExpired(true);
                user1.setCredentialsNonExpired(true);
                user1.setEnabled(true);
                user1.setCredentialsExpiryDate(LocalDate.now().plusYears(1));
                user1.setAccountExpiryDate(LocalDate.now().plusYears(1));
                user1.setTwoFactorEnabled(false);
                user1.setSignUpMethod("email");
                user1.setRole(userRole);
                userRepository.save(user1);
            }

            // Create admin user
            if (!userRepository.existsByUserName("admin")) {
                User admin = new User("admin", "admin@example.com", passwordEncoder.encode("adminPass"));
                admin.setAccountNonLocked(true);
                admin.setAccountNonExpired(true);
                admin.setCredentialsNonExpired(true);
                admin.setEnabled(true);
                admin.setCredentialsExpiryDate(LocalDate.now().plusYears(1));
                admin.setAccountExpiryDate(LocalDate.now().plusYears(1));
                admin.setTwoFactorEnabled(false);
                admin.setSignUpMethod("email");
                admin.setRole(adminRole);
                userRepository.save(admin);
            }
        };
    }

}
