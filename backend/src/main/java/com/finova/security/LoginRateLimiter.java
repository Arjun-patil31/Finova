package com.finova.security;

import com.finova.exception.TooManyRequestsException;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class LoginRateLimiter {

    private final int maxRequestsPerMinute;
    private final Map<String, Deque<Instant>> requestWindows = new ConcurrentHashMap<>();

    public LoginRateLimiter(
            @Value("${finova.security.login-rate-limit-per-minute:20}") int maxRequestsPerMinute
    ) {
        this.maxRequestsPerMinute = maxRequestsPerMinute;
    }

    public void checkAllowed(String key) {
        Instant now = Instant.now();
        Instant cutoff = now.minusSeconds(60);

        Deque<Instant> timestamps = requestWindows.computeIfAbsent(key, ignored -> new ArrayDeque<>());
        synchronized (timestamps) {
            while (!timestamps.isEmpty() && timestamps.peekFirst().isBefore(cutoff)) {
                timestamps.pollFirst();
            }
            if (timestamps.size() >= maxRequestsPerMinute) {
                throw new TooManyRequestsException("Too many authentication attempts. Please wait a minute and try again.");
            }
            timestamps.addLast(now);
        }
    }
}
