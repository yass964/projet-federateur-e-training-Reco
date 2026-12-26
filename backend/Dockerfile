# Étape 1 (builder) : Maven + JDK, jamais présents dans l'image finale
FROM maven:3.9-eclipse-temurin-17 AS builder
WORKDIR /build
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY config ./config
COPY src ./src
# Les tests sont exécutés par la CI, pas pendant la construction de l'image
RUN mvn -B -q package -DskipTests

# Étape 2 (runner) : JRE seul, utilisateur non-root
FROM eclipse-temurin:17-jre-alpine
RUN addgroup -S appgroup && adduser -S -G appgroup appuser
WORKDIR /app
COPY --from=builder /build/target/reco-backend-*.jar app.jar
USER appuser
EXPOSE 8000
HEALTHCHECK --interval=10s --timeout=3s --start-period=40s --retries=5 \
  CMD wget -q -O /dev/null "http://127.0.0.1:${PORT:-8000}/health" || exit 1
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
