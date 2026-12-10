# syntax=docker/dockerfile:1
# Shared multi-stage image for every Spring Boot module. Build with:
#   docker build --build-arg MODULE=order-service -t soa/order-service .
FROM maven:3.9-eclipse-temurin-21 AS build
ARG MODULE
WORKDIR /src
COPY . .
# the cache mount keeps downloaded dependencies between module builds
RUN --mount=type=cache,target=/root/.m2 \
    mvn -q -B -pl ${MODULE} -am package -Dmaven.test.skip=true

FROM eclipse-temurin:21-jre-alpine
ARG MODULE
RUN addgroup -S app && adduser -S app -G app
USER app
COPY --from=build /src/${MODULE}/target/${MODULE}.jar /app/app.jar
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
