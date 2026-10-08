# =========================================================================
# Stage 1: Build and compile the application
# =========================================================================
FROM maven:3.9.6-eclipse-temurin-21 AS builder

# Set the working directory inside the container
WORKDIR /build

# Copy only the dependency configuration files first to leverage Docker caching
COPY pom.xml .

# Download dependencies (this layer is cached unless pom.xml changes)
RUN mvn dependency:go-offline -B

# Copy the actual application source code
COPY src ./src

# Compile and package the application without running tests
RUN mvn clean package -DskipTests

# =========================================================================
# Stage 2: Minimal runtime environment for production
# =========================================================================
FROM eclipse-temurin:21-jre-jammy AS runner

# Create a non-root user for security purposes
RUN useradd -m appuser
USER appuser

WORKDIR /app

# Expose the application port (adjust to match your app config)
EXPOSE 8080

# Copy the compiled JAR file from the builder stage
COPY --from=builder /build/target/*.jar app.jar

# Define the command to execute your application
ENTRYPOINT ["java", "-jar", "app.jar"]
