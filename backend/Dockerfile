# ============================================================
# Backend: Spring Boot 3.4.1 (Java 17 + Maven Wrapper)
# ขั้นที่ 1 build jar ด้วย JDK -> ขั้นที่ 2 รันด้วย JRE อย่างเดียว
# ============================================================

# [STAGE 1/2] BUILD: มี JDK + Maven 3.9 สำหรับ compile และแพ็กไฟล์
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

# 1.1) โหลด dependency ก่อน (แยก layer เพื่อใช้ Docker cache)
COPY pom.xml ./
RUN mvn -B -q dependency:go-offline

# 1.2) คัดลอกโค้ดแล้ว build เป็น target/app.jar (ข้าม compile test เพื่อความเร็ว)
COPY src ./src
RUN mvn -B -q package -Dmaven.test.skip=true

# [STAGE 2/2] RUN: ใช้ JRE อย่างเดียว ไม่มี JDK และซอร์สโค้ด (image เล็กลง)
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/app.jar app.jar
ENV PORT=8080

# รันด้วย user ธรรมดา ไม่ใช้ root (ปลอดภัยกว่า)
RUN useradd --system --create-home spring
USER spring

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]