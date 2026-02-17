# Dockerfile
# Build stage (Quarkus + Maven)
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app

COPY pom.xml .
RUN mvn -q -DskipTests dependency:go-offline

COPY src ./src
RUN mvn -q -DskipTests clean package

# Runtime stage (Quarkus fast-jar)
FROM eclipse-temurin:21-jre
WORKDIR /work

COPY --from=build /app/target/quarkus-app/ ./quarkus-app/

EXPOSE 8080
ENTRYPOINT ["java","-jar","/work/quarkus-app/quarkus-run.jar"]