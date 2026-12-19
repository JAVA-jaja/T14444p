# Run Spring Boot backend against local Windows MongoDB (no Docker auth required)
$env:AUTH_USERNAME = if ($env:AUTH_USERNAME) { $env:AUTH_USERNAME } else { "admin" }
$env:AUTH_PASSWORD = if ($env:AUTH_PASSWORD) { $env:AUTH_PASSWORD } else { "admin123" }
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
