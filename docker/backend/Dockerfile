# syntax=docker/dockerfile:1
# ---- Build stage: compile + package the Spring Boot fat jar ----
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
# Cache dependencies first for faster rebuilds
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q clean package -DskipTests

# ---- Runtime stage: slim JRE image with just the jar ----
FROM eclipse-temurin:21-jre AS runtime
WORKDIR /app
# Non-root user for security
RUN groupadd -r krikbuzz && useradd -r -g krikbuzz krikbuzz
COPY --from=build /build/target/krikbuzz-backend-*.jar /app/app.jar
USER krikbuzz
EXPOSE 8080
# Healthcheck hits the Spring Boot actuator-free health endpoint
HEALTHCHECK --interval=30s --timeout=5s --start-period=40s --retries=3 \
  CMD wget -qO- http://localhost:8080/api/health || exit 1
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
