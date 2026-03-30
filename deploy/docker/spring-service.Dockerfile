# Multi-stage build for any Spring Boot module under backend/ (Maven reactor).
# Build:
#   docker build -f deploy/docker/spring-service.Dockerfile \
#     --build-arg MODULE=auth-service \
#     -t auth-service:local .
#
ARG MODULE
FROM maven:3.9.9-eclipse-temurin-21-alpine AS builder
WORKDIR /workspace
ARG MODULE
RUN test -n "$MODULE" || (echo "MODULE build-arg is required" && exit 1)

COPY backend ./backend

RUN mvn -f backend/pom.xml -pl "${MODULE}" -am package -DskipTests \
    -Dcheckstyle.skip=true \
    -Dmaven.javadoc.skip=true

RUN JAR=$(find "backend/${MODULE}/target" -maxdepth 1 -type f -name '*.jar' ! -name '*.jar.original' | head -n 1) && \
    test -n "$JAR" && cp "$JAR" /workspace/app.jar

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S -g 1001 appgroup && adduser -S -u 1001 -G appgroup appuser
COPY --from=builder /workspace/app.jar /app/app.jar
RUN chown appuser:appgroup /app/app.jar
USER appuser
EXPOSE 8080 8081 8082 8761
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
