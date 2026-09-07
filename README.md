<div align="center">

# ☕ INATrace · adaptación DAP

**Trazabilidad de café de la finca a la taza, lista para el EUDR.**
Adaptación de la plataforma INATrace para el proyecto *daBio TraDe* de la GIZ en Guatemala.

[![Build](https://github.com/dapdevs/inatrace-enhanced/actions/workflows/build.yml/badge.svg)](https://github.com/dapdevs/inatrace-enhanced/actions/workflows/build.yml)
[![Licencia](https://img.shields.io/badge/licencia-MPL--2.0-brightgreen)](LICENSE)
[![Java](https://img.shields.io/badge/Java-17-orange?logo=openjdk&logoColor=white)](backend/pom.xml)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3.3-6DB33F?logo=springboot&logoColor=white)](backend/pom.xml)
[![Angular](https://img.shields.io/badge/Angular-10-DD0031?logo=angular&logoColor=white)](frontend/package.json)
[![MySQL](https://img.shields.io/badge/MySQL-8.4-4479A1?logo=mysql&logoColor=white)](deploy/base/docker-compose.yml)
[![GHCR](https://img.shields.io/badge/imágenes-GHCR-2496ED?logo=docker&logoColor=white)](https://github.com/orgs/dapdevs/packages)

</div>

---

## ¿Qué es esto?

INATrace registra el recorrido del café desde la **parcela georreferenciada** del productor hasta el
**lote de exportación**, generando la evidencia que exige el reglamento europeo de deforestación
(**EUDR**). Este repositorio contiene la adaptación para tres instituciones guatemaltecas —
**ANACAFÉ**, **AGEXPORT** y **FEDECOVERA** — más el despliegue reproducible de cada instancia.

> 🔑 **La idea que sostiene todo:** *un solo código, varios sabores.*
> Las diferencias entre instituciones se resuelven con **configuración**, no con copias del código.
> Así cada corrección se hace **una vez** y beneficia a todas.

---

## 🚀 Arranque rápido

La aplicación es **sin estado**: la base de datos es **externa por defecto**. Hay dos caminos.

**A · Producción con base gestionada** *(recomendado: respaldos automáticos y ciclo de vida propio)*

```bash
cd deploy/anacafe                     # o agexport
cp .env.example .env                  # completar secretos y DB_HOST
docker compose -f ../base/docker-compose.yml \
               -f docker-compose.yml --env-file .env up -d
```

**B · Desarrollo u on-premise sin gestor** *(levanta también MySQL)*

```bash
docker compose -f ../base/docker-compose.yml \
               -f ../base/docker-compose.local-db.yml \
               -f docker-compose.yml --env-file .env up -d
```

Generar los secretos:

```bash
openssl rand -hex 32       # JWT_SIGNING_KEY
openssl rand -base64 24    # DB_PASSWORD y DB_ROOT_PASSWORD
```

La aplicación queda en `http://<host>:${PUBLIC_PORT}`. El frontend sirve la SPA y hace proxy de
`/api` al backend **en el mismo origen**, así que basta publicar **un dominio por instancia**
detrás de un reverse proxy con TLS.

> 💡 **¿Por qué la base afuera?** Para que un redeploy —o un borrado descuidado del stack— no se
> lleve los datos por delante, y para que los respaldos los gestione quien sabe hacerlo.

---

## 🧩 Arquitectura del despliegue

```mermaid
flowchart LR
    subgraph GH["GitHub Actions"]
      BE["🏗️ build backend"]
      FE["🏗️ build frontend<br/>(por sabor)"]
    end
    subgraph REG["GHCR"]
      IB["inatrace-backend<br/><b>una imagen</b>"]
      IF["inatrace-frontend<br/><b>-anacafe · -agexport</b>"]
    end
    subgraph A["Instancia ANACAFÉ"]
      A1["frontend :latest-anacafe"] --> A2["backend"] --> A3[("MySQL")]
    end
    subgraph B["Instancia AGEXPORT"]
      B1["frontend :latest-agexport"] --> B2["backend"] --> B3[("MySQL")]
    end
    BE --> IB
    FE --> IF
    IB -.pull.-> A2
    IB -.pull.-> B2
    IF -.pull.-> A1
    IF -.pull.-> B1
```

Cada instancia tiene **su propia base de datos, su dominio y sus secretos**. Nada de una
institución vive dentro de la imagen de otra.

---

## 📦 Imágenes publicadas

| Imagen | Sabores | Por qué |
|--------|---------|---------|
| `ghcr.io/dapdevs/inatrace-backend` | **una sola** | Toda su configuración (BD, JWT, SMTP, AgStack) entra por **variables de entorno en runtime**. No hay nada que diferenciar por institución. |
| `ghcr.io/dapdevs/inatrace-frontend` | `-anacafe` · `-agexport` | En Angular 10 los colores del tema **se compilan** (no hay CSS custom properties), así que la marca se aplica en *build*. |

```
ghcr.io/dapdevs/inatrace-backend:1.0.0
ghcr.io/dapdevs/inatrace-frontend:1.0.0-anacafe
ghcr.io/dapdevs/inatrace-frontend:1.0.0-agexport
```

> ⚠️ En producción **fijá una versión inmutable** (`:1.0.0` o el tag por SHA). Nunca `:latest`:
> se mueve bajo tus pies y rompe la reproducibilidad.

---

## 🎨 Personalizar un sabor

Lo que se coloque en `frontend/branding/<sabor>/src/` **sobrescribe** `frontend/src/` justo antes
de compilar:

| Archivo | Qué controla |
|---------|--------------|
| `src/_variables.scss` | Colores del tema (`$theme-primary`, `$theme-secondary`, `$secondary`…) |
| `src/app/shared-services/theme.service.ts` | Los mismos colores para gráficos y elementos dinámicos |
| `src/assets/…` | Logo, favicon e imágenes institucionales |

Sin personalización, el sabor compila con el tema por defecto de INATrace. Detalles en el README
de cada carpeta de sabor.

**En cambio, la configuración funcional sí es de runtime** — se resuelve al arrancar el contenedor
mediante `env.js`, **sin recompilar**: `APP_BASE_URL`, `QR_CODE_BASE_PATH`, `MAPBOX_ACCESS_TOKEN`,
`GOOGLE_MAPS_API_KEY` y las rutas de subida de archivos.

---

## ⚙️ Configuración

Ningún secreto vive en el código: todo entra por variables de entorno.

| Variable | ¿Obligatoria? | Descripción |
|----------|:---:|-------------|
| `JWT_SIGNING_KEY` | ✅ | Clave de firma de los tokens de sesión |
| `DB_PASSWORD` | ✅ | Contraseña de la base de datos |
| `DB_HOST` · `DB_PORT` | — | Host de la base. Por defecto `db:3306` (el servicio del overlay local) |
| `DB_NAME` · `DB_USERNAME` | — | Por defecto `inatrace` |
| `DB_ROOT_PASSWORD` | solo local | Únicamente con el overlay `local-db`, que crea la instancia |
| `DB_PARAMS` | — | Parámetros extra de conexión JDBC, p. ej. `?useSSL=true` |
| `SMTP_HOST` · `SMTP_PORT` | recomendada | Correo saliente |
| `AGSTACK_URL` · `AGSTACK_USER` · `AGSTACK_PASSWORD` | opcional | Asset Registry: GeoID para EUDR |
| `MAPBOX_ACCESS_TOKEN` | recomendada | Sin token, los mapas se ven en blanco |
| `PUBLIC_PORT` | — | Puerto publicado (por defecto `8080`) |

El stack **se niega a arrancar** si falta `JWT_SIGNING_KEY` o `DB_PASSWORD`. Es a propósito: no
existen valores por defecto inseguros.

---

## 📐 Esquema de despliegue recomendado

> **Estandarizá el _artefacto_, no la herramienta.**
> Lo que este repositorio entrega es un `docker-compose.yml` + `.env` + imágenes con etiqueta
> inmutable. Eso lo consume **Coolify, Portainer, Docker plano** o, más adelante, Kubernetes.
> Imponer un panel que el equipo de TI no sabe operar es un riesgo de sostenibilidad: se cae
> el día que la consultoría termina.

Estos seis puntos son lo que separa un despliegue profesional de uno artesanal. Aplican
**sin importar qué panel se use**:

| # | Principio | Por qué importa | En este repo |
|:-:|-----------|-----------------|:------------:|
| 1 | **Imágenes inmutables desde un registry** | Nunca compilar en el servidor de producción. Lo que se probó es exactamente lo que corre. Usar `:1.0.0` o el tag por SHA, jamás `:latest`. | ✅ GHCR + tags por versión y SHA |
| 2 | **Secretos por variables de entorno** | Ninguna credencial en el código ni en el repositorio. Rotables sin recompilar. | ✅ Todo por `.env`; el stack no arranca sin `JWT_SIGNING_KEY` ni `DB_PASSWORD` |
| 3 | **Volúmenes persistentes declarados** | Lo que no está declarado, se pierde en el primer redeploy. | ✅ `files` y `documents` |
| 4 | **Reverse proxy con TLS y un dominio por instancia** | Cifrado en tránsito y aislamiento entre instituciones. | ✅ Solo se expone el frontend, que proxya `/api` |
| 5 | **Base de datos fuera del ciclo de vida de la app** | Un redeploy —o un borrado descuidado del stack— no puede llevarse los datos. | ✅ Base externa por defecto (`DB_HOST`) |
| 6 | **Restauración probada, no solo configurada** | Un respaldo que nunca se restauró **no es un respaldo**. Ejecutarla al menos una vez por trimestre. | ⚠️ Depende de cada institución |

### Qué panel elegir

No hay una respuesta única: depende del equipo que va a **operarlo después**.

| Perfil de la institución | Recomendación | Por qué |
|--------------------------|---------------|---------|
| Equipo chico, orientado a desarrollo | **Coolify** | Trae pilas incluidas: TLS automático, respaldos de base gestionados, despliegue desde git |
| Departamento de TI tradicional, con hosts Docker y necesidad de roles y auditoría | **Portainer** | Control de accesos por equipos y auditoría más fuertes; encaja con su gobernanza |
| Ya tienen Kubernetes corporativo | Ninguno de los dos | Se les entrega el compose y lo convierten a manifiestos |

En los tres casos **el artefacto es el mismo**, y por eso la elección no compromete el futuro.

---

## ☁️ Despliegue en Coolify

**Una aplicación por institución.** El backend usa **la misma etiqueta** en ambas; el frontend
usa **una etiqueta distinta** por sabor:

| | Instancia ANACAFÉ | Instancia AGEXPORT |
|---|---|---|
| Backend | `inatrace-backend:1.0.0` | `inatrace-backend:1.0.0` ← *la misma* |
| Frontend | `inatrace-frontend:1.0.0-anacafe` | `inatrace-frontend:1.0.0-agexport` ← *distinta* |
| Base de datos | propia | propia |
| Dominio | propio | propio |
| Variables | propias | propias |

Pasos en Coolify:

1. **Registry privado.** Este repositorio es privado, así que sus imágenes en GHCR también lo son.
   Agregá en Coolify una credencial de registry para `ghcr.io` con un **token de GitHub con scope
   `read:packages`**. Sin eso, el `pull` falla con *unauthorized*.
2. **Crear la base de datos como recurso de Coolify** (una por institución, nunca compartida) y
   copiar su host interno a `DB_HOST`. Activar ahí los **respaldos programados**.
3. **Crear una aplicación por institución** a partir de `deploy/base/docker-compose.yml` combinado
   con el overlay correspondiente, o pegando el compose resultante:

   ```bash
   docker compose -f deploy/base/docker-compose.yml \
                  -f deploy/anacafe/docker-compose.yml config
   ```
4. **Cargar las variables** de `deploy/<institución>/.env.example` en el panel de Coolify —
   nunca subir el `.env` al repositorio.
5. **Fijar versiones inmutables** (`:1.0.0`, no `:latest`) para que un redeploy no cambie el
   código sin avisar.
6. **Persistencia:** conservar los volúmenes `files` y `documents` (archivos subidos). La base
   ya no vive en el stack: la respalda Coolify.

> 💡 Como el frontend hace proxy de `/api` al backend en el mismo origen, **basta con exponer el
> frontend**. El backend y MySQL pueden quedar sin publicar.

---

## 🩹 Correcciones para instalación limpia

Sobre una base de datos nueva, INATrace no arranca sin estos tres ajustes, **ya incluidos** aquí:

| # | Problema | Solución |
|:-:|----------|----------|
| 1 | Falta el bean `JavaMailSender` y el contexto no levanta | Proveer host SMTP aunque el envío esté deshabilitado |
| 2 | 20 migraciones `V2023_*` hacen `DROP` de columnas que ya no existen y **bloquean todo arranque** | Neutralizadas conservando su número de versión |
| 3 | `JpaMigrationResolver` ignora la *location* real y **no siembra los datos base** | Corregido con `.locations(location.getDescriptor())` |

✅ **Verificación:** la API responde en `/swagger-ui`, el login funciona y la base trae los
**249 países** sembrados.

El análisis completo está en [`docs/HALLAZGOS-tecnicos.md`](docs/HALLAZGOS-tecnicos.md).

---

## 🗂️ Estructura

```
backend/           API REST · Java 17 · Spring Boot 3.3.3
frontend/          SPA · Angular 10 · nginx
  branding/        personalización por sabor (anacafe · agexport)
deploy/
  base/            stack de aplicación (sin estado) + overlay opcional de MySQL local
  anacafe/         overlay + .env.example + branding
  agexport/        overlay + .env.example + branding
docs/              hallazgos técnicos, puesta en marcha y notas
```

---

## 🛠️ Stack

| Componente | Tecnología |
|-----------|-----------|
| Backend | Java 17 · Spring Boot 3.3.3 · Flyway · MySQL 8.4 |
| Frontend | Angular 10 · TypeScript 3.9 · SCSS · nginx |
| Móvil *(upstream)* | React Native 0.79 · Expo 53 |
| Geoespacial | AgStack Asset Registry (GeoID) · MapBox |
| Entrega | Docker · GitHub Actions · GHCR |

> ℹ️ El frontend corre sobre **Angular 10 / Node 14**, ambos fuera de soporte. Funciona y se
> compila de forma aislada en contenedor, pero conviene planificar su actualización como una
> iniciativa aparte.

---

## 📄 Licencia y procedencia

INATrace es software libre bajo **MPL-2.0**. Este repositorio adapta los repos de
[agstack](https://github.com/agstack), conservando licencia y avisos de atribución.

👉 [`NOTICE.md`](NOTICE.md) detalla el origen upstream, **cada cambio aplicado** y las condiciones
de propiedad intelectual del contrato con la GIZ.

<div align="center"><sub>Proyecto daBio TraDe · G-011317-007 · GIZ</sub></div>
