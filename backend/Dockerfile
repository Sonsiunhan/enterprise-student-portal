# syntax=docker/dockerfile:1.7
# Stage 1: Build Spring Boot executable JAR (with BuildKit Maven cache)
FROM maven:3.9.9-eclipse-temurin-21 AS builder
WORKDIR /build

COPY pom.xml .
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -DskipTests package

# Stage 2: Minimal production JRE runtime
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN apk add --no-cache curl \
    && addgroup -S portal && adduser -S portal -G portal

COPY --from=builder /build/target/*.jar /app/app.jar
RUN chown portal:portal /app/app.jar

USER portal
EXPOSE 8080

ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
