package com.example.payments.user.service;

import com.example.payments.config.jwt.JwtUtil;
import com.example.payments.user.domain.User;
import com.example.payments.user.domain.UserRole;
import com.example.payments.user.domain.UserStatus;
import com.example.payments.user.dto.UserLoginRequest;
import com.example.payments.user.dto.UserRegisterRequest;
import com.example.payments.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
@Slf4j
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;

    @Transactional
    public User registerUser(UserRegisterRequest request) {
        log.info("Attempting to register user with email: {}", request.getEmail());
        Optional<User> existingUser = userRepository.findByEmail(request.getEmail());
        if (existingUser.isPresent()) {
            log.warn("Registration failed: User with email {} already exists.", request.getEmail());
            throw new IllegalArgumentException("User with this email already exists.");
        }

        User newUser = User.builder()
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .name(request.getName())
                .phoneNumber(request.getPhoneNumber())
                .role(UserRole.USER) // Default role for new users
                .status(UserStatus.ACTIVE) // Default status for new users
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        User savedUser = userRepository.save(newUser);
        log.info("User registered successfully with email: {}", savedUser.getEmail());
        return savedUser;
    }

    public String loginUser(UserLoginRequest request) {
        log.info("Attempting to log in user with email: {}", request.getEmail());
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
        );
        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        String jwt = jwtUtil.generateToken(userDetails);
        log.info("User {} logged in successfully. JWT generated.", request.getEmail());
        return jwt;
    }
}
