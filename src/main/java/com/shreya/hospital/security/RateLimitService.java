package com.shreya.hospital.security;

import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RateLimitService {

    private static final int LOGIN_MAX_ATTEMPTS = 5;
    private static final long LOGIN_WINDOW_MS = 5 * 60_000L;

    private static final int PUBLIC_MAX_SUBMISSIONS = 5;
    private static final long PUBLIC_WINDOW_MS = 60_000L;

    private final ConcurrentHashMap<String, Deque<Long>> loginFailures = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Deque<Long>> publicSubmissions = new ConcurrentHashMap<>();

    public boolean isLoginBlocked(String ip) {
        Deque<Long> q = loginFailures.get(ip);
        if (q == null) return false;
        long cutoff = System.currentTimeMillis() - LOGIN_WINDOW_MS;
        synchronized (q) {
            prune(q, cutoff);
            return q.size() >= LOGIN_MAX_ATTEMPTS;
        }
    }

    public void recordLoginFailure(String ip) {
        long now = System.currentTimeMillis();
        long cutoff = now - LOGIN_WINDOW_MS;
        Deque<Long> q = loginFailures.computeIfAbsent(ip, k -> new ArrayDeque<>());
        synchronized (q) {
            prune(q, cutoff);
            q.addLast(now);
        }
    }

    public void resetLoginFailures(String ip) {
        loginFailures.remove(ip);
    }

    public boolean allowPublicSubmission(String ip) {
        long now = System.currentTimeMillis();
        long cutoff = now - PUBLIC_WINDOW_MS;
        Deque<Long> q = publicSubmissions.computeIfAbsent(ip, k -> new ArrayDeque<>());
        synchronized (q) {
            prune(q, cutoff);
            if (q.size() >= PUBLIC_MAX_SUBMISSIONS) {
                return false;
            }
            q.addLast(now);
            return true;
        }
    }

    private void prune(Deque<Long> q, long cutoff) {
        while (!q.isEmpty() && q.peekFirst() < cutoff) {
            q.pollFirst();
        }
    }
}
