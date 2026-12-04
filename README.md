<div align="center">

# 🌱 INATrace · adaptación DAP

**Trazabilidad agrícola de la finca al mercado, lista para el EUDR.**
Adaptación de la plataforma INATrace para el proyecto *daBio TraDe* de la GIZ en Guatemala.
Café, cacao y las cadenas de valor que hagan falta.

[![Build](https://github.com/dapdevs/inatrace-enhanced/actions/workflows/build.yml/badge.svg)](https://github.com/dapdevs/inatrace-enhanced/actions/workflows/build.yml)
[![Licencia](https://img.shields.io/badge/licencia-MPL--2.0-brightgreen)](LICENSE)
[![Java](https://img.shields.io/badge/Java-17-orange?logo=openjdk&logoColor=white)](backend/pom.xml)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3.3-6DB33F?logo=springboot&logoColor=white)](backend/pom.xml)
[![Angular](https://img.shields.io/badge/Angular-10-DD0031?logo=angular&logoColor=white)](frontend/package.json)
[![MySQL](https://img.shields.io/badge/MySQL-8.4-4479A1?logo=mysql&logoColor=white)](deploy/base/docker-compose.yml)
[![GHCR](https://img.shields.io/badge/imágenes-GHCR-2496ED?logo=docker&logoColor=white)](https://github.com/orgs/dapdevs/packages)

</div>

---

## 📊 Estado del desarrollo

> Actualizado al **09.09.2026**. Detalle de cada cambio en
> [`docs/RESUMEN-CAMBIOS.md`](docs/RESUMEN-CAMBIOS.md).

**11 de los 19 requerimientos de INATrace están implementados.** Los ocho restantes no están
frenados por desarrollo: cada uno espera algo de la institución.

| Bloque | Requerimientos | Estado |
|--------|----------------|--------|
| **Geoespacial** | Catálogo de capas, mapa multi-fuente, administración, adaptador ArcGIS, importación de parcelas | ✅ Completo y verificado sobre el mapa |
| **Trazabilidad** | Lotes ↔ parcelas de origen · Conversiones y rendimientos | ✅ Completo |
| | Mejoras al registro de productores | ⏸ Falta definir qué mejorar |
| **Comercial** | Sellos y certificaciones · Productos de marca propia | ✅ Completo |
| **Administración** | Pantallas para capas, sellos y factores de conversión | ✅ Completo |
| | Perfil del productor en el sistema externo | ⏸ Falta documentación de su API |
| **Línea gráfica** | Mecanismo de marca por institución | ✅ Construido |
| | Colores, logotipos y disclaimers | ⏸ Falta el manual de marca y los textos |

### Lo que hace falta para seguir

| Insumo | Qué destraba |
|--------|--------------|
| Priorización de los requerimientos | Ordena lo que queda |
| Definición de alcance sobre el sistema externo de comercialización | Seis requerimientos apuntan a otro sistema, no a INATrace |
| Credenciales del GIS institucional | Encender el adaptador, que ya funciona contra un servicio público |
| Documentación de la API del sistema de productores | El adaptador está construido y apagado |
| Manual de marca y textos legales | El mecanismo está; faltan los valores |
| Factores de conversión y rendimiento | El motor está; falta llenar el catálogo |

> 💡 **El patrón de todo lo construido es el mismo:** lo que falta es *contenido*, no
> *mecanismo*. Capas, factores y sellos son catálogos que la institución llena sin tocar código
> ni desplegar; las integraciones están detrás de una interfaz y se encienden con una variable
> de entorno.

Por el camino se corrigieron **defectos de la plataforma** que afectan a cualquier instalación,
no solo a esta: una instalación limpia que no arrancaba, una clave de firma escrita en el código,
y una asunción repetida —que todo productor tiene dirección registrada— que rompía listas,
formularios y el guardado por API. Están documentados en
[`docs/HALLAZGOS-tecnicos.md`](docs/HALLAZGOS-tecnicos.md), y en
[`upstream/`](upstream/) hay dos parches ya preparados y verificados contra los repositorios
del proyecto original, listos para proponérselos.

---

## ¿Qué es esto?

INATrace registra el recorrido de un producto agrícola desde la **parcela georreferenciada** del
productor hasta el **lote de exportación**, generando la evidencia que exige el reglamento europeo
de deforestación (**EUDR**). Este repositorio contiene la adaptación para tres instituciones
guatemaltecas — **ANACAFÉ**, **AGEXPORT** y **FEDECOVERA** — más el despliegue reproducible de
cada instancia.

### 🌾 No es solo café

INATrace es **multi-cultivo por diseño**. Un cultivo no es código: es un **tipo de producto** con
su **cadena de valor**, sus semi-productos, sus unidades y sus pasos de proceso — todo configurable
desde la propia aplicación.

| | |
|---|---|
| ☕ **Café** | Cereza → pergamino → oro. Es la cadena que estamos modelando primero. |
| 🍫 **Cacao** | Baba → fermentado → seco. Se agrega como otra cadena de valor. |
| 🌴 **Palma, caña, otros** | El programa daBio TraDe cubre cuatro cadenas; el modelo no las limita. |

Agregar cacao **no requiere otra instancia, ni otra rama, ni tocar el código**: se define una
cadena de valor nueva. Por eso el objetivo de *«que sirva más allá del café»* ya está cubierto por
la arquitectura, no es un desarrollo pendiente.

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

**C · Demo interna con todo incluido** *(base de datos, correo simulado y mock de AgStack)*

```bash
docker compose -f deploy/base/docker-compose.yml \
               -f deploy/base/docker-compose.local-db.yml \
               -f deploy/dev/docker-compose.yml \
               --env-file deploy/dev/.env up -d
```

Es el entorno donde probamos los cambios antes de publicarlos. Detalle en
[`deploy/dev/README.md`](deploy/dev/README.md).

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
| `ghcr.io/dapdevs/inatrace-frontend` | `-anacafe` · `-agexport` | Los colores del tema son variables SCSS que **se compilan**, así que la marca se aplica en *build*. |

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

## 🧱 Un backend, varias instituciones

> **Para quien vaya a programar acá: este es el patrón que hay que seguir.**

Hay **una sola imagen de backend** para todas las instituciones. Cuando una necesita algo que las
demás no —integrarse con Coffee Search, con ArcGIS, con lo que venga—, **no se abre una rama ni un
repositorio**: el código viaja apagado en la misma imagen y la instancia que lo necesita lo enciende.

### Las tres herramientas, en orden de preferencia

**1 · Configuración antes que código.** Si algo se puede resolver con datos, no se programa.
Unidades, factores de conversión, sellos, capas de mapas: todo eso son **catálogos**, y la
institución los gestiona sin depender de un desarrollador.

**2 · Un puerto con varias implementaciones.** El núcleo depende de una interfaz, nunca de una
integración concreta:

```java
public interface ProducerLookup {                 // el núcleo solo conoce esto
    Optional<ApiExternalProducer> findByAffiliateCode(String code);
}
```

**3 · La implementación se elige por bandera**, y Spring ni siquiera crea el bean si está apagada:

```java
@Service
@ConditionalOnProperty(name = "INATrace.integrations.coffeeSearch.enabled", havingValue = "true")
public class CoffeeSearchProducerLookup implements ProducerLookup { … }
```

```bash
# solo en el .env de ANACAFÉ
INATRACE_INTEGRATIONS_COFFEESEARCH_ENABLED=true
INATRACE_INTEGRATIONS_COFFEESEARCH_BASE_URL=https://…
```

Para AGEXPORT esa clase existe en la imagen, pero **nunca se instancia**. No cuesta nada.

### Reglas de la casa

| ✅ Hacé | ❌ No hagas |
|---------|-------------|
| Poné cada integración en su propio paquete (`components/coffeesearch/`) | Salpicar `if (institucion == …)` por el núcleo |
| Migraciones **solo aditivas**: tablas nuevas, columnas *nullable* | Esquemas distintos por institución |
| Fallá **ruidosamente** al arrancar si una integración está encendida y mal configurada | Quedarte en silencio devolviendo vacío |
| Dejá siempre una implementación por defecto que no haga nada | Asumir que la integración siempre está activa |

> ⚠️ **Las migraciones son el punto delicado.** Corren en **todas** las instancias, así que una
> tabla que pida ANACAFÉ también se crea en AGEXPORT. Mientras sean aditivas, es inofensivo —una
> tabla sin usar no molesta a nadie—. Esquemas divergentes, en cambio, son prácticamente
> irreversibles.

### El molde ya está puesto

```
components/integrations/     ProducerLookup        (puerto) · NoopProducerLookup        (por defecto)
                             PlotGeometryProvider  (puerto) · NoopPlotGeometryProvider  (por defecto)
components/coffeesearch/     CoffeeSearchProducerLookup     (bajo bandera)
components/arcgis/           ArcGisPlotGeometryProvider     (bajo bandera)
```

Dos puertos, mismo molde. Cada uno con su prueba de cableado en CI —`ProducerLookupWiringTest`
y `PlotGeometryProviderWiringTest`— verificando que:

1. sin banderas, el núcleo arranca con la implementación por defecto;
2. con la bandera encendida, queda **solo** la integración, sin duplicados;
3. encendida pero sin configurar, **falla al arrancar** en vez de callar.

*Ese tercer caso es deliberado: es el error que documentamos como hallazgo **H6** en la integración
de AgStack, donde una excepción silenciada hacía que el GeoID no se generara y nadie se enterara.*

#### Geometrías desde el GIS institucional 🛰️

```bash
# solo en el .env de la institución que tenga ArcGIS
INATRACE_INTEGRATIONS_ARCGIS_ENABLED=true
INATRACE_INTEGRATIONS_ARCGIS_BASE_URL=https://gis.institucion.org/server/rest/services/Parcelas/FeatureServer
INATRACE_INTEGRATIONS_ARCGIS_PRODUCER_CODE_FIELD=CODIGO_PRODUCTOR
```

> 🪤 **Tres trampas de ArcGIS**, comprobadas contra un servicio real y ya resueltas en el adaptador:
>
> 1. **Los errores llegan con HTTP 200**, dentro de un objeto `error` en el cuerpo. Mirar solo
>    el código de estado convierte un fallo de configuración en «este productor no tiene
>    parcelas» — la peor forma de fallar.
> 2. **Los vértices vienen como `[longitud, latitud]`**, en ese orden.
> 3. **La geometría puede traer varios anillos**: el primero es el contorno y los siguientes
>    son agujeros. Se conserva el primero, porque la parcela de INATrace es un contorno único.

Hay además una prueba **contra un ArcGIS real**, apagada en CI porque depende de la red.
Corrala al tocar el adaptador:

```bash
mvn test -Dtest=ArcGisLiveQueryTest -Darcgis.live=true
```

### Catálogo de capas de mapa 🗺️

La regla 1 —*configuración antes que código*— tiene su primer caso construido: las capas
geoespaciales son **datos**, no desarrollo.

```
db/entities/codebook/MapLayer            entidad del catálogo
components/codebook/maplayer/            CRUD siguiendo el patrón de los demás catálogos
types/MapLayerType                       WMS · ARCGIS_REST · GEOJSON · XYZ
```

| Ruta | Para qué |
|------|----------|
| `GET /api/chain/map-layer/list` | Listado paginado, para la pantalla de administración |
| `GET /api/chain/map-layer/active` | Solo las capas encendidas, en orden. **Es la que consume el mapa** |
| `PUT /api/chain/map-layer` | Alta y edición — `SYSTEM_ADMIN` o `REGIONAL_ADMIN` |
| `DELETE /api/chain/map-layer/{id}` | Baja — solo `SYSTEM_ADMIN` |

> 💡 **Por qué el rol regional también edita.** A diferencia de los otros catálogos, acá el
> `REGIONAL_ADMIN` sí puede crear y editar. Es el requerimiento D4 de ANACAFÉ: que la institución
> incorpore fuentes nuevas *sin intervención del desarrollador*. El borrado sigue restringido,
> para que nadie elimine por error una capa que otros están usando.

El servicio rechaza al guardar lo que el mapa no podría dibujar —un WMS sin nombre de capa, una
plantilla XYZ sin `{z}`, una opacidad fuera de rango, un código repetido—, respaldado por
`MapLayerValidationTest`. Si ANACAFÉ va a cargar sus propias fuentes, el error tiene que salir
en el formulario y no como un mapa en blanco.

La migración de siembra deja un ejemplo funcional de cada protocolo (OpenStreetMap, imágenes
satelitales de Esri y un WMS de la NASA). Son **ejemplos del mecanismo, no recomendaciones de
fuentes**: ANACAFÉ los reemplaza por sus capas de deforestación desde la pantalla de administración.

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
   Para entregar las dos interfaces sin dar acceso al repositorio, `deploy/generar-coolify.sh <institución>`
   arma un único archivo. Ejemplo completo: [`deploy/fedecovera/`](deploy/fedecovera/README.md).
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
frontend/          SPA · Angular 22 · nginx
  branding/        personalización por sabor (anacafe · agexport · fedecovera)
deploy/
  base/            stack de aplicación (sin estado) + overlay opcional de MySQL local
  anacafe/         overlay + .env.example + branding
  agexport/        overlay + .env.example + branding
  fedecovera/      overlay + .env.example + coolify.yml + guía de instalación
docs/              hallazgos técnicos, puesta en marcha y notas
```

---

## 🛠️ Stack

| Componente | Tecnología |
|-----------|-----------|
| Backend | Java 25 · Spring Boot 4.1 · Flyway · MySQL 8.4 (PostgreSQL opcional en instalaciones nuevas) |
| Frontend | Angular 22 · Node 26 · TypeScript 6 · SCSS · nginx (sin privilegios, puerto 8080) |
| Móvil *(upstream)* | React Native 0.79 · Expo 53 |
| Geoespacial | AgStack Asset Registry (GeoID) · MapBox |
| Entrega | Docker · GitHub Actions · GHCR |

> ℹ️ El backend y el frontend están al día con la rama principal del proyecto original (AgStack) al
> **08.12.2026**, que incluye la versión **3.0.0-rc.3**: Java 25 / Spring Boot 4.1 y Angular 22 / Node 26.

---

## 📄 Licencia y procedencia

INATrace es software libre bajo **MPL-2.0**. Este repositorio adapta los repos de
[agstack](https://github.com/agstack), conservando licencia y avisos de atribución.

👉 [`NOTICE.md`](NOTICE.md) detalla el origen upstream, **cada cambio aplicado** y las condiciones
de propiedad intelectual del contrato con la GIZ.

<div align="center"><sub>Proyecto daBio TraDe · G-011317-007 · GIZ</sub></div>
