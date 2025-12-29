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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private OrderService orderService;

    private Product testProduct;
    private OrderCreateRequest createRequest;
    private Long testUserId = 1L;

    @BeforeEach
    void setUp() {
        testProduct = Product.builder()
                .id(1L)
                .name("Test Product")
                .description("Description")
                .price(BigDecimal.valueOf(100.00))
                .availableStock(10)
                .version(0L)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        createRequest = OrderCreateRequest.builder()
                .productId(1L)
                .quantity(2)
                .build();
    }

    @Test
    void createOrder_success() {
        when(productRepository.findById(testProduct.getId())).thenReturn(Optional.of(testProduct));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
            Order order = invocation.getArgument(0);
            order.setId(1L); // Simulate ID generation
            return order;
        });

        OrderCreateResponse response = orderService.createOrder(createRequest, testUserId);

        assertNotNull(response);
        assertEquals(1L, response.getOrderId());
        assertEquals(testProduct.getId(), response.getProductId());
        assertEquals(createRequest.getQuantity(), response.getQuantity());
        assertEquals(OrderStatus.PENDING.name(), response.getOrderStatus());

        // Verify stock decrease
        assertEquals(8, testProduct.getAvailableStock()); // 10 - 2
        verify(productRepository, times(1)).save(testProduct);
        verify(orderRepository, times(1)).save(any(Order.class));
    }

    @Test
    void createOrder_productNotFound() {
        when(productRepository.findById(anyLong())).thenReturn(Optional.empty());

        assertThrows(ProductNotFoundException.class, () -> orderService.createOrder(createRequest, testUserId));

        verify(orderRepository, never()).save(any(Order.class));
        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void createOrder_insufficientStock() {
        testProduct.setAvailableStock(1); // Set stock lower than requested quantity
        when(productRepository.findById(testProduct.getId())).thenReturn(Optional.of(testProduct));

        assertThrows(InsufficientStockException.class, () -> orderService.createOrder(createRequest, testUserId));

        verify(orderRepository, never()).save(any(Order.class));
        verify(productRepository, never()).save(any(Product.class));
    }
}
