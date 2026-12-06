# syntax=docker/dockerfile:1

# ---------- Build ----------
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B package -DskipTests

# ---------- Runtime ----------
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/french-coach-*.jar app.jar

# App port 8080 (management/actuator port 8081 stays internal).
EXPOSE 8080 8081

ENTRYPOINT ["java", "-jar", "app.jar"]
