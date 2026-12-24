package th.ac.ipm.auth;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;

@Configuration
@Profile("!web-test")
@EnableMongoRepositories(basePackages = "th.ac.ipm")
public class MongoRepositoryConfig {
}
