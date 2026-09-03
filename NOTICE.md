# NOTICE — procedencia y cambios

Este repositorio contiene una **adaptación de INATrace**, plataforma de trazabilidad de código
abierto licenciada bajo **Mozilla Public License 2.0 (MPL-2.0)**.

## Origen (upstream)
| Componente | Repositorio original |
|-----------|----------------------|
| backend   | https://github.com/agstack/inatrace-backend |
| frontend  | https://github.com/agstack/inatrace-frontend |

Se conservan la licencia y los avisos de copyright originales. Los archivos modificados
permanecen bajo MPL-2.0, conforme al copyleft por archivo de esa licencia.

## Cambios aplicados por la consultoría
Realizados en el marco de la consultoría GIZ para el proyecto **daBio TraDe** (G-011317-007).

1. **`JpaMigrationResolver`** (backend) — el `Scanner` se construía con las ubicaciones por
   defecto de Flyway e ignoraba la `location` real del bucle, por lo que las migraciones Java
   (`JpaMigration`) nunca se resolvían y **no se sembraban los datos base** en una instalación
   limpia. Corregido añadiendo `.locations(location.getDescriptor())`.
2. **Migraciones SQL `V2023_*`** (backend) — 20 parches hacían `DROP` de columnas y tablas que
   las entidades actuales ya no declaran, lo que **bloqueaba todo arranque** sobre una base de
   datos nueva. Neutralizados conservando su número de versión.
3. **Externalización de secretos** (backend) — la clave de firma JWT, las credenciales de base
   de datos y las de AgStack estaban en `application.properties`; ahora se leen de variables de
   entorno.
4. **Dockerfiles y `nginx.conf`** — build reproducible en contenedores y proxy de `/api` hacia
   el backend desde el mismo origen.

El detalle técnico completo está en [`docs/HALLAZGOS-tecnicos.md`](docs/HALLAZGOS-tecnicos.md).

## Propiedad intelectual
Conforme al Acuerdo Especial del contrato, los derechos patrimoniales sobre las adaptaciones
desarrolladas corresponden a la **GIZ**. La base INATrace permanece bajo MPL-2.0.
