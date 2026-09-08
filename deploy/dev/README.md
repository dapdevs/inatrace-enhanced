# Entorno de desarrollo / demo interna

Levanta INATrace completo en una sola máquina: base de datos, correo simulado y un
simulador de AgStack. **No usar en producción** — las credenciales son de juguete y la
base de datos vive dentro del propio stack.

## Construir las imágenes

El stack base tira de GHCR. Para probar cambios que todavía no están publicados,
construilas localmente con las etiquetas que espera el `.env`:

```bash
docker build -t inatrace-backend:dev  backend/
docker build -t inatrace-frontend:dev frontend/
```

Para probar un sabor concreto:

```bash
docker build --build-arg FLAVOR=anacafe -t inatrace-frontend:dev frontend/
```

## Levantar

```bash
cp deploy/dev/.env.example deploy/dev/.env
sed -i "s|^JWT_SIGNING_KEY=|JWT_SIGNING_KEY=$(openssl rand -hex 32)|" deploy/dev/.env

docker compose -f deploy/base/docker-compose.yml \
               -f deploy/base/docker-compose.local-db.yml \
               -f deploy/dev/docker-compose.yml \
               --env-file deploy/dev/.env up -d
```

| Servicio | Dónde |
|----------|-------|
| Aplicación | http://localhost:8082 |
| API | http://localhost:8081/api |
| Especificación OpenAPI | http://localhost:8081/v3/api-docs |
| Bandeja de correo | contenedor `inatrace-mail`, puerto 8025 |

## Restaurar datos de demostración

```bash
docker exec -i inatrace-db mysql -uroot -proot inatrace < respaldo.sql
```

Restaurá **antes** de levantar el backend: Flyway lee la tabla de versiones del respaldo y
aplica solo las migraciones que falten, en vez de sembrar una base desde cero.

## Notas

- El overlay fija nombres de contenedor porque el túnel que publica la demo apunta a
  puertos de la máquina, no a nombres de servicio de Compose.
- La red `npm` es externa: creála con `docker network create npm` si no existe.
- El simulador de AgStack permite probar el registro de parcelas y la generación de GeoID
  sin credenciales reales. No sustituye una prueba contra el Asset Registry de verdad.
- Sin `MAPBOX_ACCESS_TOKEN` los mapas cargan, pero sin fondo cartográfico.
