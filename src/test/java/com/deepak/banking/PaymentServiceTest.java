package com.deepak.banking;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.deepak.banking.fraud.FraudService;
import com.deepak.banking.payment.OutboxEvent;
import com.deepak.banking.payment.OutboxRepository;
import com.deepak.banking.payment.PaymentEvent;
import com.deepak.banking.payment.PaymentRepository;
import com.deepak.banking.payment.PaymentService;
import com.deepak.banking.payment.ProcessedPayment;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private OutboxRepository outboxRepository;

    @Mock
    private FraudService fraudService;

    @InjectMocks
    private PaymentService paymentService;

    private PaymentEvent event() {
        return new PaymentEvent("pay-1", "acc-1", new BigDecimal("25.00"), "USD", Instant.now());
    }

    @Test
    void duplicatePaymentIsIgnored() {
        when(paymentRepository.existsById("pay-1")).thenReturn(true);

        boolean processed = paymentService.process(event());

        assertFalse(processed);
        verify(paymentRepository, never()).save(any(ProcessedPayment.class));
        verify(outboxRepository, never()).save(any(OutboxEvent.class));
    }

    @Test
    void newPaymentIsSavedWithOutboxEvent() {
        PaymentEvent event = event();
        when(paymentRepository.existsById("pay-1")).thenReturn(false);
        when(fraudService.isSuspicious(event)).thenReturn(false);

        boolean processed = paymentService.process(event);

        assertTrue(processed);
        verify(paymentRepository).save(any(ProcessedPayment.class));
        verify(outboxRepository).save(any(OutboxEvent.class));
    }
}
