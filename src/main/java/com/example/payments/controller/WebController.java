package com.example.payments.controller;

import com.example.payments.product.domain.Product;
import com.example.payments.product.service.ProductService;
import com.example.payments.user.domain.User;
import com.example.payments.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;

import java.security.Principal;
import java.util.List;

@Controller
@RequiredArgsConstructor
@Slf4j
public class WebController {

    private final ProductService productService;
    private final UserRepository userRepository;

    @Value("${toss.clientKey}")
    private String tossClientKey;

    @GetMapping("/register")
    public String showRegistrationForm() {
        return "register"; // Refers to register.html
    }

    @GetMapping("/login")
    public String showLoginForm() {
        return "login"; // Refers to login.html
    }

    @GetMapping("/")
    public String home() {
        return "home"; // Refers to home.html
    }

    @GetMapping("/products")
    public String listProducts(Model model) {
        List<Product> products = productService.findAllProducts();
        model.addAttribute("products", products);
        return "products"; // Refers to products.html
    }

    @GetMapping("/products/{id}")
    public String showProductDetail(@PathVariable Long id, Model model) {
        return productService.findProductById(id).map(product -> {
            model.addAttribute("product", product);
            return "product-detail";
        }).orElse("error/404"); // Assuming you have an error/404.html template, or redirect
    }

    @GetMapping("/payment")
    public String showPaymentPage(
            @RequestParam("orderId") Long orderId,
            @RequestParam("tossOrderId") String tossOrderId,
            @RequestParam("orderName") String orderName,
            @RequestParam("amount") BigDecimal amount,
            Model model) {
        model.addAttribute("orderId", orderId);
        model.addAttribute("tossOrderId", tossOrderId);
        model.addAttribute("orderName", orderName);
        model.addAttribute("amount", amount);
        return "payment"; // Refers to payment.html
    }

    @GetMapping("/payment/success")
    public String showPaymentSuccessPage() {
        return "payment-success"; // Refers to payment-success.html
    }

    @GetMapping("/payment/fail")
    public String showPaymentFailPage() {
        return "payment-fail"; // Refers to payment-fail.html
    }

    @GetMapping("/payment/v2")
    public String showPaymentV2Page(
            @RequestParam("orderId") Long orderId,
            @RequestParam("tossOrderId") String tossOrderId,
            @RequestParam("orderName") String orderName,
            @RequestParam("amount") BigDecimal amount,
            Model model,
            Principal principal) {

        // The endpoint is secured, so principal should not be null
        String userEmail = principal.getName();
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with email: " + userEmail));

        log.info("paymentV2 page render reqeust for USER-Email : {}",userEmail);

        model.addAttribute("orderId", orderId);
        model.addAttribute("tossOrderId", tossOrderId);
        model.addAttribute("orderName", orderName);
        model.addAttribute("amount", amount);
        model.addAttribute("customerName", user.getName());
        model.addAttribute("customerEmail", user.getEmail());
        model.addAttribute("customerMobilePhone", user.getPhoneNumber());
        model.addAttribute("tossClientKey", tossClientKey);
        return "payment-v2";
    }

    @GetMapping("/payment/v2/success")
    public String showPaymentV2SuccessPage() {
        return "payment-v2-success"; // Refers to payment-success.html
    }

    @GetMapping("/payment/v2/fail")
    public String showPaymentV2FailPage() {
        return "payment-v2-fail"; // Refers to payment-fail.html
    }

    @GetMapping("/history")
    public String showPaymentHistoryPage() {
        return "payment-history"; // Refers to payment-history.html
    }

}
