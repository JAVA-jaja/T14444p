package th.ac.ipm.auth.service;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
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
    private final MongoTemplate mongoTemplate;

    public TokenSessionStore(ObjectProvider<MongoTemplate> mongoProvider) {
        this.mongoTemplate = mongoProvider.getIfAvailable();
    }

    public TokenSession create(String token, String userId, String name, String role, boolean remember) {
        Instant now = Instant.now();
        Instant expiresAt = now.plus(remember ? REMEMBER_TTL : DEFAULT_TTL);
        TokenSession session = new TokenSession(token, userId, name, role, now, expiresAt);
        cache.put(token, session);
        if (mongoTemplate != null) {
            try {
                mongoTemplate.save(session);
            } catch (Exception ignored) {
                // Keep in-memory session usable even if MongoDB is unavailable during lightweight tests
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

        if (mongoTemplate != null) {
            try {
                TokenSession fromDb = mongoTemplate.findById(trimmed, TokenSession.class);
                if (fromDb != null) {
                    if (fromDb.isExpired()) {
                        revoke(trimmed);
                        return Optional.empty();
                    }
                    cache.put(trimmed, fromDb);
                    return Optional.of(fromDb);
                }
            } catch (Exception ignored) {
                return Optional.empty();
            }
        }
        return Optional.empty();
    }

    /** Signs the account out everywhere (suspended, disabled, role or password changed). */
    public void revokeUser(String userId) {
        if (mongoTemplate != null) {
            mongoTemplate.remove(Query.query(Criteria.where("userId").is(userId)), TokenSession.class);
        }
        cache.values().removeIf(session -> userId.equals(session.getUserId()));
    }

    /** Keeps open sessions showing the account's current name. */
    public void renameUser(String userId, String name) {
        if (mongoTemplate != null) {
            mongoTemplate.updateMulti(Query.query(Criteria.where("userId").is(userId)), Update.update("name", name), TokenSession.class);
        }
        cache.values().stream().filter(session -> userId.equals(session.getUserId())).forEach(session -> session.setName(name));
    }

    public void revoke(String token) {
        if (token == null || token.isBlank()) {
            return;
        }
        String trimmed = token.trim();
        cache.remove(trimmed);
        if (mongoTemplate != null) {
            try {
                mongoTemplate.remove(Query.query(Criteria.where("_id").is(trimmed)), TokenSession.class);
            } catch (Exception ignored) {
            }
        }
    }
}
