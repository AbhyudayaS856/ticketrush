package com.Abhyudaya.ticketrush.ratelimit;
import java.time.Duration;

// A bucket of tokens that refills at a steady rate.
// Each request takes one token; with none left, the request is refused.
public class TokenBucket {

    private final int capacity;
    private final double tokensPerNano;
    private double tokens;
    private long lastRefillNanos;

    public TokenBucket(int capacity, Duration refillPeriod) {
        this.capacity = capacity;
        this.tokensPerNano = (double) capacity / refillPeriod.toNanos();
        this.tokens = capacity;               // start full
        this.lastRefillNanos = System.nanoTime();
    }

    // synchronized: two requests from the same client can't both take the last token
    public synchronized boolean tryConsume() {
        refill();
        if (tokens >= 1) {
            tokens -= 1;
            return true;
        }
        return false;
    }

    public synchronized long secondsUntilNextToken() {
        refill();
        if (tokens >= 1) {
            return 0;
        }
        double nanosNeeded = (1 - tokens) / tokensPerNano;
        return (long) Math.ceil(nanosNeeded / 1_000_000_000.0);
    }

    // Add the tokens earned since the last check, never more than the capacity
    private void refill() {
        long now = System.nanoTime();
        tokens = Math.min(capacity, tokens + (now - lastRefillNanos) * tokensPerNano);
        lastRefillNanos = now;
    }
}