package com.example.payments.payment.controller;

import com.example.payments.payment.dto.PaymentApproveRequest;
import com.example.payments.payment.dto.PaymentApproveResponse;
import com.example.payments.payment.dto.PaymentCancelRequest;
import com.example.payments.payment.dto.TossPaymentResponse;
import com.example.payments.payment.service.PaymentService;
import com.example.payments.user.repository.UserRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
@Slf4j
public class PaymentController {

    private final PaymentService paymentService;
    private final UserRepository userRepository; // To get userId from email

    @PostMapping("/confirm")
    public ResponseEntity<PaymentApproveResponse> confirmPayment(@Valid @RequestBody PaymentApproveRequest request) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String userEmail = authentication.getName(); // Get email from authenticated principal

        // Fetch user ID from UserRepository using email
        Long userId = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new IllegalStateException("Authenticated user not found in database: " + userEmail))
                .getId();

        log.info("Received payment confirmation request for Toss Order ID: {} by userId: {}", request.getOrderId(), userId);
        PaymentApproveResponse response = paymentService.approvePayment(request, userId);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping("/{paymentKey}/cancel")
    public ResponseEntity<TossPaymentResponse> cancelPayment(
            @PathVariable String paymentKey,
            @Valid @RequestBody PaymentCancelRequest request) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String userEmail = authentication.getName();
        Long userId = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new IllegalStateException("Authenticated user not found"))
                .getId();

        log.info("Received payment cancellation request for paymentKey: {} by userId: {}", paymentKey, userId);
        TossPaymentResponse response = paymentService.cancelPayment(paymentKey, request, userId);
        return ResponseEntity.ok(response);
    }
}
