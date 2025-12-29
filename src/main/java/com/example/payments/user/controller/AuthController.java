package com.example.payments.user.controller;

import com.example.payments.user.domain.User;
import com.example.payments.user.dto.UserLoginRequest;
import com.example.payments.user.dto.UserRegisterRequest;
import com.example.payments.user.service.AuthService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public ResponseEntity<User> registerUser(@Valid @RequestBody UserRegisterRequest request) {
        User registeredUser = authService.registerUser(request);
        return new ResponseEntity<>(registeredUser, HttpStatus.CREATED);
    }

    @PostMapping("/login")
    public ResponseEntity<String> loginUser(@Valid @RequestBody UserLoginRequest request, HttpServletResponse response) {
        String jwt = authService.loginUser(request);

        // Create a cookie and set its properties
        Cookie cookie = new Cookie("access_token", jwt);
        cookie.setHttpOnly(true); // Makes the cookie inaccessible to client-side scripts
        cookie.setSecure(false); // Should be true in production (HTTPS)
        cookie.setPath("/"); // The cookie is available for all paths
        cookie.setMaxAge(24 * 60 * 60); // 24 hours

        // Add the cookie to the response
        response.addCookie(cookie);

        return ResponseEntity.ok(jwt);
    }

    @PostMapping("/logout")
    public ResponseEntity<String> logoutUser(HttpServletResponse response) {
        // Create a cookie to overwrite the existing one with a zero max-age
        Cookie cookie = new Cookie("access_token", null);
        cookie.setHttpOnly(true);
        cookie.setSecure(false); // Should be true in production
        cookie.setPath("/");
        cookie.setMaxAge(0); // Invalidate the cookie

        response.addCookie(cookie);

        return ResponseEntity.ok("Logged out successfully");
    }
}
