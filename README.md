# INATrace — adaptación DAP / GIZ

Adaptación de la plataforma de trazabilidad **INATrace** para el proyecto
**daBio TraDe** (GIZ · G-011317-007), con instancias por institución
(**ANACAFÉ**, **AGEXPORT**, **FEDECOVERA**).

> Un solo código, varios **"sabores"**: las diferencias entre instituciones se resuelven con
> **configuración y overlays**, no con forks del código. Así cada corrección se hace una sola vez.

## Estructura

```
backend/      API REST (Java 17 · Spring Boot) + Dockerfile
frontend/     SPA (Angular · Nginx) + Dockerfile + nginx.conf
deploy/
  base/       stack común (db + backend + frontend)
  anacafe/    overlay: puerto, branding, .env.example
  agexport/   overlay: puerto, branding, .env.example
docs/         hallazgos técnicos, puesta en marcha y notas
```

## Puesta en marcha (por institución)

```bash
cd deploy/anacafe          # o agexport
cp .env.example .env       # completar los secretos
docker compose -f ../base/docker-compose.yml -f docker-compose.yml --env-file .env up -d
```

Generar los secretos:

```bash
openssl rand -hex 32       # JWT_SIGNING_KEY
openssl rand -base64 24    # DB_PASSWORD y DB_ROOT_PASSWORD
```

La aplicación queda en `http://<host>:${PUBLIC_PORT}`. El frontend sirve la SPA y hace proxy de
`/api` al backend en el mismo origen, así que **basta con publicar un dominio** por instancia
(detrás de un reverse proxy con TLS).

## Imágenes (GHCR)

Cada push a `main` y cada tag `v*` publica en GitHub Container Registry:

| Imagen | Sabores | Por qué |
|--------|---------|---------|
| `ghcr.io/<owner>/inatrace-backend` | **uno solo** | Toda su configuración (BD, JWT, SMTP, AgStack) se inyecta por variables de entorno en runtime: no hay nada que diferenciar por institución. |
| `ghcr.io/<owner>/inatrace-frontend` | `-anacafe`, `-agexport` | En Angular 10 los colores del tema **se compilan** (no hay CSS custom properties), así que la marca se aplica en build. |

Ejemplo de etiquetas: `inatrace-frontend:latest-anacafe`, `inatrace-frontend:1.2.0-agexport`.

### Cómo se personaliza un sabor

Lo que se coloque en `frontend/branding/<sabor>/src/` **sobrescribe** `frontend/src/` antes de
compilar (colores en `_variables.scss`, `theme.service.ts`, logos en `assets/`). Sin
personalización, el sabor compila con el tema por defecto de INATrace. Ver el README de cada
carpeta de sabor.

La configuración **funcional** (URLs, `MAPBOX_ACCESS_TOKEN`, `GOOGLE_MAPS_API_KEY`, rutas de
subida) sí es de runtime: se resuelve al arrancar el contenedor mediante `env.js`, sin recompilar.

En producción **fijá una versión inmutable** (`:1.2.0` o el tag por SHA), nunca `:latest`.
Las instituciones solo hacen `docker compose pull && docker compose up -d`.

## Configuración

Todos los secretos y parámetros se leen de **variables de entorno** (nada horneado en el código):

| Variable | Obligatoria | Descripción |
|----------|-------------|-------------|
| `JWT_SIGNING_KEY` | sí | Clave de firma de los tokens |
| `DB_PASSWORD`, `DB_ROOT_PASSWORD` | sí | Credenciales de MySQL |
| `DB_NAME`, `DB_USERNAME` | no | Por defecto `inatrace` |
| `SMTP_HOST`, `SMTP_PORT` | recomendada | Correo saliente |
| `AGSTACK_URL`, `AGSTACK_USER`, `AGSTACK_PASSWORD` | opcional | Asset Registry (GeoID / EUDR) |
| `PUBLIC_PORT` | no | Puerto publicado (por defecto 8080) |

## Instalación limpia

Sobre una base de datos nueva, el arranque requiere tres correcciones **ya incluidas** en este
repositorio (detalle en [`docs/HALLAZGOS-tecnicos.md`](docs/HALLAZGOS-tecnicos.md)):

1. Proveer el servidor de correo (bean `JavaMailSender`) aunque el envío esté deshabilitado.
2. Migraciones SQL `V2023_*` neutralizadas — hacían `DROP` de columnas ya inexistentes.
3. `JpaMigrationResolver` corregido para que se siembren los datos base (países, unidades, tipos).

Verificación de éxito: la API responde en `/swagger-ui`, el login funciona y la base contiene los
249 países sembrados.

## Branding por institución

Cada overlay monta `deploy/<institucion>/branding/` en el frontend (logo, favicon, colores).
No requiere reconstruir la imagen.

## Licencia

INATrace es software libre bajo **MPL-2.0**. Ver [`NOTICE.md`](NOTICE.md) para la procedencia
upstream, los cambios aplicados y las condiciones de propiedad intelectual del contrato.
