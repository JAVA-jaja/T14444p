package th.ac.ipm.auth.service;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class TokenSessionStore {

    private static final Duration DEFAULT_TTL = Duration.ofHours(12);
    private static final Duration REMEMBER_TTL = Duration.ofDays(7);

    private final ConcurrentHashMap<String, TokenSession> cache = new ConcurrentHashMap<>();
    private final TokenSessionRepository sessionRepository;

    public TokenSessionStore(ObjectProvider<TokenSessionRepository> repositoryProvider) {
        this.sessionRepository = repositoryProvider.getIfAvailable();
    }

    public TokenSession create(String token, String userId, String name, String role, boolean remember) {
        Instant now = Instant.now();
        Instant expiresAt = now.plus(remember ? REMEMBER_TTL : DEFAULT_TTL);
        TokenSession session = new TokenSession(token, userId, name, role, now, expiresAt);
        cache.put(token, session);
        if (sessionRepository != null) {
            try {
                sessionRepository.save(session);
            } catch (Exception ignored) {
                // Keep in-memory session usable even if DB is unavailable during lightweight unit tests
            }
        }
        return session;
    }

    public Optional<TokenSession> findValid(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        String trimmed = token.trim();
        TokenSession cached = cache.get(trimmed);
        if (cached != null) {
            if (cached.isExpired()) {
                revoke(trimmed);
                return Optional.empty();
            }
            return Optional.of(cached);
        }

        if (sessionRepository != null) {
            try {
                Optional<TokenSession> fromDb = sessionRepository.findById(trimmed);
                if (fromDb.isPresent()) {
                    TokenSession session = fromDb.get();
                    if (session.isExpired()) {
                        revoke(trimmed);
                        return Optional.empty();
                    }
                    cache.put(trimmed, session);
                    return Optional.of(session);
                }
            } catch (Exception ignored) {
                return Optional.empty();
            }
        }
        return Optional.empty();
    }

    public void revoke(String token) {
        if (token == null || token.isBlank()) {
            return;
        }
        String trimmed = token.trim();
        cache.remove(trimmed);
        if (sessionRepository != null) {
            try {
                sessionRepository.deleteById(trimmed);
            } catch (Exception ignored) {
            }
        }
    }
}
