package com.deepak.banking.account;

import com.deepak.banking.payment.PaymentRepository;
import com.deepak.banking.payment.ProcessedPayment;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** CQRS-style read side: summarises processed payments per account. */
@Service
public class AccountSummaryService {

    private final PaymentRepository paymentRepository;

    public AccountSummaryService(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    public record AccountSummary(String accountId, long paymentCount, BigDecimal totalAmount) {
    }

    @Transactional(readOnly = true)
    public AccountSummary summaryFor(String accountId) {
        List<ProcessedPayment> payments = paymentRepository.findByAccountId(accountId);
        BigDecimal total = payments.stream()
                .map(ProcessedPayment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new AccountSummary(accountId, payments.size(), total);
    }
}
