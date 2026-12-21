# syntax=docker/dockerfile:1

# =========================================================================
# Stage 1: Build and compile the application
# =========================================================================
FROM maven:3.9.6-eclipse-temurin-21 AS builder

WORKDIR /build

COPY pom.xml .
COPY src ./src

RUN --mount=type=cache,id=maven-repo,target=/root/.m2/repository \
    mvn clean package -DskipTests

# =========================================================================
# Stage 2: Minimal runtime environment for production
# =========================================================================
FROM eclipse-temurin:21-jre-jammy AS runner

# Create a non-root user for security purposes
RUN useradd -m appuser
USER appuser

WORKDIR /app

EXPOSE 8761

COPY --from=builder /build/target/*.jar app.jar

ENTRYPOINT ["java", "-jar", "app.jar"]
