# Build local para Fase 2 (GIZ) — compila saltando tests y prepara rutas de datos.
FROM maven:3.8.5-openjdk-17-slim AS build-stage
WORKDIR /src
COPY . .
RUN mvn -q clean package -DskipTests

FROM eclipse-temurin:17-jre AS package-stage
WORKDIR /app
COPY --from=build-stage /src/target/*.jar ./app.jar
COPY --from=build-stage /src/import ./import
# Las fuentes de los PDF se leen de ./fonts al ejecutar (PdfFontProvider); antes no se copiaban.
COPY --from=build-stage /src/fonts ./fonts
RUN mkdir -p /app/documents /app/file_storage
EXPOSE 8080
ENTRYPOINT ["java","-jar","app.jar"]
