# INATrace — Puesta en marcha completa (backend + BD + frontend)

> Consultoría GIZ · daBio TraDe · G-011317-007.
> Runbook reproducible de cómo se levantó **toda la plataforma** en Docker, con los arreglos
> necesarios para una **instalación limpia**. Todo corre en un servidor headless; el acceso
> se publica por **Nginx Proxy Manager (NPM)**.

---

## 0. Resultado (lo que queda corriendo)

| Contenedor | Qué es | Puerto host | En red `npm` |
|-----------|--------|-------------|--------------|
| `inatrace-db` | MySQL 8.4 | — | no |
| `inatrace-mail` | MailHog (SMTP dev) | — | no |
| `inatrace-be` | Backend Spring Boot (API REST + Swagger) | `0.0.0.0:8081` → 8080 | sí (`inatrace-be:8080`) |
| `inatrace-fe` | Frontend Angular (SPA) + proxy `/api` | `0.0.0.0:8082` → 80 | sí (`inatrace-fe:80`) |

- API/Swagger: **179 endpoints** · `/swagger-ui/index.html` · `/v3/api-docs`.
- BD: **97 tablas**, **41 migraciones** Flyway, datos base sembrados (**249 países**, tipos de instalación, unidades).
- Consumo total del stack: **~830 MB RAM** (frontend en runtime ~5 MB).

---

## 1. Prerrequisitos

- Docker + Docker Compose (el build de Java y de Angular ocurre **dentro** de Docker; no hace falta JDK/Maven/Node en el host).
- Una red Docker externa llamada `npm` (la de tu Nginx Proxy Manager). Si no existe en este entorno:
  ```bash
  docker network create npm
  ```
  En producción, usar la red real del NPM (ver `docker network ls`).

## 2. Estructura de carpetas

```
inatrace/
├── meta/        → repo de documentación (agstack/inatrace)
├── backend/     → inatrace-backend (Java 17 / Spring Boot 3.3.3)
├── frontend/    → inatrace-frontend (Angular 22 / Node 26)
├── mobile/      → inatrace-mobile (Expo / React Native)  [no levantado aún]
└── _run/        → orquestación (docker-compose.yml)      ← se ejecuta desde aquí
```

Los repos se clonaron con:
```bash
git clone https://github.com/agstack/inatrace-backend.git  backend
git clone https://github.com/agstack/inatrace-frontend.git frontend
git clone https://github.com/agstack/inatrace-mobile.git   mobile
```

## 3. Levantar todo

```bash
cd inatrace/_run
docker compose up -d --build     # construye backend (Maven) y frontend (Angular) y levanta el stack
docker compose logs -f inatrace-be
```

- Detener: `docker compose down`  ·  Borrar datos y empezar limpio: `docker compose down -v`.
- Acceso local (headless): `http://<host>:8081/swagger-ui/index.html` (API) y `http://<host>:8082/` (app).

## 4. Publicar por Nginx Proxy Manager

El frontend ya proxya `/api` al backend, así que **una sola URL** sirve toda la app:

- Proxy Host → **Forward Hostname:** `inatrace-fe` · **Port:** `80` · scheme `http` → `https://<subdominio>`.
- (Opcional) Un segundo Proxy Host a `inatrace-be:8080` si querés exponer Swagger aparte.
- Requiere que el NPM comparta la red `npm` con estos contenedores.

---

## 5. Archivos creados/agregados (no venían en los repos)

| Archivo | Propósito |
|---------|-----------|
| `_run/docker-compose.yml` | Orquesta db + mail + backend + frontend; redes `default` + `npm`; puertos 8081/8082. |
| `backend/Dockerfile` | Build Maven (Java 25) **saltando tests**; imagen sin privilegios con `/app/documents` y `/app/file_storage`. |
| `backend/src/main/resources/application.properties` | Config local (BD `inatrace-db`, JWT, rutas, SMTP a MailHog). |
| `frontend/Dockerfile` | Build Angular en **Node 26** con el sabor (`FLAVOR`) + nginx sin privilegios (puerto 8080). |
| `frontend/nginx.conf` | nginx que sirve la SPA y **proxya `/api` → `inatrace-be:8080`**. |

Config clave del backend (`application.properties`):
- `INATrace.database.hostname = inatrace-db`, usuario/clave `inatrace/inatrace`.
- `spring.jpa.hibernate.ddl-auto = update` (Hibernate crea el esquema).
- `INATrace.mail.sendingEnabled = false` (MailHog captura).
- `INATrace.auth.jwtSigningKey = <clave generada>`.

