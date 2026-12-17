package th.ac.ipm.auth.certificate.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

import java.util.List;

@Configuration
public class CertWebConfig {

    @Value("${app.cors.allowed-origin:http://localhost:5173}")
    private String allowedOrigin;

    @Bean
    public FilterRegistrationBean<CorsFilter> certCorsFilter() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of(allowedOrigin, "http://localhost:5173", "http://localhost:5174")
                .stream().distinct().toList());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "OPTIONS"));
        config.setAllowedHeaders(List.of("Content-Type", "Authorization", "X-User-Name", "X-User-Role"));
        config.setAllowCredentials(true);
        config.setExposedHeaders(List.of("Content-Disposition"));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/v1/certificates/**", config);
        source.registerCorsConfiguration("/api/v1/files/**", config);

        FilterRegistrationBean<CorsFilter> bean = new FilterRegistrationBean<>(new CorsFilter(source));
        bean.setOrder(Ordered.HIGHEST_PRECEDENCE);
        bean.addUrlPatterns("/api/v1/certificates/*", "/api/v1/files/*");
        return bean;
    }

    @Bean
    public ApplicationRunner renewalPartialUniqueIndexInitializer(JdbcTemplate jdbcTemplate) {
        return args -> {
            try {
                // หนึ่งใบมีคำร้อง PENDING_REVIEW ได้ครั้งละ 1 รายการ (หัวข้อ 4.4)
                jdbcTemplate.execute(
                        "CREATE UNIQUE INDEX IF NOT EXISTS uniq_pending_renewal_per_cert "
                                + "ON renewal_requests (previous_certificate_id) "
                                + "WHERE status = 'PENDING_REVIEW'"
                );
            } catch (Exception ignored) {
                // Non-PostgreSQL test databases (e.g. H2) may not support partial WHERE indexes
            }
        };
    }
}
