package com.deepak.banking.fraud;

import java.math.BigDecimal;
import java.time.Duration;
import org.springframework.stereotype.Service;

/**
 * Real-time fraud scoring for the payment saga.
 *
 * <p>Velocity is the primary signal: how many payments (and how much value)
 * an account has initiated in a recent window, counted in Redis with a
 * sliding-window counter. The resulting risk score maps to a decision:
 * approve, send to manual review, or block outright. The decision is
 * published as a Kafka event so the saga can proceed or compensate
 * (see docs/adr/ADR-002-saga.md).
 */
@Service
public class FraudService {

    static final int REVIEW_THRESHOLD = 50;
    static final int BLOCK_THRESHOLD = 80;
    static final Duration VELOCITY_WINDOW = Duration.ofMinutes(10);

    public enum Decision { APPROVE, REVIEW, BLOCK }

    public record FraudAssessment(int riskScore, Decision decision) { }

    private final VelocityCounter velocity;

    public FraudService(VelocityCounter velocity) {
        this.velocity = velocity;
    }

    public FraudAssessment assess(String accountId, BigDecimal amount) {
        long recentCount = velocity.recordAndCount(accountId, VELOCITY_WINDOW);
        BigDecimal recentValue = velocity.recentValue(accountId, VELOCITY_WINDOW);

        int score = 0;
        // Velocity: bursts of payments are the classic account-takeover signal.
        if (recentCount > 20) {
            score += 50;
        } else if (recentCount > 10) {
            score += 30;
        } else if (recentCount > 5) {
            score += 15;
        }
        // Large single payment, and large cumulative value in the window.
        if (amount.compareTo(new BigDecimal("10000")) > 0) {
            score += 30;
        } else if (amount.compareTo(new BigDecimal("1000")) > 0) {
            score += 10;
        }
        if (recentValue.compareTo(new BigDecimal("25000")) > 0) {
            score += 20;
        }

        score = Math.min(score, 100);
        Decision decision = score >= BLOCK_THRESHOLD ? Decision.BLOCK
                : score >= REVIEW_THRESHOLD ? Decision.REVIEW
                : Decision.APPROVE;
        return new FraudAssessment(score, decision);
    }
}
