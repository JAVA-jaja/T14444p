package th.ac.ipm.auth.service;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.OidcUserInfo;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;
import th.ac.ipm.auth.platform.CurrentUser;
import th.ac.ipm.auth.platform.master.UserAccount;

/** Verifies Google's OIDC result through Spring Security and maps it to an application account and role. */
@Service
public class GoogleOidcUserService extends OidcUserService {
    private final MongoTemplate mongo;

    private final TokenSessionStore sessions;

    public GoogleOidcUserService(MongoTemplate mongo, TokenSessionStore sessions) { this.mongo = mongo; this.sessions = sessions; }

    @Override
    public OidcUser loadUser(OidcUserRequest request) throws OAuth2AuthenticationException {
        OidcUser google = super.loadUser(request);
        String subject = google.getSubject();
        String email = google.getEmail();
        Boolean verified = google.getAttribute("email_verified");
        if (subject == null || subject.isBlank() || email == null || email.isBlank() || !Boolean.TRUE.equals(verified)) {
            throw denied("Google did not provide a verified email address");
        }

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        UserAccount account = mongo.findOne(Query.query(Criteria.where("googleSubject").is(subject)), UserAccount.class, "user_accounts");
        if (account == null) {
            account = mongo.findOne(Query.query(Criteria.where("email").regex("^" + Pattern.quote(normalizedEmail) + "$", "i")), UserAccount.class, "user_accounts");
            if (account != null && account.googleSubject != null && !account.googleSubject.isBlank() && !subject.equals(account.googleSubject)) {
                throw denied("This application account is already linked to another Google account");
            }
        }
        if (account == null) {
            account = new UserAccount();
            account.id = "G-" + UUID.randomUUID();
            account.name = google.getFullName() == null || google.getFullName().isBlank() ? normalizedEmail : google.getFullName().trim();
            account.email = normalizedEmail;
            account.role = CurrentUser.PUBLIC;
            account.status = "active";
            account.createdAt = Instant.now();
        }
        if (!"active".equals(account.status)) throw denied("บัญชีนี้ยังไม่สามารถเข้าสู่ระบบได้ กรุณาติดต่อผู้ดูแลระบบ");
        if (account.role == null || !Set.of(CurrentUser.ADMIN, CurrentUser.VERIFIER, CurrentUser.FARMER, CurrentUser.PUBLIC).contains(account.role)) {
            account.role = CurrentUser.PUBLIC;
        }
        if (account.googleSubject == null && account.passwordHash != null) {
            // first Google sign-in: the password may come from someone who registered this e-mail without owning it
            account.passwordHash = null;
            sessions.revokeUser(account.id);
        }
        account.googleSubject = subject;
        account.email = normalizedEmail;
        if (account.name == null || account.name.isBlank()) account.name = google.getFullName();
        account.updatedAt = Instant.now();
        mongo.save(account);

        Set<GrantedAuthority> authorities = new LinkedHashSet<>(google.getAuthorities());
        authorities.add(new SimpleGrantedAuthority("APP_ROLE_" + account.role));
        Map<String, Object> attributes = new LinkedHashMap<>(google.getClaims());
        attributes.put("app_id", account.id);
        attributes.put("app_name", account.name);
        attributes.put("app_role", account.role);
        attributes.put("app_email", account.email);
        return new ApplicationOidcUser(google, authorities, attributes);
    }

    private static OAuth2AuthenticationException denied(String description) {
        return new OAuth2AuthenticationException(new OAuth2Error("account_not_allowed", description, null), description);
    }

    private static final class ApplicationOidcUser implements OidcUser {
        private final OidcUser delegate;
        private final Set<GrantedAuthority> authorities;
        private final Map<String, Object> attributes;

        private ApplicationOidcUser(OidcUser delegate, Set<GrantedAuthority> authorities, Map<String, Object> attributes) {
            this.delegate = delegate;
            this.authorities = Collections.unmodifiableSet(new LinkedHashSet<>(authorities));
            this.attributes = Collections.unmodifiableMap(new LinkedHashMap<>(attributes));
        }
        @Override public Map<String, Object> getClaims() { return attributes; }
        @Override public OidcUserInfo getUserInfo() { return delegate.getUserInfo(); }
        @Override public OidcIdToken getIdToken() { return delegate.getIdToken(); }
        @Override public Map<String, Object> getAttributes() { return attributes; }
        @SuppressWarnings("unchecked")
        @Override public <T> T getAttribute(String name) { return (T) attributes.get(name); }
        @Override public Set<GrantedAuthority> getAuthorities() { return authorities; }
        @Override public String getName() { return delegate.getName(); }
    }
}
