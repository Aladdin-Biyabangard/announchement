FROM gradle:8.10.1-jdk21 AS builder
WORKDIR /app
COPY gradle gradle
COPY gradlew build.gradle settings.gradle ./
RUN ./gradlew dependencies --no-daemon
COPY src src
RUN ./gradlew clean bootJar -x test --no-daemon

FROM eclipse-temurin:21-jre-jammy
WORKDIR /app
COPY --from=builder /app/build/libs/*.jar app.jar

ENV PORT=8091
EXPOSE 8091

ENTRYPOINT ["sh", "-c", "java -jar app.jar --server.port=${PORT}"]
