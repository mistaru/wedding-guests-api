# ---------- сборка ----------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app

# сначала только pom — слой с зависимостями кэшируется между сборками
COPY pom.xml .
RUN mvn -B dependency:go-offline

COPY src ./src
RUN mvn -B clean package -DskipTests

# ---------- запуск ----------
FROM eclipse-temurin:21-jre
WORKDIR /app

# curl нужен для healthcheck в docker-compose
RUN apt-get update \
 && apt-get install -y --no-install-recommends curl \
 && rm -rf /var/lib/apt/lists/*

ENV TZ=Asia/Bishkek

COPY --from=build /app/target/wedding-guests-api-1.0.0.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
