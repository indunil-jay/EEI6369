# Multi-stage Docker build for Spring Boot REST API
FROM eclipse-temurin:17-jdk-alpine AS builder
WORKDIR /workspace

# Copy build definition and wrapper
COPY pom.xml mvnw mvnw.cmd ./
COPY .mvn .mvn

# Pre-fetch dependencies in offline layer
RUN chmod +x mvnw && ./mvnw dependency:go-offline -B

# Copy application source and build jar
COPY src src
RUN ./mvnw clean package -B

# Runtime stage
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

# Copy required CA certificate bundle from builder into runtime image
COPY --from=builder /etc/ssl/certs/ca-certificates.crt /etc/ssl/certs/ca-certificates.crt

# Run as non-root user for security
RUN addgroup -S spring && adduser -S spring -G spring
USER spring:spring

COPY --from=builder /workspace/target/*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
