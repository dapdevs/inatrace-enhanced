<div align="center">

# 🌱 INATrace · adaptación DAP

**Trazabilidad agrícola de la finca al mercado, lista para el EUDR.**
Adaptación de la plataforma INATrace para el proyecto *daBio TraDe* de la GIZ en Guatemala.
Café, cacao y las cadenas de valor que hagan falta.

[![Build](https://github.com/dapdevs/inatrace-enhanced/actions/workflows/build.yml/badge.svg)](https://github.com/dapdevs/inatrace-enhanced/actions/workflows/build.yml)
[![Licencia](https://img.shields.io/badge/licencia-MPL--2.0-brightgreen)](LICENSE)
[![Java](https://img.shields.io/badge/Java-25-orange?logo=openjdk&logoColor=white)](backend/pom.xml)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1-6DB33F?logo=springboot&logoColor=white)](backend/pom.xml)
[![Angular](https://img.shields.io/badge/Angular-22-DD0031?logo=angular&logoColor=white)](frontend/package.json)
[![MySQL](https://img.shields.io/badge/MySQL-8.4-4479A1?logo=mysql&logoColor=white)](deploy/base/docker-compose.local-db.yml)
[![GHCR](https://img.shields.io/badge/imágenes-GHCR-2496ED?logo=docker&logoColor=white)](https://github.com/orgs/dapdevs/packages)

</div>

---

## 📊 Estado

> Actualizado al **16.12.2026**. Detalle de cada cambio en
> [`docs/RESUMEN-CAMBIOS.md`](docs/RESUMEN-CAMBIOS.md) y en
> [`docs/HALLAZGOS-tecnicos.md`](docs/HALLAZGOS-tecnicos.md).

| | Estado |
|---|---|
| **Proyecto original** | ✅ Al día con la versión final **3.0.0** de AgStack (14.12.2026) |
| **Geoespacial** | ✅ Catálogo de capas (WMS, ArcGIS REST, GeoJSON, XYZ), mapa multi-fuente, adaptador ArcGIS e importación de parcelas desde el GIS institucional |
| **Trazabilidad** | ✅ Lotes ↔ parcelas de origen · conversiones y rendimientos · sellos y certificaciones · productos de marca propia |
| **Productores desde Coffee Search** | ✅ Integración construida y probada contra un simulador: trae un productor con sus parcelas por su código de afiliado. Se enciende cuando ANACAFÉ publique su API |
| **Interfaz nueva** | ✅ [INATrace v2](https://github.com/reiterstahl/inatrace-v2) convive con la clásica en la misma instancia; cada institución elige cuándo pasarse |
| **Instancias** | 🚧 FEDECOVERA en instalación (Coolify, llave en mano) · ANACAFÉ y AGEXPORT con su sabor y su despliegue listos |
| **Calidad** | ✅ 976 pruebas de backend y 266 de frontend en CI; 41 hallazgos técnicos documentados |

### Lo que depende de las instituciones

| Insumo | Qué destraba |
|--------|--------------|
| API de Coffee Search (la construye ANACAFÉ) | Encender la integración, que ya está construida y apagada |
| Credenciales del GIS institucional | Encender el adaptador, que ya funciona contra un servicio público |
| Logotipos, colores y textos legales | El mecanismo de marca por institución está; faltan los valores |
| Factores de conversión y rendimiento | El motor está; falta llenar el catálogo |

> 💡 **El patrón de todo lo construido es el mismo:** lo que falta es *contenido*, no
> *mecanismo*. Capas, factores y sellos son catálogos que la institución llena sin tocar código
> ni desplegar; las integraciones están detrás de una interfaz y se encienden con una variable
> de entorno.

### Aportes al proyecto original

Los defectos de la plataforma que afectan a cualquier instalación, no solo a esta, se corrigieron
**en el original**:

- **16 pull requests integrados** en AgStack: 15 en el backend y 1 en el frontend, entre el
  02.11 y el 01.12.2026. Ninguno quedó abierto.
- **5 reportes de seguridad** enviados en privado, como pide su `SECURITY.md`. Los cinco ya están
  corregidos en el original.
- La documentación de **roles y permisos** del original (#169) salió de este trabajo.

El detalle de cada hallazgo, con su estado, está en
[`docs/HALLAZGOS-tecnicos.md`](docs/HALLAZGOS-tecnicos.md). En [`upstream/`](upstream/) quedan los
textos y parches de las correcciones que se propusieron.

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
cadena de valor nueva.

> 🔑 **La idea que sostiene todo:** *un solo código, varios sabores.*
> Las diferencias entre instituciones se resuelven con **configuración**, no con copias del código.
> Así cada corrección se hace **una vez** y beneficia a todas.

---

## 🖥️ Dos interfaces en la misma instancia

Cada instancia puede servir **la interfaz clásica** (Angular, la del proyecto original con las
adaptaciones de este repositorio) y **la interfaz nueva**
([INATrace v2](https://github.com/reiterstahl/inatrace-v2)), sobre el mismo backend y los mismos
datos:

| Ruta | Interfaz |
|------|----------|
| `/` | Clásica |
| `/v2/` | Nueva |
| `/api/` | Backend, compartido |

La misma imagen de la v2 hace de **proxy de convivencia**. Con variables se decide qué interfaz
abre los códigos QR (`QR_A_V2`), a cuál apuntan los enlaces de los correos (`RUTA_CORREOS`) y si
la clásica sigue publicada (`ANGULAR`). Así una institución puede probar la nueva sin dejar la
clásica y retirarla cuando quiera, sin reinstalar.

---

## 🚀 Arranque rápido

La aplicación es **sin estado**: la base de datos es **externa por defecto**. Hay tres caminos.

**A · Producción con base gestionada** *(recomendado: respaldos automáticos y ciclo de vida propio)*

```bash
cd deploy/anacafe                     # o agexport, o fedecovera
cp .env.example .env                  # completar secretos y DB_HOST
docker compose -f ../base/docker-compose.yml \
               -f docker-compose.yml --env-file .env up -d
```

Para entregar **las dos interfaces** en el mismo dominio (la anterior en `/`, la nueva en `/v2/`), sumar
`-f ../base/docker-compose.v2.yml` antes del archivo de la institución. ANACAFÉ y FEDECOVERA van así.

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
openssl rand -hex 16       # PUBLIC_LOG_TOKEN
```

La aplicación queda en `http://<host>:${PUBLIC_PORT}`. La interfaz hace proxy de `/api` al
backend **en el mismo origen**, así que basta publicar **un dominio por instancia** detrás de un
reverse proxy con TLS.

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
      IF["inatrace-frontend<br/><b>-anacafe · -agexport · -fedecovera</b>"]
      IV["inatrace-v2<br/><b>interfaz nueva + proxy</b>"]
    end
    subgraph I["Instancia (una por institución)"]
      P["proxy"] --> C["clásica /"]
      P --> V["v2 /v2/"]
      P --> B["backend /api"]
      B --> D[("MySQL")]
    end
    BE --> IB
    FE --> IF
    IB -.pull.-> B
    IF -.pull.-> C
    IV -.pull.-> P
    IV -.pull.-> V
```

Cada instancia tiene **su propia base de datos, su dominio y sus secretos**. Nada de una
institución vive dentro de la imagen de otra.

---

## 📦 Imágenes publicadas

| Imagen | Sabores | Por qué |
|--------|---------|---------|
| `ghcr.io/dapdevs/inatrace-backend` | **una sola** | Toda su configuración (BD, JWT, SMTP, integraciones) entra por **variables de entorno en runtime**. No hay nada que diferenciar por institución. |
| `ghcr.io/dapdevs/inatrace-frontend` | `-anacafe` · `-agexport` · `-fedecovera` | Los colores del tema son variables SCSS que **se compilan**, así que la marca se aplica en *build*. |
| `ghcr.io/reiterstahl/inatrace-v2` | una sola | Interfaz nueva y proxy de convivencia; la marca entra por variables (`MARCA_*`). |

Cada `push` a `main` publica, para backend y frontend:

```
ghcr.io/dapdevs/inatrace-backend:sha-<commit>            ← inmutable: la que se fija en producción
ghcr.io/dapdevs/inatrace-frontend:sha-<commit>-fedecovera
ghcr.io/dapdevs/inatrace-backend:latest                  ← se mueve con cada push
```

Una etiqueta `v1.2.3` en el repositorio publica además `:1.2.3` (y `:1.2.3-<sabor>`).

> ⚠️ En producción **fijá una versión inmutable** (la etiqueta por SHA o por versión). Nunca
> `:latest`: se mueve bajo tus pies y rompe la reproducibilidad.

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
`GOOGLE_MAPS_API_KEY` y las rutas de subida de archivos. La interfaz nueva toma su marca de
`MARCA_NOMBRE`, `MARCA_LOGO` y `MARCA_LOGO_OSCURO`.

---

## ⚙️ Configuración

Ningún secreto vive en el código: todo entra por variables de entorno. La lista completa, con
comentarios, está en el `.env.example` de cada institución
([ejemplo de FEDECOVERA](deploy/fedecovera/.env.example)).

| Variable | ¿Obligatoria? | Descripción |
|----------|:---:|-------------|
| `JWT_SIGNING_KEY` | ✅ | Clave de firma de los tokens de sesión (32 bytes o más) |
| `DB_PASSWORD` | ✅ | Contraseña de la base de datos |
| `DB_HOST` · `DB_PORT` | — | Host de la base. Por defecto `db:3306` (el servicio del overlay local) |
| `DB_NAME` · `DB_USERNAME` | — | Por defecto `inatrace` |
| `DB_ROOT_PASSWORD` | solo local | Únicamente con el overlay `local-db`, que crea la instancia |
| `DB_PARAMS` | — | Parámetros extra de conexión JDBC, p. ej. `?useSSL=true` |
| `APP_BASE_URL` | ✅ | Dominio público; arma los enlaces de los correos y de los QR |
| `MAIL_ENABLED` · `MAIL_FROM` · `MAIL_ADMIN` | recomendada | Encender el envío, remitente y quién recibe el aviso de cada registro |
| `SMTP_HOST` · `SMTP_PORT` · `SMTP_USERNAME` · `SMTP_PASSWORD` · `SMTP_AUTH` · `SMTP_STARTTLS` | recomendada | Correo saliente |
| `MAPBOX_ACCESS_TOKEN` | recomendada | Sin token, los mapas de la interfaz clásica se ven en blanco |
| `AGSTACK_URL` · `AGSTACK_USER` · `AGSTACK_PASSWORD` | opcional | Asset Registry: GeoID para EUDR |
| `COFFEESEARCH_ENABLED` · `COFFEESEARCH_BASE_URL` · `COFFEESEARCH_API_KEY` | opcional | Productores y lotes desde Coffee Search |
| `ARCGIS_ENABLED` · `ARCGIS_BASE_URL` · `ARCGIS_LAYER_ID` · `ARCGIS_*_FIELD` | opcional | Parcelas desde el GIS institucional |
| `V2_IMAGE` · `ANGULAR` · `QR_A_V2` · `RUTA_CORREOS` | — | Convivencia de las dos interfaces |
| `PUBLIC_PORT` | — | Puerto publicado (por defecto `8080`) |

El stack **se niega a arrancar** si falta `JWT_SIGNING_KEY` o `DB_PASSWORD`. Es a propósito: no
existen valores por defecto inseguros.

> 📮 **Correo en DigitalOcean y otras nubes.** Muchos proveedores bloquean la salida a los puertos
> 25, 465 y 587. Usá un proveedor que acepte un puerto alternativo: Resend en `2587` con
> STARTTLS o Mailgun en `2525`.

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
COFFEESEARCH_ENABLED=true
COFFEESEARCH_BASE_URL=https://…
COFFEESEARCH_API_KEY=…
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
                             LotLookup             (puerto) · NoopLotLookup             (por defecto)
                             PlotGeometryProvider  (puerto) · NoopPlotGeometryProvider  (por defecto)
components/coffeesearch/     CoffeeSearchClient · CoffeeSearchProducerLookup · CoffeeSearchLotLookup  (bajo bandera)
components/arcgis/           ArcGisPlotGeometryProvider     (bajo bandera)
components/producerlookup/   consulta desde la interfaz: /api/chain/producer-lookup
components/lotlookup/        lotes disponibles y control de cantidad: /api/chain/lot-lookup
```

Tres puertos, mismo molde, con su prueba de cableado en CI —`ProducerLookupWiringTest`
y `PlotGeometryProviderWiringTest`— verificando que:

1. sin banderas, el núcleo arranca con la implementación por defecto;
2. con la bandera encendida, queda **solo** la integración, sin duplicados;
3. encendida pero sin configurar, **falla al arrancar** en vez de callar.

*Ese tercer caso es deliberado: es el error que documentamos como hallazgo **H6** en la integración
de AgStack, donde una excepción silenciada hacía que el GeoID no se generara y nadie se enterara.*

#### Coffee Search: productores y lotes ☕

Sigue la **propuesta de APIs v0.2** (19.12.2026), que ANACAFÉ todavía no confirmó. Es **solo lectura**: INATrace
nunca escribe en Coffee Search. Si su servicio usa otras rutas, nombres o autenticación, el cambio queda dentro
de `components/coffeesearch/`.

**La llave es el código de la unidad productiva**, el mismo en Coffee Search, en el GIS y en INATrace, donde se
guarda como «ID en la empresa» del productor. No existe un código de afiliado único.

| En la interfaz | Ruta | Qué hace |
|---|---|---|
| Alta de un productor | `GET /api/chain/producer-lookup` | Trae al titular de la unidad, su ubicación, las certificaciones que declara y, del GIS, sus parcelas. Si ya está registrado, avisa en lugar de duplicarlo |
| Entrega nueva | `GET /api/chain/lot-lookup` | Lista los lotes disponibles del productor con lo que queda de cada uno. Elegir uno completa la entrega |

**Un lote no se puede usar de más.** Varias entregas pueden tomar partes de un mismo lote, de cualquier empresa de la
instalación. Al guardar, el backend bloquea la fila del lote (`ExternalLot`), suma en kilos lo que ya tomaron las
demás y rechaza la que se pasa, con un margen de 0,5 % por el redondeo entre unidades. `ExternalLotDeliveryTest` lo
comprueba con cuatro entregas a la vez. Para poder comparar, la unidad de medida del semiproducto tiene que tener peso.

El lote queda en la entrega como `externalLotCode`. Una interfaz que no conoce el campo no lo borra: solo un texto
vacío lo quita.

#### Geometrías desde el GIS institucional 🛰️

```bash
# solo en el .env de la institución que tenga ArcGIS
ARCGIS_ENABLED=true
ARCGIS_BASE_URL=https://gis.institucion.org/server/rest/services/Parcelas/FeatureServer
ARCGIS_PRODUCER_CODE_FIELD=CODIGO_UNIDAD   # con el mismo valor que usa Coffee Search
ARCGIS_PLOT_ID_FIELD=CODIGO_PARCELA    # estable entre versiones de la capa; si falta, OBJECTID
ARCGIS_PLOT_AREA_FIELD=AREA_HA         # opcional, en hectáreas
```

> 🪤 **Tres trampas de ArcGIS**, comprobadas contra un servicio real y ya resueltas en el adaptador:
>
> 1. **Los errores llegan con HTTP 200**, dentro de un objeto `error` en el cuerpo. Mirar solo
>    el código de estado convierte un fallo de configuración en «este productor no tiene
>    parcelas» — la peor forma de fallar.
> 2. **Los vértices vienen como `[longitud, latitud]`**, en ese orden.
> 3. **La geometría puede traer varios anillos**, mezclando agujeros y terrenos separados. La
>    parcela de INATrace es un contorno único, así que sale **una parcela por terreno** (`UP-1`,
>    `UP-1#2`…) y los agujeros se descartan. Lo mismo si la capa trae varios registros con un
>    mismo código. También se aceptan puntos.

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
`MapLayerValidationTest`. Si la institución va a cargar sus propias fuentes, el error tiene que
salir en el formulario y no como un mapa en blanco.

La migración de siembra deja un ejemplo funcional de cada protocolo (OpenStreetMap, imágenes
satelitales de Esri y un WMS de la NASA). Son **ejemplos del mecanismo, no recomendaciones de
fuentes**: cada institución los reemplaza por sus capas desde la pantalla de administración. Para
deforestación sirven, por ejemplo, el mapa de bosque 2020 del JRC (WMS) y la pérdida de cobertura
de Global Forest Watch (XYZ).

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
| 1 | **Imágenes inmutables desde un registry** | Nunca compilar en el servidor de producción. Lo que se probó es exactamente lo que corre. Fijar la etiqueta por SHA o por versión, jamás `:latest`. | ✅ GHCR + etiquetas por SHA y versión |
| 2 | **Secretos por variables de entorno** | Ninguna credencial en el código ni en el repositorio. Rotables sin recompilar. | ✅ Todo por `.env`; el stack no arranca sin `JWT_SIGNING_KEY` ni `DB_PASSWORD` |
| 3 | **Volúmenes persistentes declarados** | Lo que no está declarado, se pierde en el primer redeploy. | ✅ `files` y `documents` |
| 4 | **Reverse proxy con TLS y un dominio por instancia** | Cifrado en tránsito y aislamiento entre instituciones. | ✅ Solo se expone el proxy, que reparte `/`, `/v2/` y `/api` |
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

**Una aplicación por institución**, con su base de datos como recurso aparte de Coolify. El
ejemplo completo, paso a paso, es el de FEDECOVERA: [`deploy/fedecovera/`](deploy/fedecovera/README.md).

| | Por institución |
|---|---|
| Backend | `inatrace-backend:sha-<commit>` ← *la misma imagen para todas* |
| Interfaz clásica | `inatrace-frontend:sha-<commit>-<sabor>` ← *distinta por sabor* |
| Interfaz nueva y proxy | `inatrace-v2:<versión>` |
| Base de datos | propia, como recurso MySQL 8.4 de Coolify |
| Dominio, variables y volúmenes | propios |

Pasos en Coolify:

1. **Base de datos como recurso de Coolify** (una por institución, nunca compartida), con sus
   **respaldos programados** hacia un almacenamiento S3 (por ejemplo, Cloudflare R2). Su nombre
   interno va en `DB_HOST`.
2. **Aplicación Docker Compose** desde este repositorio, con el archivo
   `deploy/<institución>/coolify.yml`. Lo genera `deploy/generar-coolify.sh <institución>` a
   partir de `deploy/base/` y el overlay de la institución, con las dos interfaces y el proxy.
   Activá *Connect To Predefined Network* para que la aplicación llegue a la base.
3. **Variables** de `deploy/<institución>/.env.example`, cargadas en el panel. Nunca subir el
   `.env` al repositorio.
4. **Dominio** en el servicio `proxy` (puerto 8080). Coolify emite el certificado.
5. **Versiones fijas** (`sha-…` o `1.2.3`), no `:latest`, para que un redeploy no cambie el
   código sin avisar.
6. **Persistencia:** conservar los volúmenes `files` y `documents` (archivos subidos). La base
   no vive en el stack: la respalda Coolify.

> 🔐 Si las imágenes de GHCR son privadas, agregá en Coolify una credencial de registry para
> `ghcr.io` con un token de **solo lectura** (`read:packages`) de una cuenta dedicada, nunca el de
> una persona.

---

## 🩹 Instalación limpia

Sobre una base de datos nueva, INATrace no arrancaba. Estos tres problemas ya están resueltos:

| # | Problema | Cómo quedó |
|:-:|----------|------------|
| 1 | Falta el bean `JavaMailSender` y el contexto no levanta | El despliegue siempre provee host SMTP, aunque el envío esté apagado |
| 2 | Migraciones SQL de 2023 hacen `DROP` de columnas que ya no existen y bloquean el arranque | Resuelto en el original; desde el 27.11.2026 se usan sus migraciones |
| 3 | `JpaMigrationResolver` ignora la *location* real y **no siembra los datos base** | Corregido con `.locations(location.getDescriptor())` |

✅ **Verificación:** la prueba `FreshInstallMigrationTest` instala sobre una base vacía en cada
corrida de CI, compara el esquema con una instantánea revisada
([`backend/docs/db/schema-snapshot.json`](backend/docs/db/schema-snapshot.json)) y comprueba los
datos base sembrados.

El análisis completo está en [`docs/HALLAZGOS-tecnicos.md`](docs/HALLAZGOS-tecnicos.md).

---

## 🗂️ Estructura

```
backend/           API REST · Java 25 · Spring Boot 4.1
frontend/          interfaz clásica · Angular 22 · nginx
  branding/        personalización por sabor (anacafe · agexport · fedecovera)
deploy/
  base/            stack de aplicación (sin estado), interfaz nueva y proxy, overlay opcional de MySQL
  anacafe/         overlay + .env.example + branding
  agexport/        overlay + .env.example + branding
  fedecovera/      overlay + .env.example + coolify.yml + guía de instalación
  dev/             demo interna: MySQL, correo simulado y mocks
docs/              hallazgos técnicos, puesta en marcha y resumen de cambios
upstream/          textos y parches de las correcciones propuestas al original
```

---

## 🛠️ Stack

| Componente | Tecnología |
|-----------|-----------|
| Backend | Java 25 · Spring Boot 4.1 · Flyway · MySQL 8.4 (PostgreSQL opcional en instalaciones nuevas) |
| Interfaz clásica | Angular 22 · Node 26 · TypeScript · SCSS · nginx (sin privilegios, puerto 8080) |
| Interfaz nueva | [INATrace v2](https://github.com/reiterstahl/inatrace-v2) · React · nginx |
| Móvil *(original)* | React Native 0.79 · Expo 53 |
| Geoespacial | AgStack Asset Registry (GeoID) · MapBox · MapLibre · ArcGIS REST · WMS · XYZ |
| Entrega | Docker · GitHub Actions · GHCR |

> ℹ️ El backend y el frontend están al día con la versión final **3.0.0** del proyecto original
> (AgStack), publicada el 14.12.2026.

---

## 📄 Licencia y procedencia

INATrace es software libre bajo **MPL-2.0**. Este repositorio adapta los repos de
[agstack](https://github.com/agstack), conservando licencia y avisos de atribución.

👉 [`NOTICE.md`](NOTICE.md) detalla el origen upstream, **cada cambio aplicado** y las condiciones
de propiedad intelectual del contrato con la GIZ.

<div align="center"><sub>Proyecto daBio TraDe · GIZ</sub></div>
