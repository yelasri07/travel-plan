# syntax=docker/dockerfile:1

# Stage 1: Build the application
FROM maven:3.9.6-eclipse-temurin-21 AS builder

WORKDIR /build

COPY pom.xml .
COPY src ./src

RUN --mount=type=cache,id=maven-repo,target=/root/.m2/repository \
    mvn clean package -DskipTests

# Stage 2: Runtime
FROM eclipse-temurin:17

WORKDIR /app
COPY --from=builder /build/target/*.jar app.jar

ENTRYPOINT ["java", "-jar", "/app.jar"]
