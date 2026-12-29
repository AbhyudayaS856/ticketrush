package com.Abhyudaya.ticketrush.ratelimit;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.List;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private record Rule(String method, String path, int capacity, Duration period) {
    }

    private static final List<Rule> RULES = List.of(
            new Rule("POST", "/api/auth/login", 5, Duration.ofMinutes(1)),
            new Rule("POST", "/api/auth/register", 5, Duration.ofMinutes(1)),
            new Rule("POST", "/api/bookings", 10, Duration.ofMinutes(1))
    );

    // One bucket per (endpoint, client). Unused buckets are removed after 10 minutes,
    // and there's a maximum, so memory can't grow forever.
    private final Cache<String, TokenBucket> buckets = Caffeine.newBuilder()
            .maximumSize(100_000)
            .expireAfterAccess(Duration.ofMinutes(10))
            .build();

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        Rule rule = findRule(request);
        if (rule == null) {
            chain.doFilter(request, response);   // not a limited endpoint
            return;
        }

        String key = rule.path() + "|" + request.getRemoteAddr();
        TokenBucket bucket = buckets.get(key, k -> new TokenBucket(rule.capacity(), rule.period()));

        if (bucket.tryConsume()) {
            chain.doFilter(request, response);   // allowed
            return;
        }

        long retryAfter = Math.max(1, bucket.secondsUntilNextToken());
        response.setStatus(429);
        response.setHeader("Retry-After", String.valueOf(retryAfter));
        response.setContentType("application/problem+json");
        response.getWriter().write("""
                {"title":"Too many requests","status":429,"detail":"Too many requests. Try again in %d seconds."}
                """.formatted(retryAfter));
    }

    private Rule findRule(HttpServletRequest request) {
        for (Rule rule : RULES) {
            if (rule.method().equals(request.getMethod())
                    && rule.path().equals(request.getRequestURI())) {
                return rule;
            }
        }
        return null;
    }
}