# Resumen de cambios sobre INATrace

Qué se corrigió, qué se añadió y qué queda anotado, hasta el **29.12.2026**.

Este documento existe para que alguien que llega nuevo entienda en cinco minutos qué se tocó y
por qué, y para separar dos cosas que conviene no mezclar: los **defectos del propio INATrace**,
que valen para cualquier instalación y son candidatos a devolver al proyecto original, y las
**adaptaciones del encargo**, que son específicas de esta consultoría.

Contexto: consultoría GIZ, programa daBio TraDe, instancias de ANACAFÉ, AGEXPORT
y FEDECOVERA en Guatemala. Detalle técnico de cada hallazgo en
[`HALLAZGOS-tecnicos.md`](HALLAZGOS-tecnicos.md).

---

## A · Correcciones al núcleo de INATrace

Defectos de la plataforma, no de nuestra adaptación. Afectan a cualquier instalación y son los
candidatos a proponer al proyecto original.

### A.1 · Una instalación limpia no arrancaba

| | |
|---|---|
| **Hallazgo** | [H2] y [H3] |
| **Severidad** | 🔴 |
| **Estado** | Corregido |

Dos problemas encadenados impedían levantar INATrace sobre una base de datos nueva:

- **Veinte migraciones SQL de 2023** hacían `DROP` de columnas y tablas que las entidades
  actuales ya no declaran. Cualquier arranque en limpio fallaba. Se neutralizaron conservando su
  número de versión, para no romper las instalaciones existentes.
- **`JpaMigrationResolver`** construía su `Scanner` con las ubicaciones por defecto de Flyway e
  ignoraba la `location` real del bucle, de modo que las migraciones Java nunca se resolvían y
  **los datos base nunca se sembraban**. Se corrigió añadiendo `.locations(...)`.

El segundo es especialmente traicionero: no da error, simplemente la base queda vacía.

### A.2 · Clave de firma JWT escrita en el código

| | |
|---|---|
| **Severidad** | 🔴 |
| **Estado** | Corregido |

La clave de firma de los tokens venía **literal en `application.properties`**, es decir,
publicada en el repositorio y compartida por toda instalación que no la cambiara. Se externalizó
junto con las credenciales de base de datos y las de AgStack. El arranque **falla si faltan**, en
lugar de continuar con un valor por defecto.

### A.3 · Navegación insegura sobre productores sin dirección

| | |
|---|---|
| **Hallazgos** | [H9], [H13], [H14] |
| **Severidad** | 🔴 |
| **Estado** | Corregido |

El mismo patrón apareció **tres veces**, siempre con el mismo desencadenante: un productor sin
dirección o sin ubicación registrada. Las plantillas leían `algo.propiedad` sin el interrogante
de navegación segura, la expresión lanzaba `TypeError` durante el *change detection*, y Angular
abortaba el render de todo lo que venía después.

| Dónde | Qué se veía |
|-------|-------------|
| Listas de productores y acopiadores | La primera fila con datos y el resto en blanco, aunque la API devolvía todo |
| Editor de parcelas | La sección a medio montar, sin gestor de lista |
| Ficha de edición de productor | Los campos del formulario vacíos |

En total, **más de treinta accesos corregidos** en siete plantillas y tres componentes. La ficha
de edición de productor hizo falta arreglarla en cuatro rondas: cada `TypeError` aborta el render
y esconde al siguiente, así que al corregir uno aparecía el de abajo.

El último no estaba en la pantalla sino en **`location-form`, un componente compartido** por
varias fichas, que se suscribía a `address.country` sin comprobar que el grupo existiera. Por eso
las correcciones en la ficha no lo eliminaban.

Como la sección de parcelas llevaba tiempo rota, escondía además un error que nadie había visto:
el marcador del mapa se armaba con `longitude: …value.latitude`, de modo que aterrizaba en
(latitud, latitud).

> Un detalle que engaña al leer el código: `(form.get('x') as FormArray).controls` **no protege
> de nada**. El cast es solo de TypeScript; en ejecución `get()` devuelve nulo igual.

> Conviene seguir barriendo con esta misma lente. El patrón apareció tres veces, y la última en
> un componente compartido.

### A.4 · Cambiar la vista del mapa borra las parcelas

| | |
|---|---|
| **Hallazgo** | [H12] |
| **Severidad** | 🟠 |
| **Estado** | **Documentado, sin corregir** |

Los botones de vista satelital y predeterminada llaman a `setStyle()`, y la librería de mapas
descarta toda fuente y capa añadida a mano. El componente solo pinta las parcelas en el evento
`load`, que ocurre una única vez, así que **al cambiar de vista los polígonos desaparecen** hasta
recargar la página. Los marcadores sobreviven porque son elementos del DOM, y por eso el efecto
se lee como «se perdieron las parcelas» y no como un mapa roto.

