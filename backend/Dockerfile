# Multi-stage build for Finova Spring Boot 3.5 / Java 21 backend
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app

COPY mvnw pom.xml ./
COPY .mvn .mvn
COPY src src
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw && ./mvnw -B -Dmaven.test.skip=true clean package

FROM eclipse-temurin:21-jre-alpine AS runtime
WORKDIR /app

RUN addgroup -S finova && adduser -S finova -G finova \
    && mkdir -p /var/finova/storage \
    && chown -R finova:finova /app /var/finova

COPY --from=build --chown=finova:finova /app/target/*.jar app.jar
COPY --chown=finova:finova docker-entrypoint.sh /app/docker-entrypoint.sh
RUN sed -i 's/\r$//' /app/docker-entrypoint.sh && chmod 755 /app/docker-entrypoint.sh

USER finova

ENV PORT=8080 \
    SPRING_PROFILES_ACTIVE=prod \
    FILE_STORAGE_PATH=/var/finova/storage

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=45s --retries=3 \
  CMD wget -qO- "http://127.0.0.1:${PORT}/actuator/health" | grep -q '"UP"' || exit 1

ENTRYPOINT ["/app/docker-entrypoint.sh"]
