# ─────────────────────────────────────────────────────────────────────────────
# Stage 1: Build – Maven 3.9 + Java 21
# ─────────────────────────────────────────────────────────────────────────────
FROM maven:3.9.9-eclipse-temurin-21 AS builder

WORKDIR /build

# Cache dependency downloads separately from source compilation.
# This layer is only invalidated when pom.xml changes.
COPY pom.xml .
RUN mvn dependency:go-offline -q

COPY src ./src
RUN mvn package -DskipTests -q

# ─────────────────────────────────────────────────────────────────────────────
# Stage 2: Runtime – Eclipse Temurin 21 JRE + Node.js 22 LTS
# The MCP client spawns `google-flights-mcp` as a subprocess (no API key needed),
# so Node.js must be present in the runtime image alongside the JRE.
# ─────────────────────────────────────────────────────────────────────────────
FROM eclipse-temurin:21-jre-jammy

# Install Node.js 22 LTS and google-flights-mcp globally.
RUN apt-get update && \
    apt-get install -y --no-install-recommends curl ca-certificates && \
    curl -fsSL https://deb.nodesource.com/setup_22.x | bash - && \
    apt-get install -y --no-install-recommends nodejs && \
    npm install -g google-flights-mcp && \
    apt-get clean && \
    rm -rf /var/lib/apt/lists/*

# Non-root user – GKE security best practice
RUN groupadd --gid 1001 appgroup && \
    useradd  --uid 1001 --gid appgroup --no-create-home --shell /usr/sbin/nologin appuser

WORKDIR /app

COPY --from=builder /build/target/flight-price-agent-*.jar app.jar

ENV SPRING_PROFILES_ACTIVE=prod

USER appuser

EXPOSE 8080

ENTRYPOINT ["java", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=75.0", \
  "-Djava.io.tmpdir=/tmp", \
  "-jar", "app.jar"]
