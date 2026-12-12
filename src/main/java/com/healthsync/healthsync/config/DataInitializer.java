package com.healthsync.healthsync.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.healthsync.healthsync.entity.User;
import com.healthsync.healthsync.repository.UserRepository;

@Configuration
public class DataInitializer {

    @Bean
    public CommandLineRunner createTestAccounts(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        return args -> {

            // Create Doctor account
            createAccount(
                    userRepository,
                    passwordEncoder,
                    "Test Doctor",
                    "doctor@example.com",
                    "Doctor@123",
                    "DOCTOR"
            );

            // Create Nurse account
            createAccount(
                    userRepository,
                    passwordEncoder,
                    "Test Nurse",
                    "nurse@example.com",
                    "Nurse@123",
                    "NURSE"
            );

            // Create Patient account
            createAccount(
                    userRepository,
                    passwordEncoder,
                    "Rahul Patil",
                    "patient@example.com",
                    "Patient@123",
                    "PATIENT"
            );
        };
    }

    private void createAccount(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            String fullName,
            String email,
            String rawPassword,
            String role) {

        if (!userRepository.existsByEmail(email)) {

            User user = new User();

            user.setFullName(fullName);
            user.setEmail(email);
            user.setPassword(passwordEncoder.encode(rawPassword));
            user.setRole(role);

            userRepository.save(user);

            System.out.println(
                    role + " test account created: " + email);

        } else {
            System.out.println(
                    role + " test account already exists: " + email);
        }
    }
}