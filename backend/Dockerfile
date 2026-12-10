# syntax=docker/dockerfile:1

# ---- Build: compile and package the Spring Boot jar ----
FROM eclipse-temurin:25-jdk AS build
WORKDIR /src

# Dependencies first, so this layer is cached until pom.xml changes.
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline

# Only the compile and package goals run here: tests and the Spotless check already
# ran in ./init.sh step 2, and from F05 the tests need Docker (Testcontainers),
# which isn't available inside `docker build`.
COPY src src
RUN ./mvnw -B -q resources:resources compiler:compile jar:jar spring-boot:repackage \
 && cp target/streakly-api-*.jar /src/app.jar

# ---- Runtime: JRE only, non-root ----
FROM eclipse-temurin:25-jre
RUN groupadd --system app && useradd --system --gid app --no-create-home app
WORKDIR /app
COPY --from=build /src/app.jar /app/app.jar
USER app

# Spring reads PORT via server.port: ${PORT:8080} (Cloud Run sets PORT).
ENV PORT=8080
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
