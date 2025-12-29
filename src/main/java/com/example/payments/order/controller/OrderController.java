package com.example.payments.order.controller;

import com.example.payments.order.dto.OrderCreateRequest;
import com.example.payments.order.dto.OrderCreateResponse;
import com.example.payments.order.service.OrderService;
import com.example.payments.user.repository.UserRepository; // Import UserRepository
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
@Slf4j
public class OrderController {

    private final OrderService orderService;
    private final UserRepository userRepository; // Inject UserRepository

    @PostMapping
    public ResponseEntity<OrderCreateResponse> createOrder(@Valid @RequestBody OrderCreateRequest request) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String userEmail = authentication.getName(); // Get email from authenticated principal

        // Fetch user ID from UserRepository using email
        Long userId = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new IllegalStateException("Authenticated user not found in database: " + userEmail))
                .getId();

        log.info("Received order creation request for userId: {} with productId: {} and quantity: {}", userId, request.getProductId(), request.getQuantity());
        OrderCreateResponse response = orderService.createOrder(request, userId);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }
}
