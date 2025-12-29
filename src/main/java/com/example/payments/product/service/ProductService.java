package com.example.payments.product.service;

import com.example.payments.product.domain.Product;
import com.example.payments.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
@Slf4j
public class ProductService {

    private final ProductRepository productRepository;

    public List<Product> findAllProducts() {
        log.debug("Fetching all products.");
        return productRepository.findAll();
    }

    public Optional<Product> findProductById(Long id) {
        log.debug("Fetching product with ID: {}", id);
        Optional<Product> product = productRepository.findById(id);
        if (product.isPresent()) {
            log.info("Product found with ID: {}", id);
        } else {
            log.warn("Product not found with ID: {}", id);
        }
        return product;
    }
}
