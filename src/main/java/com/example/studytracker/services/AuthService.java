package com.example.studytracker.services;

import com.example.studytracker.entity.User;
import com.example.studytracker.repository.UserRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;

    public AuthService(UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
    }

    public void register(String name, String email, String password) {
        if (name == null || name.isBlank() ||
                email == null || email.isBlank() ||
                password == null || password.length() < 8) {
            throw new IllegalArgumentException("Enter valid details. Password must be at least 8 characters.");
        }

        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Email is already registered.");
        }

        User user = new User();
        user.setName(name);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(password));

        userRepository.save(user);
    }

    public Optional<User> findByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    public Authentication authenticate(String email, String password) {
        if (email == null || email.isBlank() ||
                password == null || password.isBlank()) {
            throw new IllegalArgumentException("Email and password are required.");
        }

        return authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, password));
    }
}
