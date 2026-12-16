# Etapa 1: compila el proyecto y genera el jar
FROM eclipse-temurin:25-jdk-alpine AS build
WORKDIR /workspace
COPY . .
# gradlew puede venir con saltos de linea de Windows
RUN sed -i 's/\r$//' gradlew \
    && sh ./gradlew :app-service:bootJar -x test --no-daemon --no-configuration-cache

# Etapa 2: solo Java para ejecutar y el jar, sin codigo fuente ni Gradle
FROM eclipse-temurin:25-jre-alpine
RUN addgroup -S appgroup && adduser -S appuser -G appgroup
WORKDIR /app
COPY --from=build --chown=appuser:appgroup /workspace/applications/app-service/build/libs/PersonaService.jar app.jar
ENV JAVA_OPTS="-XX:MaxRAMPercentage=70 -XX:+ExitOnOutOfMemoryError"
# no se ejecuta como root
USER appuser
EXPOSE 8080
ENTRYPOINT ["/bin/sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
