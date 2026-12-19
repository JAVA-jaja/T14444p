package th.ac.ipm.auth;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.AutoConfigurationPackage;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "th.ac.ipm")
@AutoConfigurationPackage(basePackages = "th.ac.ipm")
public class PlantRightsApplication {
    public static void main(String[] args) {
        SpringApplication.run(PlantRightsApplication.class, args);
    }
}
