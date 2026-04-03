# Dockerfile for Fraud Detection Spring Boot Application
# Multi-stage build for optimized image size

# Stage 1: Build stage
FROM maven:3.9.4-eclipse-temurin-21 AS builder

WORKDIR /build

# Copy pom.xml and source code
COPY pom.xml .
COPY src/ src/

# Build the application
RUN mvn clean package -DskipTests

# Stage 2: Runtime stage
FROM eclipse-temurin:21-jre-slim

WORKDIR /app

# Copy built JAR from builder stage
COPY --from=builder /build/target/fraud-detection-system-*.jar app.jar

# Expose port
EXPOSE 8080

# Environment variables (can be overridden)
ENV SPRING_DATASOURCE_URL=jdbc:mysql://mysql:3306/fraud_system
ENV SPRING_DATASOURCE_USERNAME=root
ENV SPRING_DATASOURCE_PASSWORD=2008
ENV FRAUD_DETECTION_MODE=hybrid
ENV FRAUD_ML_THRESHOLD=0.7
ENV ML_SERVICE_URL=http://localhost:5000
ENV ML_SERVICE_ENABLED=true

# Health check
HEALTHCHECK --interval=30s --timeout=3s --start-period=40s --retries=3 \
    CMD curl -f http://localhost:8080/dashboard || exit 1

# Run the application
ENTRYPOINT ["java", "-Djava.security.egd=file:/dev/./urandom", "-jar", "app.jar"]
