# Definição das variáveis ANTES do FROM
ARG REGISTRY
ARG BASE_IMAGE_NAME

# --- Stage base ---
FROM ${REGISTRY}/${BASE_IMAGE_NAME}:latest AS base

WORKDIR /app

COPY src ./src

# Stage de desenvolvimento
FROM base AS dev

CMD ["mvn", "spring-boot:run", "-Dspring-boot.run.fork=false"]

# Stage de build (compilação)
FROM base AS build

RUN mvn clean package -DskipTests

FROM eclipse-temurin:21-jre AS production

WORKDIR /app

RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/*

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=3s --start-period=120s --retries=3 \
CMD curl -f http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["java", "-jar", "app.jar"]