# One file for both services: docker build --build-arg SERVICE=cost-service backend
FROM eclipse-temurin:25-jdk-noble AS build
WORKDIR /src
COPY . .
# Tests need Docker (Testcontainers), so they run outside the image build: ./mvnw verify
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -q -DskipTests package

FROM eclipse-temurin:25-jre-noble
ARG SERVICE
COPY --from=build /src/${SERVICE}/target/${SERVICE}.jar /app.jar
USER 10001
ENTRYPOINT ["java", "-XX:+UseSerialGC", "-XX:MaxRAMPercentage=60", "-jar", "/app.jar"]
