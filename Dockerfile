# ---------- Build stage: JDK + Maven wrapper ----------
FROM eclipse-temurin:17-jdk-alpine AS builder
WORKDIR /workspace

COPY pom.xml mvnw ./
COPY .mvn .mvn
# Dependencies get their own layer so source edits do not re-download them
RUN chmod +x mvnw && ./mvnw dependency:go-offline -B

COPY src src
# Tests run in the pipeline before this image is built
RUN ./mvnw clean package -B -DskipTests

# ---------- Runtime stage: JRE only ----------
FROM eclipse-temurin:17-jre-alpine
# Pick up OS security patches released after the base image was published
RUN apk upgrade --no-cache
WORKDIR /app

COPY --from=builder /etc/ssl/certs/ca-certificates.crt /etc/ssl/certs/ca-certificates.crt

# Amazon RDS certificate authorities, used by sslmode=verify-full
RUN mkdir -p /app/certs
ADD --chmod=644 https://truststore.pki.rds.amazonaws.com/global/global-bundle.pem /app/certs/rds-global-bundle.pem

# Unprivileged user with a fixed numeric id
RUN addgroup -S -g 10001 spring && adduser -S -u 10001 -G spring spring

COPY --from=builder /workspace/target/*.jar app.jar
USER 10001:10001

EXPOSE 8080
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70"
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
  CMD wget -qO- http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["java", "-jar", "app.jar"]
