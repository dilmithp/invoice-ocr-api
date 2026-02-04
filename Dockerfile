# Build stage - using full JDK for Maven
# Build stage - using full JDK for Maven
FROM amazoncorretto:17 AS builder

WORKDIR /app

# Install Maven 3.9 (yum version is too old)
RUN yum install -y tar gzip && \
  curl -fsSL https://archive.apache.org/dist/maven/maven-3/3.9.6/binaries/apache-maven-3.9.6-bin.tar.gz | tar -xz -C /opt && \
  ln -s /opt/apache-maven-3.9.6/bin/mvn /usr/bin/mvn && \
  yum clean all

# Copy pom.xml first for dependency caching
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copy source code
COPY src ./src

# Build the application
RUN mvn package -DskipTests -B

# Runtime stage - using slim image
FROM amazoncorretto:17

WORKDIR /app

# Install curl for health checks and add non-root user
RUN yum install -y curl shadow-utils && yum clean all && \
  groupadd -g 1000 appgroup && \
  useradd -u 1000 -g appgroup -s /bin/bash appuser

# Copy the built artifact
COPY --from=builder /app/target/*.jar app.jar

# Set ownership
RUN chown -R appuser:appgroup /app

USER appuser

# Health check
HEALTHCHECK --interval=30s --timeout=3s --start-period=60s --retries=3 \
  CMD curl -sf http://localhost:8080/api/v1/health || exit 1

# Expose port
EXPOSE 8080

# JVM options for containers
ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -Djava.security.egd=file:/dev/./urandom"

# Run the application
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
