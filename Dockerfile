FROM gradle:8.12-jdk21-alpine AS build
RUN apk add --no-cache gcompat
WORKDIR /app
COPY settings.gradle build.gradle ./
COPY proto ./proto
COPY user-service ./user-service
COPY expense-service ./expense-service
ARG MODULE
RUN gradle :${MODULE}:bootJar --no-daemon

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
ARG MODULE
COPY --from=build /app/${MODULE}/build/libs/*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
