package com.example.payments.order.service;

import com.example.payments.order.domain.Order;
import com.example.payments.order.domain.OrderStatus;
import com.example.payments.order.dto.OrderCreateRequest;
import com.example.payments.order.dto.OrderCreateResponse;
import com.example.payments.order.exception.InsufficientStockException;
import com.example.payments.order.exception.ProductNotFoundException;
import com.example.payments.order.repository.OrderRepository;
import com.example.payments.product.domain.Product;
import com.example.payments.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;

    @Transactional
    public OrderCreateResponse createOrder(OrderCreateRequest request, Long userId) {
        log.info("Attempting to create order for userId: {} with productId: {} and quantity: {}", userId, request.getProductId(), request.getQuantity());

        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new ProductNotFoundException("Product not found with ID: " + request.getProductId()));

        if (product.getAvailableStock() < request.getQuantity()) {
            throw new InsufficientStockException("Insufficient stock for product ID: " + request.getProductId());
        }

        // Decrease stock
        product.setAvailableStock(product.getAvailableStock() - request.getQuantity());
        product.setUpdatedAt(LocalDateTime.now());
        productRepository.save(product); // Save updated product (stock decreased)

        // Generate unique Toss Order ID
        String tossOrderId = UUID.randomUUID().toString();
        BigDecimal totalAmount = product.getPrice().multiply(BigDecimal.valueOf(request.getQuantity()));

        // Create new order
        Order order = Order.builder()
                .userId(userId)
                .productId(request.getProductId())
                .tossOrderId(tossOrderId) // Set the generated Toss Order ID
                .quantity(request.getQuantity())
                .amount(totalAmount)
                .status(OrderStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        Order savedOrder = orderRepository.save(order);
        log.info("Order created successfully with ID: {} for userId: {}, TossOrderId: {}", savedOrder.getId(), userId, tossOrderId);

        return OrderCreateResponse.builder()
                .orderId(savedOrder.getId())
                .productId(savedOrder.getProductId())
                .quantity(savedOrder.getQuantity())
                .orderStatus(savedOrder.getStatus().name())
                .tossOrderId(savedOrder.getTossOrderId()) // Include tossOrderId
                .orderName(product.getName()) // Include product name as orderName
                .amount(totalAmount) // Include total amount
                .build();
    }
}
