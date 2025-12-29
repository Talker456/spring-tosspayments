package com.example.payments.payment.service;

import com.example.payments.order.domain.Order;
import com.example.payments.order.domain.OrderStatus;
import com.example.payments.order.repository.OrderRepository;
import com.example.payments.payment.domain.Payment;
import com.example.payments.payment.domain.TransactionHistory;
import com.example.payments.payment.domain.TransactionStatus;
import com.example.payments.payment.domain.TransactionType;
import com.example.payments.payment.dto.*;
import com.example.payments.payment.repository.PaymentRepository;
import com.example.payments.payment.repository.TransactionHistoryRepository;
import com.example.payments.payment.toss.TossPaymentsClient;
import com.example.payments.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class PaymentService {

    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final TransactionHistoryRepository transactionHistoryRepository;
    private final UserRepository userRepository;
    private final TossPaymentsClient tossPaymentsClient;

    @Transactional
    public PaymentApproveResponse approvePayment(PaymentApproveRequest request, Long userId) {
        log.info("Attempting to approve payment for Toss Order ID: {} by userId: {}", request.getOrderId(), userId);

        Order order = orderRepository.findByTossOrderId(request.getOrderId())
                .orElseThrow(() -> new IllegalArgumentException("Order not found with Toss Order ID: " + request.getOrderId()));

        if (!order.getUserId().equals(userId)) {
            throw new IllegalArgumentException("Order does not belong to the authenticated user.");
        }

        if (order.getAmount().compareTo(request.getAmount()) != 0) {
            throw new IllegalArgumentException("Amount mismatch. Order amount: " + order.getAmount() + ", requested amount: " + request.getAmount());
        }

        TossApproveResponse tossResponse = tossPaymentsClient.confirmPayment(
                request.getPaymentKey(), request.getOrderId(), request.getAmount().toPlainString()
        ).block();

        if (tossResponse == null || !"DONE".equals(tossResponse.getStatus())) {
            throw new IllegalStateException("Toss payment confirmation failed: " + (tossResponse != null ? tossResponse.getStatus() : "Unknown error"));
        }

        order.setStatus(OrderStatus.PAID);
        order.setUpdatedAt(LocalDateTime.now());
        orderRepository.save(order);

        Payment payment = Payment.builder()
                .orderId(order.getId())
                .paymentKey(tossResponse.getPaymentKey())
                .tossOrderId(tossResponse.getOrderId())
                .amount(tossResponse.getTotalAmount())
                .method(tossResponse.getMethod())
                .approvedAt(tossResponse.getApprovedAt())
                .createdAt(OffsetDateTime.now())
                .build();
        paymentRepository.save(payment);

        TransactionHistory transactionHistory = TransactionHistory.builder()
                .orderId(order.getId())
                .type(TransactionType.PAYMENT)
                .status(TransactionStatus.SUCCESS)
                .amount(tossResponse.getTotalAmount())
                .referenceKey(tossResponse.getPaymentKey())
                .memo("Payment approved via Toss Payments API")
                .createdAt(LocalDateTime.now())
                .build();
        transactionHistoryRepository.save(transactionHistory);

        log.info("Payment approved and processed successfully for Toss Order ID: {} with paymentKey: {}", request.getOrderId(), request.getPaymentKey());

        return PaymentApproveResponse.builder()
                .orderId(order.getId())
                .tossOrderId(order.getTossOrderId())
                .totalAmount(payment.getAmount())
                .orderStatus(order.getStatus())
                .paymentKey(payment.getPaymentKey())
                .paymentMethod(payment.getMethod())
                .approvedAt(payment.getApprovedAt())
                .build();
    }

    @Transactional
    public TossPaymentResponse cancelPayment(String paymentKey, PaymentCancelRequest cancelRequest, Long userId) {
        log.info("Attempting to cancel payment for paymentKey: {} by userId: {}", paymentKey, userId);

        paymentRepository.findAllByUserId(userId)
                .stream()
                .filter(p -> p.getPaymentKey().equals(paymentKey))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Payment with key " + paymentKey + " not found for user " + userId));

        TossPaymentResponse tossResponse = tossPaymentsClient.cancelPayment(paymentKey, cancelRequest)
                .block();

        if (tossResponse == null || tossResponse.getCancels() == null || tossResponse.getCancels().isEmpty()) {
            throw new IllegalStateException("Toss payment cancellation failed.");
        }

        Order order = orderRepository.findByTossOrderId(tossResponse.getOrderId())
                .orElseThrow(() -> new IllegalStateException("Order not found for payment: " + paymentKey));

        BigDecimal totalCanceledAmount = tossResponse.getCancels().stream()
                .map(TossPaymentResponse.Cancel::getCancelAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (tossResponse.getTotalAmount().compareTo(totalCanceledAmount) == 0) {
            order.setStatus(OrderStatus.REFUNDED);
        } else {
            order.setStatus(OrderStatus.PARTIAL_REFUNDED);
        }
        order.setUpdatedAt(LocalDateTime.now());
        orderRepository.save(order);

        tossResponse.getCancels().forEach(cancel -> {
            TransactionHistory transactionHistory = TransactionHistory.builder()
                    .orderId(order.getId())
                    .type(cancelRequest.getCancelAmount() == null ? TransactionType.REFUND : TransactionType.PARTIAL_REFUND)
                    .status(TransactionStatus.SUCCESS)
                    .amount(cancel.getCancelAmount())
                    .referenceKey(cancel.getTransactionKey())
                    .memo(cancel.getCancelReason())
                    .createdAt(cancel.getCanceledAt().toLocalDateTime())
                    .build();
            transactionHistoryRepository.save(transactionHistory);
        });

        log.info("Payment for paymentKey: {} cancelled successfully.", paymentKey);

        return tossResponse;
    }
}