# Use Maven base image for building the Spring Boot application
FROM maven:3.9.4-eclipse-temurin-17 AS build

# Set working directory
WORKDIR /app

# Copy pom.xml first
COPY pom.xml .

# Download dependencies (this will create the .m2 repository)
RUN mvn dependency:go-offline -B || mvn dependency:resolve -B

# Copy source code
COPY src ./src

# Build the application
RUN mvn clean package -DskipTests -Dmaven.test.skip=true

# Use OpenJDK 17 runtime image
FROM eclipse-temurin:17-jdk-jammy

# Install necessary packages
RUN apt-get update && apt-get install -y \
    curl \
    && rm -rf /var/lib/apt/lists/*

# Create application directory
WORKDIR /app

# Copy the built JAR file from the build stage
COPY --from=build /app/target/week9-secure-ecommerce-*.jar app.jar

# Create non-root user for security
RUN groupadd -r ecommerce && useradd -r -g ecommerce ecommerce

# Change ownership of the application directory
RUN chown -R ecommerce:ecommerce /app

# Switch to non-root user
USER ecommerce

# Expose the application port
EXPOSE 8080

# Add health check
HEALTHCHECK --interval=30s --timeout=10s --start-period=40s --retries=3 \
    CMD curl -f http://localhost:8080/api/actuator/health || exit 1

# Set JVM options for production
ENV JAVA_OPTS="-Xms512m -Xmx1024m -XX:+UseG1GC -XX:+UseContainerSupport"

# Run the application
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
