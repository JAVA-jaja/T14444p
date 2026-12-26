# backend สำหรับ E2E รวมทุกระบบ (ไม่รวม unit test จึงสร้างได้เร็ว)
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml ./
COPY src ./src
RUN mvn -B -q package -Dmaven.test.skip=true
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/app.jar app.jar
RUN useradd --system --create-home spring && mkdir uploads && chown spring uploads
USER spring
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app/app.jar"]
