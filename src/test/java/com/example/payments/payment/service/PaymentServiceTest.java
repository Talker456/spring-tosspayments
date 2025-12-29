package com.example.payments.payment.service;

import com.example.payments.order.domain.Order;
import com.example.payments.order.domain.OrderStatus;
import com.example.payments.order.repository.OrderRepository;
import com.example.payments.payment.domain.Payment;
import com.example.payments.payment.domain.TransactionHistory;
import com.example.payments.payment.dto.*;
import com.example.payments.payment.repository.PaymentRepository;
import com.example.payments.payment.repository.TransactionHistoryRepository;
import com.example.payments.payment.toss.TossPaymentsClient;
import com.example.payments.user.domain.User;
import com.example.payments.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private TransactionHistoryRepository transactionHistoryRepository;
    @Mock
    private UserRepository userRepository; // Keep mock as it's injected, but don't set up when() for methods not called
    @Mock
    private TossPaymentsClient tossPaymentsClient;

    @InjectMocks
    private PaymentService paymentService;

    private Long testUserId = 1L;
    private String testUserEmail = "test@example.com";
    private User testUser;
    private Order testOrder;
    private PaymentApproveRequest approveRequest;
    private TossApproveResponse tossSuccessResponse;

    private Payment testPayment;
    private String testPaymentKey = "testPaymentKey123";

    @BeforeEach
    void setUp() {
        testUser = User.builder().id(testUserId).email(testUserEmail).build();

        testOrder = Order.builder()
                .id(1L)
                .userId(testUserId)
                .productId(101L)
                .tossOrderId(UUID.randomUUID().toString())
                .quantity(2)
                .amount(BigDecimal.valueOf(200.00))
                .status(OrderStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        approveRequest = PaymentApproveRequest.builder()
                .paymentKey("testPaymentKey")
                .orderId(testOrder.getTossOrderId())
                .amount(testOrder.getAmount())
                .build();

        tossSuccessResponse = TossApproveResponse.builder()
                .paymentKey("testPaymentKey")
                .orderId(testOrder.getTossOrderId())
                .totalAmount(testOrder.getAmount())
                .status("DONE")
                .method("카드")
                .approvedAt(OffsetDateTime.now())
                .build();

        testPayment = Payment.builder()
                .id(1L)
                .orderId(testOrder.getId())
                .paymentKey("testPaymentKey")
                .tossOrderId(testOrder.getTossOrderId())
                .amount(testOrder.getAmount())
                .method("카드")
                .approvedAt(OffsetDateTime.now())
                .createdAt(OffsetDateTime.now())
                .build();
    }

    @Test
    void approvePayment_success() {
        // 1. Setup concrete return objects
        Payment mockPayment = mock(Payment.class);
        TransactionHistory mockHistory = mock(TransactionHistory.class);

        when(orderRepository.findByTossOrderId(testOrder.getTossOrderId())).thenReturn(Optional.of(testOrder));
        when(tossPaymentsClient.confirmPayment(anyString(), anyString(), anyString())).thenReturn(Mono.just(tossSuccessResponse));

        // 2. Fix: Return the concrete objects instead of matchers
        when(orderRepository.save(any(Order.class))).thenReturn(testOrder);
        when(paymentRepository.save(any(Payment.class))).thenReturn(mockPayment);
        when(transactionHistoryRepository.save(any(TransactionHistory.class))).thenReturn(mockHistory);

        // Act
        PaymentApproveResponse response = paymentService.approvePayment(approveRequest, testUserId);

        // Assert
        assertNotNull(response);
        assertEquals(testOrder.getId(), response.getOrderId());
        assertEquals(OrderStatus.PAID, response.getOrderStatus());

        // Verify (Matchers are allowed here)
        verify(orderRepository, times(1)).findByTossOrderId(testOrder.getTossOrderId());
        verify(orderRepository, times(1)).save(testOrder);
        verify(paymentRepository, times(1)).save(any(Payment.class));
        verify(transactionHistoryRepository, times(1)).save(any(TransactionHistory.class));
    }

    @Test
    void approvePayment_orderNotFound() {
        when(orderRepository.findByTossOrderId(anyString())).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> paymentService.approvePayment(approveRequest, testUserId));
        verify(tossPaymentsClient, never()).confirmPayment(anyString(), anyString(), anyString());
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void approvePayment_orderOwnershipMismatch() {
        Long differentUserId = 2L;
        when(orderRepository.findByTossOrderId(testOrder.getTossOrderId())).thenReturn(Optional.of(testOrder));

        // No userRepository.findById mock needed here, as PaymentService does not call it directly for ownership check
        assertThrows(IllegalArgumentException.class, () -> paymentService.approvePayment(approveRequest, differentUserId));

        verify(tossPaymentsClient, never()).confirmPayment(anyString(), anyString(), anyString());
    }

    @Test
    void approvePayment_amountMismatch() {
        approveRequest.setAmount(BigDecimal.valueOf(150.00)); // Mismatched amount

        when(orderRepository.findByTossOrderId(testOrder.getTossOrderId())).thenReturn(Optional.of(testOrder));

        assertThrows(IllegalArgumentException.class, () -> paymentService.approvePayment(approveRequest, testUserId));

        verify(tossPaymentsClient, never()).confirmPayment(anyString(), anyString(), anyString());
    }

    @Test
    void approvePayment_tossConfirmationFailed() {
        when(orderRepository.findByTossOrderId(testOrder.getTossOrderId())).thenReturn(Optional.of(testOrder));
        when(tossPaymentsClient.confirmPayment(anyString(), anyString(), anyString()))
                .thenReturn(Mono.just(TossApproveResponse.builder().status("FAILED").build())); // Simulate Toss failure

        assertThrows(IllegalStateException.class, () -> paymentService.approvePayment(approveRequest, testUserId));

        verify(orderRepository, never()).save(any(Order.class));
        verify(paymentRepository, never()).save(any(Payment.class));
        verify(transactionHistoryRepository, never()).save(any(TransactionHistory.class));
    }
}

    