package com.example.payments.order.controller;

import com.example.payments.order.dto.OrderCreateRequest;
import com.example.payments.user.dto.UserLoginRequest;
import com.example.payments.user.dto.UserRegisterRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class OrderControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String jwtToken;

    @BeforeEach
    void setUp() throws Exception {
        // Register a test user
        UserRegisterRequest registerRequest = UserRegisterRequest.builder()
                .email("testuser@example.com")
                .password("password123")
                .name("Test User")
                .build();

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isCreated());

        // Login the test user and get JWT token
        UserLoginRequest loginRequest = UserLoginRequest.builder()
                .email("testuser@example.com")
                .password("password123")
                .build();

        ResultActions result = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginRequest)));

        jwtToken = result.andReturn().getResponse().getContentAsString();
    }

    @Test
    @DisplayName("주문 생성 성공 - 유효한 상품 ID와 수량으로 주문 시 201 Created 응답")
    void createOrder_success() throws Exception {
        Long productId = 1L; // Assuming product with ID 1 exists from data.sql
        OrderCreateRequest request = OrderCreateRequest.builder()
                .productId(productId)
                .quantity(1)
                .build();

        mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderId").isNumber())
                .andExpect(jsonPath("$.productId").value(productId))
                .andExpect(jsonPath("$.quantity").value(1))
                .andExpect(jsonPath("$.orderStatus").value("PENDING"));
    }

    @Test
    @DisplayName("주문 생성 실패 - 존재하지 않는 상품 ID로 주문 시 404 Not Found 응답")
    void createOrder_productNotFound() throws Exception {
        Long nonExistentProductId = 999L;
        OrderCreateRequest request = OrderCreateRequest.builder()
                .productId(nonExistentProductId)
                .quantity(1)
                .build();

        mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(content().string("Product not found with ID: " + nonExistentProductId));
    }

    @Test
    @DisplayName("주문 생성 실패 - 재고 부족 시 400 Bad Request 응답")
    void createOrder_insufficientStock() throws Exception {
        Long productId = 2L; // Assuming product with ID 2 has limited stock from data.sql
        OrderCreateRequest request = OrderCreateRequest.builder()
                .productId(productId)
                .quantity(1000) // Requesting quantity much higher than available stock
                .build();

        mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Insufficient stock for product ID: " + productId));
    }

    @Test
    @DisplayName("주문 생성 실패 - 유효하지 않은 입력 값 (수량 0)으로 주문 시 400 Bad Request 응답")
    void createOrder_invalidQuantity() throws Exception {
        Long productId = 1L;
        OrderCreateRequest request = OrderCreateRequest.builder()
                .productId(productId)
                .quantity(0) // Invalid quantity
                .build();

        mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.quantity").value("Quantity must be at least 1"));
    }

    @Test
    @DisplayName("주문 생성 실패 - 유효하지 않은 입력 값 (상품 ID null)으로 주문 시 400 Bad Request 응답")
    void createOrder_nullProductId() throws Exception {
        OrderCreateRequest request = OrderCreateRequest.builder()
                .productId(null) // Invalid product ID
                .quantity(1)
                .build();

        mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.productId").value("Product ID cannot be null"));
    }

    @Test
    @DisplayName("주문 생성 실패 - 인증되지 않은 사용자 접근 시 401 Unauthorized 응답")
    void createOrder_unauthorized() throws Exception {
        Long productId = 1L;
        OrderCreateRequest request = OrderCreateRequest.builder()
                .productId(productId)
                .quantity(1)
                .build();

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("주문 생성 실패 - 유효하지 않은 JWT 토큰 사용 시 403 Forbidden 응답")
    void createOrder_invalidJwtToken() throws Exception {
        Long productId = 1L;
        OrderCreateRequest request = OrderCreateRequest.builder()
                .productId(productId)
                .quantity(1)
                .build();

        mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer invalid-jwt-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }
}
