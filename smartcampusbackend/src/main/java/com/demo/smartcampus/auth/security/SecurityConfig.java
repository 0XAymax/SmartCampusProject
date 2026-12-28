package com.demo.smartcampus.auth.security;

import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Minimal and explicit Spring Security configuration for SmartCampus.
 *
 * Design Decisions and Architecture Notes:
 * 1. Password Encoding: Configured with BCryptPasswordEncoder (standard work factor of 10) to ensure
 *    passwords are cryptographically hashed and never stored or returned in plaintext.
 * 2. CSRF Protection: CSRF is explicitly disabled because the SmartCampus backend is designed as
 *    a stateless REST API consumed programmatically by API clients. Stateful session cookies are not used.
 * 3. Endpoint Access Rules:
 *    - POST /api/auth/login is permitted for unauthenticated clients.
 *    - POST /api/auth/logout requires a valid JWT and revokes that token.
 *    - All other application endpoints require authentication by default (.anyRequest().authenticated()).
 *    - Permissive permitAll() rules across multiple paths are avoided to prevent accidental exposure of
 *      internal, management, or diagnostic endpoints.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of("http://localhost:3000", "http://localhost:8080", "http://localhost:4200"));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtAuthenticationFilter jwtAuthenticationFilter) throws Exception {
        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(authorize -> authorize
                .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/logout").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/users/me", "/api/users/me/settings").authenticated()
                .requestMatchers(HttpMethod.PATCH, "/api/users/me/password").authenticated()
                .requestMatchers(HttpMethod.DELETE, "/api/users/me").authenticated()
                .anyRequest().access((authentication, context) -> {
                    var currentAuthentication = authentication.get();
                    boolean authenticated = currentAuthentication != null
                            && currentAuthentication.isAuthenticated()
                            && !(currentAuthentication instanceof AnonymousAuthenticationToken);
                    boolean restrictedAccount = currentAuthentication == null
                            || currentAuthentication.getAuthorities().stream().anyMatch(authority ->
                                authority.getAuthority().equals("ROLE_PENDING")
                                        || authority.getAuthority().equals("MUST_CHANGE_PASSWORD"));
                    return new AuthorizationDecision(authenticated && !restrictedAccount);
                })
            )
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
