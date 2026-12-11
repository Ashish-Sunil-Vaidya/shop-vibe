# syntax=docker/dockerfile:1

# Stage 1: Build Application with Eclipse Temurin JDK 27
FROM eclipse-temurin:27-jdk-noble AS builder
WORKDIR /app

# Copy Maven wrapper and POM to leverage layer caching
COPY mvnw ./
COPY .mvn ./.mvn
COPY pom.xml ./
RUN chmod +x mvnw && ./mvnw dependency:go-offline -B

# Copy source files and package executable JAR
COPY src ./src
RUN ./mvnw clean package -DskipTests -B

# Stage 2: Production Runtime with Eclipse Temurin JRE 27
FROM eclipse-temurin:27-jre-noble AS runner
WORKDIR /app

# Install curl for Actuator health check probe
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/*

# Create unprivileged system user for security compliance
RUN groupadd -r shopvibe && useradd -r -g shopvibe -s /bin/false shopvibe

# Copy compiled executable JAR
COPY --from=builder /app/target/shopvibe-*.jar /app/app.jar
RUN chown -R shopvibe:shopvibe /app

USER shopvibe

EXPOSE 8080

# Container healthcheck via Spring Boot Actuator
HEALTHCHECK --interval=30s --timeout=5s --start-period=40s --retries=3 \
  CMD curl -f http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["java", \
  "-XX:+UseG1GC", \
  "-XX:+UseStringDeduplication", \
  "-XX:MaxRAMPercentage=75.0", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-jar", "/app/app.jar"]
