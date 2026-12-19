package th.ac.ipm.auth.certificate.config;

import org.bson.Document;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.data.mongodb.core.index.PartialIndexFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;
import th.ac.ipm.auth.certificate.model.RenewalRequest;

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
    public ApplicationRunner renewalPartialUniqueIndexInitializer(MongoTemplate mongoTemplate) {
        return args -> {
            try {
                // หนึ่งใบมีคำร้อง PENDING_REVIEW ได้ครั้งละ 1 รายการ (หัวข้อ 4.4)
                Index idx = new Index()
                        .on("previousCertificateId", Sort.Direction.ASC)
                        .unique()
                        .named("uniq_pending_renewal_per_cert")
                        .partial(PartialIndexFilter.of(new Document("status", "PENDING_REVIEW")));
                mongoTemplate.indexOps(RenewalRequest.class).ensureIndex(idx);
            } catch (Exception ignored) {
                // Keep startup resilient in non-Mongo test slices
            }
        };
    }
}
