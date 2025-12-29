package com.example.payments.payment.controller;

import com.example.payments.order.domain.Order;
import com.example.payments.order.domain.OrderStatus;
import com.example.payments.order.repository.OrderRepository;
import com.example.payments.payment.domain.Payment;
import com.example.payments.payment.dto.PaymentApproveRequest;
import com.example.payments.payment.dto.PaymentCancelRequest;
import com.example.payments.payment.dto.TossApproveResponse;
import com.example.payments.payment.dto.TossPaymentResponse;
import com.example.payments.payment.repository.PaymentRepository;
import com.example.payments.payment.repository.TransactionHistoryRepository;
import com.example.payments.payment.toss.TossPaymentsClient;
import com.example.payments.user.domain.User;
import com.example.payments.user.dto.UserLoginRequest;
import com.example.payments.user.dto.UserRegisterRequest;
import com.example.payments.user.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PaymentControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @MockitoBean // Mock the actual TossPaymentsClient calls
    private TossPaymentsClient tossPaymentsClient;

    private String jwtToken;
    private Long testUserId;
    private String testUserEmail = "paymenttest@example.com";
    private Order testOrder;
    private String testPaymentKey = "testPaymentKey123";

    @BeforeEach
    void setUp() throws Exception {
        // 1. Register a test user
        UserRegisterRequest registerRequest = UserRegisterRequest.builder()
                .email(testUserEmail)
                .password("password123")
                .name("Payment Test User")
                .build();
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isCreated());

        User registeredUser = userRepository.findByEmail(testUserEmail).orElseThrow();
        testUserId = registeredUser.getId();

        // 2. Login the test user and get JWT token
        UserLoginRequest loginRequest = UserLoginRequest.builder()
                .email(testUserEmail)
                .password("password123")
                .build();
        ResultActions result = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginRequest)));
        jwtToken = result.andReturn().getResponse().getContentAsString();

        // 3. Create a pending order for the user
        testOrder = Order.builder()
                .userId(testUserId)
                .productId(1L) // Assuming product ID 1 exists
                .tossOrderId(UUID.randomUUID().toString())
                .quantity(1)
                .amount(BigDecimal.valueOf(100.00))
                .status(OrderStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        orderRepository.save(testOrder);
    }

    @Test
    @DisplayName("결제 승인 성공 - 유효한 요청 시 200 OK 응답 및 주문 상태 PAID 변경")
    void confirmPayment_success() throws Exception {
        // Mock Toss API successful response
        TossApproveResponse tossSuccessResponse = TossApproveResponse.builder()
                .paymentKey(testPaymentKey)
                .orderId(testOrder.getTossOrderId())
                .totalAmount(testOrder.getAmount())
                .status("DONE")
                .method("카드")
                .approvedAt(OffsetDateTime.now())
                .build();
        when(tossPaymentsClient.confirmPayment(anyString(), anyString(), anyString()))
                .thenReturn(Mono.just(tossSuccessResponse));

        PaymentApproveRequest request = PaymentApproveRequest.builder()
                .paymentKey(testPaymentKey)
                .orderId(testOrder.getTossOrderId())
                .amount(testOrder.getAmount())
                .build();

        mockMvc.perform(post("/api/payments/confirm")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value(testOrder.getId()))
                .andExpect(jsonPath("$.tossOrderId").value(testOrder.getTossOrderId()))
                .andExpect(jsonPath("$.orderStatus").value("PAID"))
                .andExpect(jsonPath("$.paymentKey").value(testPaymentKey));

        // Verify order status updated in DB
        Order confirmedOrder = orderRepository.findById(testOrder.getId()).orElseThrow();
        assertEquals(OrderStatus.PAID, confirmedOrder.getStatus());
    }

    @Test
    @DisplayName("결제 승인 실패 - 존재하지 않는 주문 ID 시 400 Bad Request 응답")
    void confirmPayment_orderNotFound() throws Exception {
        // Do not save testOrder to simulate order not found

        PaymentApproveRequest request = PaymentApproveRequest.builder()
                .paymentKey(testPaymentKey)
                .orderId("nonExistentTossOrderId")
                .amount(BigDecimal.valueOf(100.00))
                .build();

        mockMvc.perform(post("/api/payments/confirm")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("결제 승인 실패 - 금액 위변조 시 400 Bad Request 응답")
    void confirmPayment_amountMismatch() throws Exception {
        PaymentApproveRequest request = PaymentApproveRequest.builder()
                .paymentKey(testPaymentKey)
                .orderId(testOrder.getTossOrderId())
                .amount(BigDecimal.valueOf(50.00)) // Mismatched amount
                .build();

        mockMvc.perform(post("/api/payments/confirm")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("결제 승인 실패 - Toss API 승인 실패 시 500 Internal Server Error 응답")
    void confirmPayment_tossApiFailure() throws Exception {
        // Mock Toss API failed response
        TossApproveResponse tossFailedResponse = TossApproveResponse.builder()
                .status("FAILED") // Simulate failure from Toss
                .build();
        when(tossPaymentsClient.confirmPayment(anyString(), anyString(), anyString()))
                .thenReturn(Mono.just(tossFailedResponse));

        PaymentApproveRequest request = PaymentApproveRequest.builder()
                .paymentKey(testPaymentKey)
                .orderId(testOrder.getTossOrderId())
                .amount(testOrder.getAmount())
                .build();

        mockMvc.perform(post("/api/payments/confirm")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isInternalServerError()); // Or a more specific error based on GlobalExceptionHandler
    }

    @Test
    @DisplayName("결제 승인 실패 - 인증되지 않은 사용자 접근 시 401 Unauthorized 응답")
    void confirmPayment_unauthorized() throws Exception {
        PaymentApproveRequest request = PaymentApproveRequest.builder()
                .paymentKey(testPaymentKey)
                .orderId(testOrder.getTossOrderId())
                .amount(testOrder.getAmount())
                .build();

        mockMvc.perform(post("/api/payments/confirm")
                        .contentType(MediaType.APPLICATION_JSON) // No Authorization header
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("결제 승인 실패 - 유효하지 않은 JWT 토큰 사용 시 403 Forbidden 응답")
    void confirmPayment_invalidJwtToken() throws Exception {
        PaymentApproveRequest request = PaymentApproveRequest.builder()
                .paymentKey(testPaymentKey)
                .orderId(testOrder.getTossOrderId())
                .amount(testOrder.getAmount())
                .build();

        mockMvc.perform(post("/api/payments/confirm")
                        .header("Authorization", "Bearer invalid-jwt-token") // Invalid token
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("결제 승인 실패 - 주문 소유자가 일치하지 않을 경우 400 Bad Request 응답")
    void confirmPayment_orderOwnershipMismatch() throws Exception {
        Long differentUserId = 99L; // A user ID different from the one that created testOrder
        Order anotherUserOrder = Order.builder()
                .userId(differentUserId)
                .productId(1L)
                .tossOrderId(UUID.randomUUID().toString())
                .quantity(1)
                .amount(BigDecimal.valueOf(100.00))
                .status(OrderStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        orderRepository.save(anotherUserOrder);

        PaymentApproveRequest request = PaymentApproveRequest.builder()
                .paymentKey(testPaymentKey)
                .orderId(anotherUserOrder.getTossOrderId()) // Use another user's order
                .amount(anotherUserOrder.getAmount())
                .build();

        mockMvc.perform(post("/api/payments/confirm")
                        .header("Authorization", "Bearer " + jwtToken) // Authenticated as testUserId
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest()); // Expecting bad request due to ownership mismatch
    }
}