No se corrigió porque rehacer las parcelas exige volver a ejecutar la carga completa, que también
crea marcadores, con riesgo de duplicarlos. Merece su propio arreglo y su propia prueba. Las capas
del catálogo que añadimos **sí** sobreviven, porque se enganchan a `style.load`.

### A.5 · Otros defectos anotados sin corregir

| Hallazgo | Qué | Severidad |
|----------|-----|-----------|
| [H4] | Excepción al crear una parcela sin cultivo | 🟠 |
| [H5] | Endpoints de creación que fallan ante una petición mínima, en vez de validar | 🟠 |
| [H6] | La integración con AgStack falla en silencio: el GeoID no se genera y nadie se entera | 🔴 |
| [H7] | La importación masiva de productores no registra GeoID por lote | 🔴 |
| [H10] | Angular 10 y Node 14, ambos fuera de soporte | 🟠 |

---

## B · Mejoras desarrolladas

Lo que pidió la institución. Todo bajo la misma regla: **configuración antes que código**.

### B.1 · Catálogo configurable de capas geoespaciales

Cubre los cuatro requerimientos de monitoreo forestal de ANACAFÉ (D1 a D4).

Las capas de mapa pasan a ser **datos**, no desarrollo. La institución registra sus propias
fuentes de deforestación o cobertura forestal desde una pantalla de administración, sin
desarrollador y sin despliegue.

- Entidad de catálogo con tipo de servicio, dirección, opacidad, visibilidad y orden.
- Cuatro protocolos: WMS, ArcGIS REST, GeoJSON y teselas XYZ.
- El mapa consume el catálogo y ofrece un control para encender capas y ajustar su opacidad.
- Pantalla de administración con alta, edición, baja y **prueba de conexión** antes de guardar:
  una dirección mal escrita se descubre como un error en el formulario, no como un mapa en
  blanco tres días después.
- Validación en el servidor de lo que el mapa no podría dibujar.

### B.2 · Integración con el sistema geoespacial institucional

Cubre los requerimientos de integración GIS (C2, C3 y C4).

- Adaptador contra servicios **ArcGIS REST**, apagado por defecto.
- Las geometrías del GIS se traducen al modelo de parcela de INATrace y se ofrecen para
  asociarlas a un productor.
- No se persiste nada automáticamente: llegan como candidatas, quien edita revisa, y se guardan
  por el camino habitual. Así obtienen su GeoID como cualquier otra parcela.
- La parcela guarda de qué registro del GIS proviene, lo que además evita duplicados.
- El botón de importar **solo aparece si la instancia tiene un GIS conectado**.

Tres particularidades de ArcGIS quedaron resueltas y documentadas, comprobadas contra un servicio
real: los errores llegan con HTTP 200 dentro del cuerpo, los vértices vienen como longitud y
latitud en ese orden, y la geometría puede traer varios anillos de los que solo el primero es el
contorno.

### B.3 · Trazabilidad hasta el terreno

Un lote sabía de qué **productor** venía, pero no de qué **terreno**. Sin terreno no hay GeoID,
y sin GeoID no hay declaración de libre deforestación que sostener. Ese eslabón faltaba, y es
el que le da sentido a todo el trabajo geoespacial.

- Un lote declara de qué parcelas proviene, y la consulta las devuelve con su GeoID.
- Al guardar solo se aceptan parcelas **del productor del propio lote**: sin esa comprobación se
  podría atribuir a un lote el terreno de otra persona.
- En el formulario de entrega se marcan las parcelas de origen, con el GeoID a la vista o el
  aviso de que no lo tiene, que es lo que alguien necesita ver antes de comprometerse.

### B.4 · Conversiones y rendimientos

Cuánto pergamino sale de cien kilos de cereza es una cifra **de la institución**, distinta en
cada una y cambiante en el tiempo. Se modela como catálogo, no como regla escrita en el código.

- Factores entre productos intermedios, con alcance global o por institución. El de la
  institución gana sobre el compartido: quien midió sus propios rendimientos ve los suyos.
- El cálculo devuelve tres cifras, no una: lo que debería salir, lo que rindió sobre lo que
  entró, y **cuánto se aparta de lo esperado** —que es lo que convierte el dato en información.
- Sin factor configurado **avisa en vez de inventar un número**: una liquidación calculada con
  un factor imaginado es peor que una que no se puede calcular.

> La plataforma ya traía un campo de «cantidad estimada de salida por unidad», pero no se usaba
> en ningún cálculo: era dato muerto.

El factor es **por peso** y convierte entre unidades (H42). La interfaz nueva lo usa al procesar: propone la
cantidad esperada, muestra el rendimiento y avisa si se aparta más de un 20 %.

