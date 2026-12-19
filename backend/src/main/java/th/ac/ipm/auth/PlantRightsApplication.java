package th.ac.ipm.auth;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.AutoConfigurationPackage;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(scanBasePackages = "th.ac.ipm")
@AutoConfigurationPackage(basePackages = "th.ac.ipm")
@EnableMongoRepositories(basePackages = "th.ac.ipm")
@EnableAsync
@EnableScheduling
public class PlantRightsApplication {
    public static void main(String[] args) {
        SpringApplication.run(PlantRightsApplication.class, args);
    }
}
