package th.ac.ipm.auth.certificate.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import th.ac.ipm.auth.certificate.exception.CertException;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class VerifyRateLimiter {

    private final int maxRequestsPerMinute;
    private final ConcurrentHashMap<String, Deque<Long>> buckets = new ConcurrentHashMap<>();

    public VerifyRateLimiter(@Value("${app.cert.verify-rate-limit-per-min:60}") int maxRequestsPerMinute) {
        this.maxRequestsPerMinute = Math.max(1, maxRequestsPerMinute);
    }

    public void checkAllowed(String clientKey) {
        String key = clientKey != null && !clientKey.isBlank() ? clientKey : "anonymous";
        long nowMs = Instant.now().toEpochMilli();
        long cutoff = nowMs - 60_000L;

        Deque<Long> deque = buckets.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (deque) {
            while (!deque.isEmpty() && deque.peekFirst() < cutoff) {
                deque.pollFirst();
            }
            if (deque.size() >= maxRequestsPerMinute) {
                throw new CertException(HttpStatus.TOO_MANY_REQUESTS, "มีการตรวจสอบถี่เกินกำหนด กรุณารอสักครู่แล้วลองใหม่");
            }
            deque.addLast(nowMs);
        }
    }
}