Variables del backend en el compose:
- `SPRING_MAIL_HOST=inatrace-mail`, `SPRING_MAIL_PORT=1025` (crea el bean de correo).
- `SPRING_FLYWAY_LOCATIONS=classpath:com/abelium/inatrace/db/migrations,classpath:/db/migrations`.

Variables del frontend en el compose (inyección runtime en `env.js`):
- `RELATIVE_FILE_UPLOAD_URL=/api/common/document`, `.../image`, `QR_CODE_BASE_PATH=q-cd`,
  `TOKEN_FOR_PUBLIC_LOG_ROUTE=token` (= `INATrace.requestLog.token`), etc.

---

## 6. 🐞 Arreglos necesarios para instalación limpia (bugs del repo upstream)

Sobre una base de datos **nueva**, el arranque fallaba por tres motivos. Candidatos a **contribuir
upstream / a la instancia de AGEXPORT**.

### (A) Falta el bean de correo
`MailEngine` exige `JavaMailSenderImpl`, que Spring solo crea si hay `spring.mail.host`.
**Fix:** MailHog + `SPRING_MAIL_HOST/PORT` en el compose (envío real deshabilitado).

### (B) Migraciones SQL 2023 incompatibles con el esquema actual
Los 20 parches `db/migrations/V2023_*` hacen `DROP COLUMN`/`DROP TABLE` de campos (ingredients,
nutritionalValue, howToUse, …) que **las entidades actuales ya no tienen**. Como Hibernate crea el
esquema actual, esos `DROP` fallan (*"Can't DROP 'ingredients'"*) y bloquean el arranque.
**Fix:** neutralizados los 20 SQL (contenido → `SELECT 1;`), conservando la versión para el historial de
Flyway. Ninguno creaba tablas ni insertaba datos (verificado), así que es seguro.

### (C) `JpaMigrationResolver` no resuelve las migraciones Java (no siembra datos base)
En `backend/.../components/flyway/JpaMigrationResolver.java`, el `Scanner` se construye con
`new FluentConfiguration(classLoader)` — que trae las **ubicaciones por defecto de Flyway** e **ignora la
`location` real** del bucle. Nunca encuentra las clases `JpaMigration` → los prefills (países, tipos, etc.)
no corren.
**Fix (1 línea):**
```java
new FluentConfiguration(classLoader).encoding(StandardCharsets.UTF_8).locations(location.getDescriptor())
```
más usar la ubicación en forma resoluble (`classpath:com/abelium/inatrace/db/migrations`).

> Resultado tras (B)+(C): Flyway aplica **41 migraciones** (21 Java + 20 SQL) y siembra los datos base.

---

## 7. Verificación rápida

```bash
# Backend arriba y API
curl -s -o /dev/null -w "%{http_code}\n" http://localhost:8081/swagger-ui/index.html   # 200
curl -s http://localhost:8081/v3/api-docs | grep -o '"/api/[^"]*"' | sort -u | wc -l    # 179

# Datos base sembrados
docker exec inatrace-db mysql -uinatrace -pinatrace inatrace -N -e "SELECT COUNT(*) FROM Country;"  # 249

# Frontend sirve la SPA y proxya /api
curl -s -o /dev/null -w "%{http_code}\n" http://localhost:8082/                 # 200 (SPA)
curl -s -o /dev/null -w "%{http_code}\n" http://localhost:8082/api/user/profile # 401 (llega al backend)

# Alcance por la red npm (para NPM)
docker run --rm --network npm curlimages/curl -s -o /dev/null -w "%{http_code}\n" http://inatrace-fe:80/   # 200

# Consumo
docker stats --no-stream inatrace-be inatrace-db inatrace-mail inatrace-fe
```

---

## 8. Pendientes / notas

- **Usuario/login:** la BD tiene datos base pero **no hay usuario aún**. Opciones: registrarse desde la app
  (el correo de confirmación cae en MailHog) o sembrar un admin en la BD.
- **APP_BASE_URL** quedó vacío; fijarlo al subdominio de NPM mejora links públicos/QR.
- **Google Maps / MapBox:** sin API keys (mapas no cargan hasta configurarlas).
- **Frontend:** actualizado a Angular 22 / Node 26 con la 3.0.0-rc.2 del original (noviembre de 2026).
  (ver `RESUMEN-FASE1-comprension.md`). No modernizar dentro de los 48 días sin priorización de GIZ.
- **MySQL:** se usa `8.4` (el README pide 8.4.6; el `ci/docker-compose.yml` del repo usa 8.0.26 — alinear).
- **Blockchain** (Hyperledger Fabric) y **app móvil** (Expo): no levantados aún (opcionales / fase posterior).
- **Sin push** a ningún repo: los cambios están en el clon local, a la espera del repo destino que dé GIZ.
```
