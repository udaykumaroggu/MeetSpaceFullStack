# Optional container build. Local Maven startup does not require Docker.
FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /src
COPY pom.xml .
COPY src ./src
RUN mvn -B clean package

FROM eclipse-temurin:17-jre
WORKDIR /app
RUN mkdir -p /app/data && chown -R 10001:10001 /app
COPY --from=build --chown=10001:10001 /src/target/meetspace-fullstack.jar /app/meetspace-fullstack.jar
USER 10001:10001
ENV SERVER_ADDRESS=0.0.0.0 PORT=8084 JWT_REQUIRE_CONFIGURED_SECRET=true DB_URL=jdbc:h2:file:/app/data/meetspace-fullstack-db
EXPOSE 8084
ENTRYPOINT ["java", "-jar", "/app/meetspace-fullstack.jar"]
