# Unified multi-stage Dockerfile for Finova (React + Spring Boot single-URL deployment)
FROM node:22-alpine AS frontend-build
WORKDIR /frontend

COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci

COPY frontend/ ./
ARG VITE_API_BASE_URL=/api
ENV VITE_API_BASE_URL=${VITE_API_BASE_URL}
RUN npm run build

FROM eclipse-temurin:21-jdk-alpine AS backend-build
WORKDIR /app

COPY backend/mvnw backend/pom.xml ./
COPY backend/.mvn .mvn
COPY backend/src src
COPY --from=frontend-build /frontend/dist src/main/resources/static

RUN sed -i 's/\r$//' mvnw && chmod +x mvnw && ./mvnw -B -Dmaven.test.skip=true clean package

FROM eclipse-temurin:21-jre-alpine AS runtime
WORKDIR /app

RUN addgroup -S finova && adduser -S finova -G finova \
    && mkdir -p /var/finova/storage \
    && chown -R finova:finova /app /var/finova

COPY --from=backend-build --chown=finova:finova /app/target/*.jar app.jar
COPY --chown=finova:finova backend/docker-entrypoint.sh /app/docker-entrypoint.sh
RUN sed -i 's/\r$//' /app/docker-entrypoint.sh && chmod 755 /app/docker-entrypoint.sh

USER finova

ENV PORT=8080 \
    SPRING_PROFILES_ACTIVE=prod \
    FILE_STORAGE_PATH=/var/finova/storage

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=45s --retries=3 \
  CMD wget -qO- "http://127.0.0.1:${PORT}/actuator/health" | grep -q '"UP"' || exit 1

ENTRYPOINT ["/app/docker-entrypoint.sh"]
