# ===== BUILD STAGE =====
FROM gradle:8.5-jdk21 AS build
WORKDIR /app

COPY build.gradle.kts settings.gradle.kts ./

# кеш зависимостей
RUN gradle dependencies --no-daemon

COPY src ./src
RUN gradle bootJar --no-daemon


# ===== RUN STAGE =====
FROM eclipse-temurin:21-jre
WORKDIR /app

COPY --from=build /app/build/libs/*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
