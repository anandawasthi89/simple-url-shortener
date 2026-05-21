# Stage 1: The Compilation/Build Environment
FROM eclipse-temurin:21-jdk-jammy AS build
WORKDIR /app

# Copy Maven wrapper and metadata first
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw

# Download dependencies in offline mode to maximize layer caching
RUN ./mvnw -B dependency:go-offline

# Copy source code and build the application
COPY src ./src
RUN ./mvnw -B clean package -DskipTests

# Standardize the JAR name so Stage 2 can find it reliably
RUN find target -maxdepth 1 -type f -name '*.jar' ! -name '*.original' -exec cp {} target/app.jar \;


# Stage 2: The Hardened Slim Runtime Environment
FROM eclipse-temurin:21-jre-jammy
WORKDIR /app

# Create a non-root system user for security
RUN useradd -m spring && chown -R spring:spring /app
USER spring

# Copy the standardized JAR safely from the previous "build" stage
COPY --from=build --chown=spring:spring /app/target/app.jar app.jar

EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]
