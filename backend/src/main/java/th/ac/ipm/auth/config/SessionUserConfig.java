package th.ac.ipm.auth.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.filter.OncePerRequestFilter;
import th.ac.ipm.auth.platform.CurrentUser;
import th.ac.ipm.auth.service.TokenSessionStore;

/** Looks up the Bearer token of each API call, so {@link CurrentUser#from} knows who is calling.
 *  It refuses nothing itself: each controller decides whether a sign-in or a role is needed. */
@Configuration
public class SessionUserConfig {
    @Bean
    public FilterRegistrationBean<SessionUserFilter> sessionUserFilter(TokenSessionStore sessions) {
        FilterRegistrationBean<SessionUserFilter> bean = new FilterRegistrationBean<>(new SessionUserFilter(sessions));
        bean.addUrlPatterns("/api/*");
        return bean;
    }

    public static class SessionUserFilter extends OncePerRequestFilter {
        private final TokenSessionStore sessions;
        public SessionUserFilter(TokenSessionStore sessions) { this.sessions = sessions; }

        @Override
        protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
                throws ServletException, IOException {
            String header = request.getHeader(HttpHeaders.AUTHORIZATION);
            if (header != null && header.startsWith("Bearer ")) {
                sessions.findValid(header.substring(7)).ifPresent(session ->
                        request.setAttribute(CurrentUser.ATTRIBUTE, new CurrentUser(session.getUserId(), session.getName(), session.getRole())));
            }
            chain.doFilter(request, response);
        }
    }
}
