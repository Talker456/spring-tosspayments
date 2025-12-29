package com.example.payments.user.controller;

import com.example.payments.user.dto.UserLoginRequest;
import com.example.payments.user.dto.UserRegisterRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.notNullValue;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("회원가입 성공 - 유효한 사용자 정보로 회원가입 시 201 Created 응답")
    void registerUser_success() throws Exception {
        UserRegisterRequest request = UserRegisterRequest.builder()
                .email("newuser@example.com")
                .password("password123")
                .name("New User")
                .phoneNumber("010-1234-5678")
                .build();

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.email").value("newuser@example.com"))
                .andExpect(jsonPath("$.name").value("New User"));
    }

    @Test
    @DisplayName("회원가입 실패 - 중복된 이메일로 회원가입 시 400 Bad Request 응답")
    void registerUser_duplicateEmail() throws Exception {
        // First registration (success)
        UserRegisterRequest request1 = UserRegisterRequest.builder()
                .email("duplicate@example.com")
                .password("password123")
                .name("Duplicate User")
                .phoneNumber("010-1111-2222")
                .build();

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request1)))
                .andExpect(status().isCreated());

        // Second registration with the same email (should fail)
        UserRegisterRequest request2 = UserRegisterRequest.builder()
                .email("duplicate@example.com")
                .password("anotherpassword")
                .name("Another User")
                .phoneNumber("010-3333-4444")
                .build();

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request2)))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("User with this email already exists."));
    }

    @Test
    @DisplayName("회원가입 실패 - 유효하지 않은 입력 값으로 회원가입 시 400 Bad Request 응답")
    void registerUser_invalidInput() throws Exception {
        UserRegisterRequest request = UserRegisterRequest.builder()
                .email("invalid-email") // Invalid email format
                .password("short")     // Too short password
                .name("")              // Blank name
                .build();

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.email").value("Invalid email format"))
                .andExpect(jsonPath("$.password").value("Password must be at least 8 characters long"))
                .andExpect(jsonPath("$.name").value("Name cannot be blank"));
    }

    @Test
    @DisplayName("로그인 성공 - 유효한 자격 증명으로 로그인 시 JWT 토큰 반환")
    void loginUser_success() throws Exception {
        // Register a user first
        UserRegisterRequest registerRequest = UserRegisterRequest.builder()
                .email("loginuser@example.com")
                .password("loginpassword123")
                .name("Login User")
                .build();
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isCreated());

        // Then attempt to login
        UserLoginRequest loginRequest = UserLoginRequest.builder()
                .email("loginuser@example.com")
                .password("loginpassword123")
                .build();

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andExpect(content().string(notNullValue())); // Expecting a non-null JWT token
    }

    @Test
    @DisplayName("로그인 실패 - 잘못된 비밀번호로 로그인 시 401 Unauthorized 응답")
    void loginUser_invalidPassword() throws Exception {
        // Register a user first
        UserRegisterRequest registerRequest = UserRegisterRequest.builder()
                .email("wrongpass@example.com")
                .password("correctpassword")
                .name("Wrong Pass User")
                .build();
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isCreated());

        // Attempt to login with wrong password
        UserLoginRequest loginRequest = UserLoginRequest.builder()
                .email("wrongpass@example.com")
                .password("wrongpassword")
                .build();

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isUnauthorized())
                .andExpect(content().string("Invalid email or password."));
    }

    @Test
    @DisplayName("로그인 실패 - 존재하지 않는 이메일로 로그인 시 401 Unauthorized 응답")
    void loginUser_nonExistingEmail() throws Exception {
        UserLoginRequest loginRequest = UserLoginRequest.builder()
                .email("nonexisting@example.com")
                .password("somepassword")
                .build();

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isUnauthorized())
                .andExpect(content().string("Invalid email or password."));
    }
}
