package com.example.payments.payment.service;

import com.example.payments.order.domain.Order;
import com.example.payments.order.domain.OrderStatus;
import com.example.payments.order.repository.OrderRepository;
import com.example.payments.payment.domain.Payment;
import com.example.payments.payment.domain.TransactionHistory;
import com.example.payments.payment.domain.TransactionStatus;
import com.example.payments.payment.domain.TransactionType;
import com.example.payments.payment.dto.TossApproveResponse;
import com.example.payments.payment.dto.TossWebhookRequest;
import com.example.payments.payment.repository.PaymentRepository;
import com.example.payments.payment.repository.TransactionHistoryRepository;
import com.example.payments.payment.toss.TossPaymentsClient;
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
@Transactional
public class WebhookService {

    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final TransactionHistoryRepository transactionHistoryRepository;
    private final TossPaymentsClient tossPaymentsClient;

    public void processWebhook(TossWebhookRequest request) {
        if ("PAYMENT_STATUS_CHANGED".equals(request.getEventType()) && "DONE".equals(request.getData().getStatus())) {
            String tossOrderId = request.getData().getOrderId();
            String paymentKey = request.getData().getPaymentKey();

            log.info("Processing PAYMENT_STATUS_CHANGED webhook for Toss Order ID: {}", tossOrderId);

            orderRepository.findByTossOrderId(tossOrderId).ifPresent(order -> {
                if (order.getStatus() == OrderStatus.PENDING) {
                    log.info("Found PENDING order. Attempting consistency recovery for Toss Order ID: {}", tossOrderId);

                    // Fetch full payment details from Toss to verify and get all necessary data
                    TossApproveResponse tossResponse = tossPaymentsClient.confirmPayment(
                            paymentKey,
                            tossOrderId,
                            order.getAmount().toPlainString() // Use amount from our order to confirm
                    ).block(); // Blocking for simplicity, consider reactive approach

                    if (tossResponse != null && "DONE".equals(tossResponse.getStatus())) {
                        handleSuccessfulPayment(order, tossResponse);
                        log.info("Consistency recovery successful for Toss Order ID: {}", tossOrderId);
                    } else {
                        log.error("Consistency recovery failed: Toss confirmation failed for Toss Order ID: {}", tossOrderId);
                    }
                } else {
                    log.info("Order status is already {}, skipping webhook processing for Toss Order ID: {}", order.getStatus(), tossOrderId);
                }
            });
        }
    }

    private void handleSuccessfulPayment(Order order, TossApproveResponse tossResponse) {
        // Update Order Status
        order.setStatus(OrderStatus.PAID);
        order.setUpdatedAt(LocalDateTime.now());
        orderRepository.save(order);

        // Save Payment Details
        Payment payment = Payment.builder()
                .orderId(order.getId())
                .paymentKey(tossResponse.getPaymentKey())
                .tossOrderId(tossResponse.getOrderId())
                .amount(tossResponse.getTotalAmount())
                .method(tossResponse.getMethod())
                .approvedAt(tossResponse.getApprovedAt()) // Convert OffsetDateTime to LocalDateTime
                .createdAt(OffsetDateTime.now())
                .build();
        paymentRepository.save(payment);

        // Save Transaction History
        TransactionHistory transactionHistory = TransactionHistory.builder()
                .orderId(order.getId())
                .type(TransactionType.PAYMENT)
                .status(TransactionStatus.SUCCESS)
                .amount(tossResponse.getTotalAmount())
                .referenceKey(tossResponse.getPaymentKey())
                .memo("Payment confirmed via Webhook")
                .createdAt(LocalDateTime.now())
                .build();
        transactionHistoryRepository.save(transactionHistory);
    }
}
