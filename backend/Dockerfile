# ---------- Etapa 1: compilación ----------
FROM eclipse-temurin:17-jdk AS build
WORKDIR /workspace

# Capa cacheable: wrapper + scripts de build + resolución de dependencias
COPY gradlew settings.gradle.kts build.gradle.kts ./
COPY gradle ./gradle
RUN chmod +x gradlew && ./gradlew dependencies --no-daemon > /dev/null

# Código fuente
COPY src ./src
RUN ./gradlew bootJar -x test --no-daemon

# ---------- Etapa 2: ejecución ----------
FROM eclipse-temurin:17-jre
WORKDIR /app

# Usuario sin privilegios
RUN groupadd --system spring && useradd --system --gid spring --no-create-home spring
COPY --from=build /workspace/build/libs/app.jar /app/app.jar
USER spring

EXPOSE 8080
# Las credenciales de Firebase NO se copian a la imagen: llegan como secret de Compose.
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
