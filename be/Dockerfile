# syntax=docker/dockerfile:1

# --- Stage 1: Build Spring Boot JAR with Gradle & Java 25 ---
FROM eclipse-temurin:25-jdk-noble AS builder
WORKDIR /app

# Copy Gradle wrapper & build scripts first for better layer caching
COPY gradlew settings.gradle build.gradle ./
COPY gradle ./gradle
RUN sed -i 's/\r$//' gradlew && chmod +x gradlew \
    && ./gradlew dependencies --no-daemon

# Copy source and build fat JAR
COPY src ./src
RUN ./gradlew bootJar --no-daemon -x test

# --- Stage 2: Runtime (Ubuntu Noble glibc required by Google OR-Tools native JNI libs) ---
FROM eclipse-temurin:25-jre-noble AS runtime
WORKDIR /app

RUN apt-get update \
    && apt-get install -y --no-install-recommends curl libstdc++6 \
    && rm -rf /var/lib/apt/lists/* \
    && useradd --system --create-home --shell /usr/sbin/nologin appuser

COPY --from=builder /app/build/libs/*-SNAPSHOT.jar /app/app.jar
RUN chown appuser:appuser /app/app.jar

USER appuser
EXPOSE 8080

HEALTHCHECK --interval=15s --timeout=5s --start-period=45s --retries=5 \
    CMD curl -fsS http://localhost:8080/api/policy-presets > /dev/null || exit 1

ENTRYPOINT ["java", "--enable-native-access=ALL-UNNAMED", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
