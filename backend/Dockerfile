# syntax=docker/dockerfile:1

# Builds the backend image from source. CI runs the test suite before building, so
# tests are skipped here. REVISION is the version embedded in the build (see RELEASE.md).

FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /src
# Dependencies get their own layer, rebuilt only when pom.xml changes, so the layer
# cache (local or CI) avoids downloading them on every build.
COPY pom.xml ./
RUN mvn -B --no-transfer-progress dependency:go-offline
COPY src ./src
ARG REVISION=dev-SNAPSHOT
RUN mvn -B --no-transfer-progress -Drevision="${REVISION}" -DskipTests package \
 && java -Djarmode=tools -jar target/app.jar extract --layers --launcher --destination /extracted \
 && rm -rf target # keeps this per-commit layer, exported to the CI cache, small

FROM eclipse-temurin:25-jre
# /data/storage is where uploads go (INATrace.fileStorage.root). It exists in the image,
# owned by the application user, so a volume mounted there inherits a writable owner.
RUN groupadd --system inatrace && useradd --system --gid inatrace --home-dir /app inatrace \
 && mkdir -p /data/storage /app/documents /app/file_storage \
 && chown -R inatrace:inatrace /data /app
# Adaptación GIZ: la configuración viaja en la imagen (application.properties, sin secretos) y los
# volúmenes de los despliegues del contrato montan /app/documents y /app/file_storage.
WORKDIR /app

# Read the PDF fonts from the working directory at runtime.
COPY fonts ./fonts

# One layer per Spring Boot layer, least to most frequently changed.
COPY --from=build /extracted/dependencies/ ./
COPY --from=build /extracted/spring-boot-loader/ ./
COPY --from=build /extracted/snapshot-dependencies/ ./
COPY --from=build /extracted/application/ ./

# Adaptación GIZ: la imagen lleva src/main/resources/application.properties, que no tiene secretos
# y toma la base, la clave JWT y las integraciones de variables de entorno. Una configuración
# montada en /app/config/application.properties tiene prioridad (Spring Boot lee ./config/).
USER inatrace
EXPOSE 8080
ENTRYPOINT ["java", "-Duser.timezone=UTC", "org.springframework.boot.loader.launch.JarLauncher"]
