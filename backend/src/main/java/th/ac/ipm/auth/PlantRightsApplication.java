package th.ac.ipm.auth;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;

@SpringBootApplication(scanBasePackages = "th.ac.ipm")
@EnableMongoRepositories(basePackages = "th.ac.ipm")
public class PlantRightsApplication {
    public static void main(String[] args) {
        SpringApplication.run(PlantRightsApplication.class, args);
    }
}
