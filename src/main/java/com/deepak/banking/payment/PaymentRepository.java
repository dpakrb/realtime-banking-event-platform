package com.deepak.banking.payment;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<ProcessedPayment, String> {

    List<ProcessedPayment> findByAccountId(String accountId);
}
