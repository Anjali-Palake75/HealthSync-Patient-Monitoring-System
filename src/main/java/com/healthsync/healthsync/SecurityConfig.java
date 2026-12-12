package com.healthsync.healthsync;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http
            .authorizeHttpRequests(auth -> auth

                // Public pages and resources.
                .requestMatchers(
                    "/login",
                    "/register",
                    "/css/**",
                    "/js/**",
                    "/images/**"
                ).permitAll()

                // Doctor pages.
                .requestMatchers("/doctor/**")
                    .hasRole("DOCTOR")

                // Nurse pages.
                .requestMatchers("/nurse/**")
                    .hasRole("NURSE")

                // Patient pages.
                .requestMatchers("/patient/**")
                    .hasRole("PATIENT")

                // All other pages require authentication.
                .anyRequest().authenticated()
            )

            // Login configuration.
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .usernameParameter("username")
                .passwordParameter("password")

                .successHandler((request, response, authentication) -> {

                    String selectedRole = request.getParameter("role");

                    boolean roleMatches =
                        selectedRole != null
                        && authentication.getAuthorities().stream()
                            .anyMatch(authority ->
                                authority.getAuthority()
                                    .equals("ROLE_" + selectedRole)
                            );

                    if (!roleMatches) {

                        if (request.getSession(false) != null) {
                            request.getSession(false).invalidate();
                        }

                        response.sendRedirect(
                            request.getContextPath()
                                + "/login?roleError=true"
                        );

                        return;
                    }

                    switch (selectedRole) {

                        case "DOCTOR":
                            response.sendRedirect(
                                request.getContextPath()
                                    + "/doctor/dashboard"
                            );
                            break;

                        case "NURSE":
                            response.sendRedirect(
                                request.getContextPath()
                                    + "/nurse/dashboard"
                            );
                            break;

                        case "PATIENT":
                            response.sendRedirect(
                                request.getContextPath()
                                    + "/patient/dashboard"
                            );
                            break;

                        default:
                            response.sendRedirect(
                                request.getContextPath()
                                    + "/login?roleError=true"
                            );
                            break;
                    }
                })

                .failureUrl("/login?error=true")
                .permitAll()
            )

            // Logout configuration.
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout=true")
                .invalidateHttpSession(true)
                .clearAuthentication(true)
                .permitAll()
            );

        return http.build();
    }
}