package com.example.payments.payment.repository;

import com.example.payments.payment.domain.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    @Query("SELECT p FROM Payment p JOIN Order o ON p.orderId = o.id WHERE o.userId = :userId")
    List<Payment> findAllByUserId(@Param("userId") Long userId);
}
