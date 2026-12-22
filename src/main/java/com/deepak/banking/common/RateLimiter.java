package com.deepak.banking.common;

/**
 * Thread-safe in-memory token-bucket rate limiter.
 *
 * <p>The bucket starts full, so a burst of up to {@code capacity} requests is
 * admitted immediately; tokens then refill continuously at
 * {@code refillPerSecond}. This guards a single instance (for example one
 * account or API client); a fleet-wide limit would need a shared store such
 * as Redis, since each JVM keeps its own bucket.
 */
public class RateLimiter {

  private final double capacity;
  private final double refillPerSecond;
  private double tokens;
  private long lastRefillNanos;

  public RateLimiter(double capacity, double refillPerSecond) {
    if (capacity <= 0) {
      throw new IllegalArgumentException("capacity must be greater than zero");
    }
    if (refillPerSecond <= 0) {
      throw new IllegalArgumentException("refillPerSecond must be greater than zero");
    }
    this.capacity = capacity;
    this.refillPerSecond = refillPerSecond;
    this.tokens = capacity;
    this.lastRefillNanos = System.nanoTime();
  }

  /** Admits one request if a token is available; never blocks. */
  public synchronized boolean tryAcquire() {
    return tryAcquire(1);
  }

  /** Admits {@code permits} requests atomically if enough tokens are available. */
  public synchronized boolean tryAcquire(int permits) {
    if (permits <= 0) {
      throw new IllegalArgumentException("permits must be greater than zero");
    }
    refill();
    if (tokens < permits) {
      return false;
    }
    tokens -= permits;
    return true;
  }

  public synchronized double availableTokens() {
    refill();
    return tokens;
  }

  private void refill() {
    long now = System.nanoTime();
    double elapsedSeconds = (now - lastRefillNanos) / 1_000_000_000.0;
    if (elapsedSeconds > 0) {
      tokens = Math.min(capacity, tokens + elapsedSeconds * refillPerSecond);
      lastRefillNanos = now;
    }
  }
}
