# syntax=docker/dockerfile:1

# ---- Build ---------------------------------------------------------------
FROM eclipse-temurin:25-jdk-noble AS build
WORKDIR /workspace

# Függőségek külön rétegben, hogy kódváltozásnál ne töltődjenek le újra
COPY mvnw pom.xml checkstyle.xml ./
COPY .mvn .mvn
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw && ./mvnw -B -q dependency:go-offline

COPY src/main src/main
# A tesztek a CI-ban futnak (lásd .github/workflows/backend-ci.yml); itt csak a csomagolás.
RUN ./mvnw -B -q package -DskipTests -Dcheckstyle.skip

# ---- Futtatás --------------------------------------------------------------
FROM eclipse-temurin:25-jre-noble
WORKDIR /app

RUN groupadd --system app && useradd --system --gid app --no-create-home app
COPY --from=build /workspace/target/parcel-gateway.jar app.jar
USER app

ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75.0" \
    SERVER_PORT=8082
EXPOSE 8082

# Élő-e a folyamat (a backend elérhetőségét a readiness jelzi, nem ez)
HEALTHCHECK --interval=15s --timeout=3s --start-period=40s --retries=5 \
  CMD bash -c 'exec 3<>/dev/tcp/127.0.0.1/8082 && printf "GET /actuator/health/liveness HTTP/1.0\r\n\r\n" >&3 && grep -q "UP" <&3'

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