### B.4 bis · Lotes de la institución como entrega *(29.12.2026)*

El lote que un productor ofrece en Coffee Search se registra como entrega sin volver a escribirlo, y queda
relacionado con sus parcelas. Varias entregas pueden tomar partes de un mismo lote: el backend controla, en kilos y
con la fila bloqueada, que entre todas no pasen de lo que tiene. Detalle en el README, «Coffee Search».

Con la propuesta de APIs v0.2, la llave entre los sistemas es el **código de la unidad productiva**, y las parcelas
salen solo del GIS: una por terreno, también si son puntos (H43).

**Productores ya registrados.** La interfaz nueva compara la ficha con Coffee Search y el GIS, muestra qué cambió y la
persona elige qué aplicar. Nada se guarda solo ni se borra. Si cambia el contorno, se pide un GeoID nuevo (H44).

### B.5 · Patrón de integraciones por institución

La pieza que permite **una sola imagen de backend para todas las instituciones**.

Cada sistema externo entra detrás de una interfaz, con una implementación inerte activa por
defecto y una implementación real que se enciende por configuración. En las instituciones que no
la usan, la clase viaja en la imagen pero nunca se instancia.

```
components/integrations/   ProducerLookup       · PlotGeometryProvider      (puertos)
components/coffeesearch/   CoffeeSearchProducerLookup    (bajo bandera)
components/arcgis/         ArcGisPlotGeometryProvider    (bajo bandera)
```

Regla deliberada: si una integración está encendida y mal configurada, **el backend no arranca**.
Se prefiere eso a quedarse en silencio devolviendo vacío, que es exactamente el problema de [H6].

---

## C · Despliegue e infraestructura

| Cambio | Por qué |
|--------|---------|
| Imágenes publicadas automáticamente en GHCR | El despliegue solo hace *pull*; nadie compila a mano |
| «Sabores» de frontend por institución en compilación | La marca se aplica al construir, porque el tema se compila |
| Base de datos fuera del stack de aplicación | Un redeploy descuidado no se lleva los datos por delante |
| Entorno de desarrollo dentro del repositorio | Lo que se prueba es lo que se entrega |
| Secretos externalizados, con arranque que falla si faltan | Ver A.2 |

### Correcciones de despliegue

- **El `.gitignore` heredado excluía paquetes Java** cuyo nombre coincidía con un patrón sin
  anclar, de modo que el backend compilaba en local pero no en integración continua.
- **El compose no definía varias variables del frontend.** El contenedor las sustituye al
  arrancar, y una variable sin definir queda como cadena vacía: las rutas de subida de archivos
  apuntaban a una dirección vacía en cualquier despliegue. No daba error; simplemente no subía.
- **El compose no pasaba ninguna bandera de integración al contenedor.** Sin eso, ninguna
  integración podía encenderse por más que el código estuviera.

---

## D · Pruebas

Cifras del 08.09.2026: veintitrés pruebas propias en el backend, sin base de datos ni red, que corren en cada
cambio:

| Qué cubren | Cuántas |
|------------|---------|
| Cableado del patrón de integraciones, para los dos puertos | 7 |
| Validación del catálogo de capas | 6 |
| Traducción de geometría de ArcGIS, con la forma real de la respuesta | 5 |
| Traducción de parcela externa al modelo de INATrace | 5 |

Hay además dos pruebas **contra un servicio ArcGIS público real**, apagadas en integración
continua por depender de la red. Se ejecutan a mano al tocar el adaptador, y ya justificaron su
existencia: detectaron que el cliente HTTP volvía a codificar la dirección, de modo que la misma
consulta funcionaba desde la terminal y fallaba desde el código.

---

## E · Qué sigue pendiente

**De la institución:** confirmar el código de la unidad productiva como llave; documentación y ambiente de pruebas de
la API de Coffee Search; dirección de la capa del GIS; cómo inician sesión sus usuarios; manual de marca, logos y textos
legales; lista de sellos y valores de conversión; autorización de los productores para publicar sus datos.

**Técnico, a la espera de lo anterior:** ingreso con la cuenta de Coffee Search, bloqueo del alta manual y actualización
de productores ya registrados.

[H2]: HALLAZGOS-tecnicos.md
[H3]: HALLAZGOS-tecnicos.md
[H4]: HALLAZGOS-tecnicos.md
[H5]: HALLAZGOS-tecnicos.md
[H6]: HALLAZGOS-tecnicos.md
[H7]: HALLAZGOS-tecnicos.md
[H9]: HALLAZGOS-tecnicos.md
[H10]: HALLAZGOS-tecnicos.md
[H12]: HALLAZGOS-tecnicos.md
[H13]: HALLAZGOS-tecnicos.md
[H14]: HALLAZGOS-tecnicos.md
