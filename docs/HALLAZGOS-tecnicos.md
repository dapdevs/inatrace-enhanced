# INATrace — Compendio de hallazgos técnicos

> Consultoría GIZ · daBio TraDe.
> Hallazgos detectados al clonar, comprender y **levantar** la plataforma (backend + frontend + móvil)
> sobre una instalación limpia. Material para la **co-creación (Hito 5)**, el **soporte correctivo (Hito 4)**
> y candidatos a **contribuir upstream / a la instancia de AGEXPORT**.
>
> Severidad: 🔴 crítico · 🟠 medio · 🟡 bajo.

## Resumen

| # | Hallazgo | Componente | Severidad | Estado |
|---|----------|-----------|-----------|--------|
| H1 | Falta el bean `JavaMailSender` en arranque | Backend | 🟠 | Mitigado (config) |
| H2 | Migraciones SQL 2023 rompen instalación limpia (`DROP` de columnas inexistentes) | Backend / Flyway | 🔴 | Resuelto en el original; desde el 27.11.2026 se usan sus migraciones |
| H3 | `JpaMigrationResolver` no resuelve las migraciones Java → no se siembran datos base | Backend / Flyway | 🔴 | Corregido (parche 1 línea) |
| H4 | NPE al crear parcela si `crop` es null (sin validación) | Backend | 🟠 | Reportado |
| H5 | Varios endpoints "create" lanzan NPE con payload mínimo (producto, cadena de valor) | Backend / API | 🟠 | Reportado |
| H6 | Integración AgStack: **falla silenciosa** y **deshabilitada por defecto** | Backend / AgStack | 🔴 | Reportado (Hito 6) |
| H7 | Sin registro por lote de GeoID en import masivo de farmers | Backend / AgStack | 🔴 | Reportado (Hito 6) |
| H8 | Repo de blockchain incompleto (falta el compose de la red principal) | Blockchain | 🟠 | Reportado |
| H9 | Lista de farmers en el frontend muestra filas en blanco (data/API correctos) | Frontend | 🟡 | **Corregido** |
| H10 | Frontend en Angular 10 / Node 14 (EOL, sin parches de seguridad) | Frontend | 🟠 | **Resuelto** (Angular 22 / Node 26, 27.11.2026) |
| H11 | Discrepancia de versión de MySQL (README 8.4.6 vs ci 8.0.26) | Infra | 🟡 | Reportado |
| H17 | Inyección JPQL por `sortBy` en el listado agrupado de stock | Backend / Seguridad | 🟠 | Integrado al original (`0364678`, 26.10.2026) |
| H18 | La clave de firma JWT no se valida (y la documentación sugería `sign`) | Backend / Seguridad | 🟠 | Integrado al original (`e53b488`, 26.10.2026) |
| H19 | Borrar una orden de procesamiento no devuelve la cantidad a los lotes de entrada | Backend / Stock | 🟠 | Incorporado con la sincronización (31.10.2026) |
| H20 | Faltan controles entre empresas en la cadena de suministro (Beyco y otros endpoints) | Backend / Seguridad | 🔴 | Incorporado con la sincronización (31.10.2026) |
| H21 | Consulta al GIS y factores de conversión sin control de empresa (código propio) | Backend / Seguridad | 🟠 | Corregido (código propio del contrato) |
| H22 | Dos regresiones del original: ver un lote con comprobante y borrar una entrega dan 500 | Backend / Stock | 🟠 | Integrado al original (#112, #113) |
| H23 | Una etiqueta nueva pierde las políticas laborales y los lugares de origen del producto, y sus lugares no se pueden editar | Backend / Productos | 🟠 | Integrado al original (#116) |
| H24 | La lista pública de opiniones entrega el correo, la edad y el género de los consumidores a quien tenga el código de un QR | Backend / Seguridad | 🟠 | Integrado al original (#119, frontend #33) |
| H25 | Un producto con base de conocimiento no se puede borrar | Backend / Productos | 🟡 | Integrado al original (#117) |
| H26 | La «gerencia» de la empresa nunca se guarda | Backend / Empresa | 🟡 | Integrado al original (#118) |
| H27 | Borrar una acción de procesamiento con procesos responde 500 | Backend / Procesamiento | 🟡 | Integrado al original (#122) |
| H28 | Borrar un cliente con pedidos, o inexistente, responde 500 | Backend / Clientes | 🟡 | Integrado al original (#123) |
| H29 | La administración regional puede dar el rol de administración del sistema | Backend / Seguridad | 🔴 | Integrado al original (#129) |
| H30 | Borrar una cadena de valor en uso responde 500 | Backend / Catálogos | 🟡 | Integrado al original (#132) |
| H31 | Borrar un elemento de catálogo en uso responde 500 | Backend / Catálogos | 🟡 | Integrado al original (#137, 11.11.2026) |
| H32 | Borrar un tipo de producto lee el id de la consulta | Backend / Catálogos | 🟡 | Conocido en el original; no se reporta |
| H33 | Activar una moneda puede colgar el pedido | Backend / Monedas | 🟠 | Corregido (traído del original, #101) |
| H34 | La regional edita capas de mapa, certificaciones y factores de cualquier empresa | Backend / Seguridad | 🟡 | Corregido (código propio del contrato) |
| H35 | Un productor con la dirección incompleta rompe la lista y la exportación de productores | Backend / Productores | 🟡 | Integrado al original (#143, 11.11.2026) |
| H36 | La administración de una empresa puede entrar a cualquier otra fusionándolas | Backend / Seguridad | 🔴 | Integrado al original (`11a12506`, 19.11.2026; reporte privado) |
| H37 | Buscar productores sin `searchBy` responde 500 | Backend / Productores | 🟡 | Integrado al original (#198, 01.12.2026) |
| H38 | Guardar una instalación sin país o sin tipo responde 500 | Backend / Instalaciones | 🟡 | Integrado al original (#199, 01.12.2026) |
| H39 | Una parcela traída del GIS pierde su código externo al crear el productor (código propio) | Backend / GIS | 🟠 | Corregido (código propio del contrato) |

---

## Detalle

### H1 — Falta el bean JavaMailSender 🟠 *(mitigado)*
`MailEngine` inyecta `JavaMailSenderImpl` (required), que Spring solo crea si hay `spring.mail.host`.
Sin SMTP configurado, **el contexto no arranca**.
**Solución:** proveer host SMTP (MailHog en dev) vía `SPRING_MAIL_HOST/PORT`. Alternativa upstream: hacer el
mailSender opcional o autoconfigurar un no-op cuando el envío está deshabilitado.

### H2 — Migraciones SQL 2023 incompatibles con esquema actual 🔴 *(corregido)*
Los 20 parches `db/migrations/V2023_*` hacen `DROP COLUMN`/`DROP TABLE` de campos (ingredients,
nutritionalValue, howToUse, keyMarketsShare…) que **las entidades actuales ya no tienen**. Con
`ddl-auto=update`, Hibernate crea el esquema actual → el `DROP` falla (*"Can't DROP 'ingredients'"*) y la
migración fallida **bloquea todo arranque posterior**.
**Solución aplicada:** neutralizados los 20 SQL (contenido → `SELECT 1;`), conservando la versión.
**Upstream:** eliminar/rehacer esos parches para instalación limpia, o guardas condicionales.

**Actualización (27.11.2026).** El original resolvió la instalación limpia por su lado y conservó el
contenido de esas migraciones (ahora en `db/migrations/common`). Al sincronizar con la `v3.0.0-rc.2`
se volvió a su contenido: con el neutralizado, una base que viene del original fallaba la validación de
Flyway por checksum. Las instancias del contrato siguen arrancando (`validate-on-migrate = false`) y la
prueba de instalación limpia del original pasa.

### H3 — JpaMigrationResolver no encuentra las migraciones Java 🔴 *(corregido)*
En `components/flyway/JpaMigrationResolver.java`, el `Scanner` se construye con
`new FluentConfiguration(classLoader)` (ubicaciones **por defecto** de Flyway) e **ignora la `location`
real** del bucle → nunca resuelve las clases `JpaMigration` → **no se siembran** países, tipos de
instalación, unidades, etc.
**Solución aplicada (1 línea):** `...encoding(UTF_8).locations(location.getDescriptor())`.
Tras el fix: **41 migraciones** aplicadas y **249 países** sembrados.

### H4 — NPE al crear parcela sin `crop` 🟠
`POST /api/company/userCustomers/{id}/plots/add` con `crop` null → `NullPointerException` en
`CompanyService:1321` (`getCrop().getId()` sin verificación previa).
**Sugerencia:** validar `crop` y responder `INVALID_REQUEST` con mensaje claro.

### H5 — Endpoints "create" con NPE ante payload mínimo 🟠
**Ampliado (08.09.2026).** El mismo problema aparece al **actualizar** un productor. Enviando
de vuelta el objeto tal como lo devuelve la propia consulta, el guardado falla en cadena con
`NullPointerException`: primero por `bank`, después por `location.address`. Ninguno de los dos
se valida ni se documenta como obligatorio, y el error llega como 500 sin decir qué falta.

Lo revelador es que **el desencadenante es el mismo de [H9], [H13] y [H14]**: un productor sin
dirección registrada. La misma condición de datos rompe las listas, el editor de parcelas, la
ficha de edición y ahora el guardado por API. Conviene tratarlo como un solo problema —el modelo
permite productores sin dirección, pero media plataforma asume que la tienen— y no como cuatro
incidencias sueltas.


`POST /api/product/create` y `PUT /api/chain/value-chain` lanzan `NullPointerException` cuando el request no
trae los sub-objetos que el formulario del frontend siempre envía (p. ej. product persiste
`process/settings/journey/B2C` que quedan null).
**Impacto:** dificulta automatización/integración por API. **Sugerencia:** inicializar sub-entidades o
validar y devolver errores explícitos.

### H6 — AgStack: falla silenciosa + deshabilitada por defecto 🔴 *(Hito 6)*
`AgStackClientService`/`generatePlotGeoID` capturan cualquier excepción y **devuelven null** (el GeoID no se
genera y nadie se entera). Además, la config `INATrace.agstack.*` viene **vacía** → integración inactiva en
la mayoría de despliegues. *(El flujo funciona al habilitarlo — probado
con un Asset Registry mock.)*
**Sugerencia:** feature flag `assetRegistry.enabled`, estado de error visible, reintentos.

### H7 — Sin registro por lote de GeoID en import de farmers 🔴 *(Hito 6)*
La importación masiva de productores (Excel) **no registra los polígonos** en el Asset Registry → los
farmers importados quedan sin GeoID hasta refrescar uno por uno. Alto impacto para AGEXPORT.

### H8 — Repo de blockchain incompleto 🟠
`inatrace-coffee-network` apunta a **Hyperledger Fabric 2.1** (2 orgs), pero **falta el `docker-compose.yaml`
de la red principal** que menciona el README (solo hay `base.yaml` sin usar y una red dev-mode con imágenes
sin tag). No es desplegable directamente. Es **opcional** (el backend no
depende del blockchain).

### H9 — Lista de farmers muestra filas en blanco 🟡 *(corregido)*
El frontend muestra "5/5" pero solo la primera fila con datos; **la BD y el API devuelven los 5
correctamente** (verificado).

**Causa raíz:** la plantilla accedía a `farmer.location.address.city` **sin navegación segura**.
Cuando un productor no tiene dirección registrada, el API devuelve `location: {}` sin `address`,
de modo que la expresión lanza `TypeError` durante el *change detection* y Angular **aborta el
render de las filas siguientes**. Por eso la primera fila sí aparecía y el resto quedaba vacío.

**Solución aplicada:** navegación segura (`farmer.location?.address?.city`) en las seis columnas.
El mismo patrón estaba en la **lista de acopiadores** y en el **importador de productores**:
13 accesos corregidos en total.

**Upstream:** es un fix limpio y de una línea por columna; buen candidato a PR.

### H12 — Cambiar la vista del mapa borra los polígonos de las parcelas 🟠
Los botones «Satellite view» / «Default view» llaman a `setStyle()`, y mapbox-gl **descarta
todas las fuentes y capas añadidas a mano** al cargar un estilo nuevo. El componente solo pinta
las parcelas en el evento `load`, que ocurre una única vez, así que **al cambiar de vista los
polígonos desaparecen** y no vuelven hasta recargar la página. Los marcadores sí sobreviven,
porque son elementos del DOM y no capas del mapa — de ahí que el efecto se lea como «se
perdieron las parcelas» en vez de como un mapa roto.

**Estado:** detectado al implementar el catálogo de capas (D2). Las capas del catálogo **sí**
se vuelven a aplicar, porque se enganchan a `style.load` en lugar de a `load`; las parcelas
siguen con el comportamiento original.

**Por qué no se corrigió en el mismo cambio:** rehacer las parcelas exige re-ejecutar
`setExistingPlots()`, que además crea marcadores, con riesgo de duplicarlos. Merece su propio
arreglo y su propia prueba.

**Upstream:** afecta a cualquier instalación de INATrace, no solo a las nuestras. Buen candidato
a PR junto con [H9].

### H13 — El editor de parcelas se rompe si el productor no tiene ubicación 🔴 *(corregido)*
En `plots-form.component.ts`, `ngOnInit` hacía `this.form.get('location').value.latitude` **sin
navegación segura**. Cuando el productor no tiene ubicación registrada —que es justo el caso de
los productores importados o sembrados sin dirección—, `value` es nulo y la expresión lanza
`TypeError`. Como ocurre dentro de `ngOnInit`, **aborta el resto de la inicialización**: el
gestor de la lista de parcelas nunca se construye y la sección queda a medio montar, sin que
nada lo explique en pantalla.

Es el mismo mecanismo de [H9], una capa más adentro: allí el `TypeError` abortaba el pintado de
filas; acá aborta la inicialización del componente.

**Y un segundo error en las mismas cuatro líneas:** el marcador del mapa se armaba con
`longitude: …value.latitude`. La longitud recibía la latitud, de modo que el marcador aterrizaba
en (lat, lat) en vez de la posición real. Un copy-paste que nadie notó porque la sección estaba
rota por el primer error.

**Solución aplicada:** navegación segura al leer la ubicación y al leer las parcelas, y la
longitud tomando la longitud. Verificado: en el alta de productor el editor de parcelas monta
completo, con sus botones y el control de capas.

**Queda pendiente y es distinto:** la pantalla de **edición** de un productor sigue lanzando
`TypeError` —`valueChanges` y `value` sobre nulo— desde `company-farmers-details.component.ts`,
y ahí los campos del formulario aparecen vacíos. Es otro componente y otro error; se anota para
tratarlo aparte. El alta funciona con normalidad.

**Upstream:** afecta a cualquier instalación con productores sin ubicación. Buen candidato a PR
junto con [H9] y [H12].

### H14 — La edición de productor queda en blanco si no tiene dirección 🔴 *(corregido)*
Editar un productor mostraba las secciones del formulario vacías y lanzaba `TypeError` en la
consola. **El alta funcionaba con normalidad**, y esa asimetría era la pista: la tarjeta de
etiqueta con el código QR está dentro de un `*ngIf="update"`, así que solo se pinta al editar.

**Causa raíz:** esa tarjeta leía `farmerForm.get('location.address.village').value` —y lo mismo
con `cell` y `sector`— **sin navegación segura**. Cuando el productor no tiene dirección
registrada esos controles no existen, `get()` devuelve nulo y la expresión lanza `TypeError`
durante el *change detection*, que aborta el render del resto del formulario.

Dos causas más en la misma pantalla, del mismo tipo:

- `areaUnit.value` en seis expresiones de la plantilla. El control vive en el grupo `farm`, que
  no siempre está.
- `addControlValueChangeListener(control)` se suscribía a `control.valueChanges` sin comprobar
  que el control existiera; los grupos de área solo se crean si el productor tiene cultivos
  declarados.

**El arreglo salió por capas.** Cada `TypeError` aborta el render y esconde al siguiente, así
que al corregir uno aparecía el de abajo. Cuatro rondas, midiendo en cada una:

| Ronda | Qué se corrigió | Errores que quedaban | Campos que se pintaban |
|-------|-----------------|----------------------|------------------------|
| 0 | — | `value` ×2, `valueChanges`, `controls` ×2 | ninguno |
| 1 | Navegación segura en la tarjeta de etiqueta y en `areaUnit` | `valueChanges`, `controls` ×2 | ninguno |
| 2 | Getters `certifications` y `farmPlantInfos`, que devolvían nulo a la plantilla | `valueChanges`, `code` ×3 | 2 |
| 3 | `company.currency.code`, con la compañía cargándose de forma asíncrona | `valueChanges` | 17 |
| 4 | `location-form`, un componente **compartido** | ninguno | 17 |

**La causa de fondo estaba más abajo de lo que parecía.** El último error no nacía en la ficha
sino en `location-form`, un componente reutilizable que usan también la ficha de acopiador y
otras pantallas:

```ts
this.form.get('address.country').valueChanges.subscribe(...)
```

Un registro sin dirección no trae el grupo `address`, así que `get()` devuelve nulo. Por eso las
correcciones en la ficha de productor no lo eliminaban: el error venía de un hijo.

Un detalle que engaña al leer el código: `(this.farmerForm.get('x') as FormArray).controls` **no
protege de nada**. El `as FormArray` es solo un cast de TypeScript; en tiempo de ejecución `get()`
devuelve `null` igual, y como esos getters los llama la plantilla, revientan en **cada** ciclo de
detección de cambios.

**Solución aplicada:** navegación segura en la tarjeta, en `areaUnit` y en la moneda; los getters
devolviendo lista vacía; el bloque del QR condicionado; guardas en el oyente de cambios y en
`location-form`. El mismo arreglo de moneda y de cooperativas se aplicó a la ficha de acopiador,
que es una copia.

**Verificado:** la ficha de edición pinta sus seis secciones, 17 campos y los seis botones de
parcelas, con la consola limpia salvo el aviso del proveedor de mapas, que es otro asunto.

Es la tercera vez que aparece este patrón —[H9] en las listas, [H13] en el editor de parcelas, y
esta—, siempre con productores sin dirección. Y esta vez apareció en un componente compartido,
así que conviene revisar el resto con esa misma lente.

**Upstream:** afecta a cualquier instalación con productores sin dirección. Va con [H9], [H12] y
[H13].

### H15 — Barrido dirigido: «todo registro tiene dirección» 🟠 *(corregido)*
Tras ver el mismo patrón en [H9], [H13], [H14] y los NPE de [H5], se buscó específicamente esa
asunción en el resto de la plataforma, en vez de barrer toda la navegación insegura.

**Por qué acotado y no masivo:** hay unos 529 accesos de la forma `algo.get('x').y` en las
plantillas y 26 casts a `FormArray` sin comprobar. Cambiarlos todos de golpe tocaría decenas de
archivos sin razonar y la mayoría son controles que siempre existen: sería ruido con riesgo. La
búsqueda dirigida a *una* asunción concreta sí es revisable.

Dos casos encontrados:

**La ficha de acopiadores repetía la tarjeta de etiqueta de [H14]**, con los mismos tres accesos
sin navegación segura. Es una copia de la ficha de productores, así que heredó el defecto.

**`BeycoOrderService` filtraba los nulos en el sitio equivocado.** Al armar la exportación
componía la dirección de la instalación así:

```java
Stream.of(
    stockOrder.getFacility().getFacilityLocation().getAddress().getAddress(),
    …
).filter(s -> s != null && !s.isEmpty())
```

Se protege de que cada **texto** sea nulo, pero nunca comprueba que la **dirección** exista. La
protección estaba en la hoja y no en la rama, de modo que una instalación sin dirección completa
hacía fallar la exportación con `NullPointerException`. Más abajo, en el mismo archivo, la
dirección del productor **sí** se comprueba: el fichero es inconsistente consigo mismo.

**Solución aplicada:** navegación segura en la ficha de acopiadores, y en la exportación se
resuelve la ubicación una sola vez comprobando cada eslabón.

**Upstream:** ambos afectan a cualquier instalación. Van con [H9], [H12], [H13] y [H14] como un
solo PR: *el modelo permite registros sin dirección, pero media plataforma asume que la tienen*.

### H16 — Actualizar un productor tal como lo devuelve el GET lanza NullPointerException 🟠 *(corregido)*
Encontrado al construir la nueva interfaz: `PUT /api/company/userCustomers/edit` con el productor
**exactamente como lo devuelve** `GET /api/company/userCustomers/{id}` respondía
`Uncaught exception java.lang.NullPointerException`.

**Causa:** `CompanyService.updateUserCustomer` daba por hecho que el pedido trae todas las partes.
Un productor sin datos bancarios vuelve del GET con `bank: null`, y al reenviarlo fallaba en
`apiUserCustomer.getBank().getAccountHolderName()`. Había el mismo supuesto con `farm`, con la
lista de cultivos, con `location`/`address`/`country`, con asociaciones, cooperativas, parcelas,
coordenadas, certificaciones y productos propios. La interfaz actual no lo sufre porque arma el
objeto completo antes de enviarlo; cualquier otro cliente de la API (integraciones, scripts) sí.

**Error de lógica relacionado:** si la lista de cultivos de la finca venía **vacía**, se ignoraba.
Quitarle *todos* los cultivos a un productor no se guardaba nunca.

**Solución aplicada:** una regla única en todo el método — lo que no viene (`null`) no se toca;
lo que viene, aunque esté vacío, se aplica tal cual. El método quedó dividido en partes
(`actualizarUbicacion`, `actualizarAsociaciones`, `actualizarCooperativas`, `actualizarParcelas`,
`actualizarCertificaciones`), cada una solo si su parte viene en el pedido. En el alta
(`addUserCustomer`) se protegieron el país, la lista de cultivos y el cultivo y las coordenadas
de cada parcela.

**Verificación:** `UserCustomerUpdateNullSafetyTest` (3 pruebas) falla con el código anterior
—con el mismo NullPointerException— y pasa con el arreglo; la suite completa del backend sigue
en verde. En una copia aislada, los 5 productores de la demo hacen GET → PUT sin cambios con
respuesta `OK`.

**Upstream:** afecta a cualquier instalación que use la API directamente. Candidato a PR propio
(es independiente de los de dirección faltante).

### H17 — Inyección JPQL por `sortBy` en el listado agrupado de stock 🟠 *(integrado al original: `0364678`, 26.10.2026)*

Encontrado al construir la vista de stock de la nueva interfaz. En
`GroupStockOrderService.getGroupedStockOrderList`, el parámetro de orden se **concatena directo**
a la consulta JPQL:

```java
queryString.append("ORDER BY ");
queryString.append(request.sortBy);   // <-- entra sin validar
queryString.append(" ");
queryString.append(request.sort.toString());
```

`sortBy` llega del query string del endpoint autenticado
`GET /api/chain/group-stock-order/list/facility/{facilityId}` (`ApiPaginatedRequest.sortBy`, por
defecto `"id"`). Al concatenarse sin lista blanca, un cliente autenticado puede inyectar expresiones
JPQL en el `ORDER BY` (por ejemplo una subconsulta `CASE WHEN (SELECT COUNT(u) FROM User u) > 0 …`
que cambia el orden de los resultados). Es **JPQL**, no SQL nativo, así que el alcance se limita a lo
expresable en un `ORDER BY` de JPA sobre el modelo de entidades, pero el patrón es el de una inyección
y permite inferir datos por diferencia de orden (consultas booleanas ciegas).

**Contraste:** el listado de órdenes sueltas (`StockOrderService`, misma familia de endpoints) hace lo
correcto: un `switch` que mapea `sortBy` a columnas fijas y cae a `id` por defecto. El agrupado se
quedó sin esa protección.

**Riesgo:** medio. Requiere sesión válida con acceso al módulo de stock; no expone escritura ni, por
ser JPQL, ejecución de SQL arbitrario, pero sí inferencia de datos y posible degradación del servicio.

**Recomendación:** mapear `sortBy` a una lista blanca de columnas conocidas (las mismas que el SELECT:
`date`, `id`, `deliveryTime`, `updateTimestamp`, …) con un `switch`, igual que
`StockOrderService`, en vez de concatenar el valor recibido.

**La v2 no lo dispara:** el cliente nuevo solo manda valores de una lista fija; el hallazgo es del
backend y afecta a cualquier cliente de la API.

### H18 — La clave de firma JWT no se valida 🟠 *(integrado al original: `e53b488`, 26.10.2026)*

El backend firma los tokens con HMAC-SHA256 y `INATrace.auth.jwtSigningKey`, pero no comprueba ese
valor: arranca con la clave vacía (y como `TokenService` es perezoso, falla recién en el primer
ingreso), con una clave corta, o con `sign`, el valor que mostraba la documentación del proyecto
original. Quien conozca o adivine la clave puede firmar sus propios tokens.

**En nuestras instalaciones:** la clave sale de la variable `JWT_SIGNING_KEY`, obligatoria en el
compose; conviene que sea aleatoria y de 32 bytes o más (`openssl rand -base64 48`).

**Para el original:** parche que valida la clave al arrancar (mínimo 32 bytes) y corrige la
documentación. Enviado por el canal privado junto con el de H17; ya está en el original (`e53b4886`).

### H19 — Borrar una orden de procesamiento no devuelve la cantidad a los lotes de entrada 🟠 *(incorporado con la sincronización del 31.10.2026)*

Encontrado al probar el procesamiento de la nueva interfaz contra la copia aislada:
`ProcessingOrderService.deleteProcessingOrder` borra las transacciones de entrada con `em.remove`
directo. Así no pasa por `TransactionService.revertQuantities`, que es lo que devuelve la cantidad al
lote de origen (y lo que sí usa la edición de una orden). Resultado: al borrar un procesamiento, sus
lotes de entrada quedan con disponible 0 para siempre y ese café desaparece del stock.

**Reproducido** en la copia aislada: entrega de 456 de pergamino → trillado → borrar el trillado →
la entrega queda con `availableQuantity = 0` e `isAvailable = false`.

**Ya está corregido en el proyecto original:** `agstack/inatrace-backend`, commit `1a8cc83`
(23.09.2026, *"…safely delete facilities and processing orders"*), que pasa por
`transactionService.deleteTransactionForProcessingOrder`. Nuestro repositorio se armó el 03.09.2026
y no lo incluye.

**Recomendación:** portar ese arreglo (o sincronizar con el original) antes de que las instituciones
borren procesamientos en producción. Mientras tanto, los lotes afectados se pueden corregir a mano
devolviendo la cantidad de cada transacción borrada.

### H20 — Faltan controles entre empresas en la cadena de suministro 🔴 *(incorporado con la sincronización del 31.10.2026)*

Encontrado al revisar Beyco para la nueva interfaz (29.10.2026). Los cuatro endpoints de
`/api/chain/beyco-order/company/{companyId}/…` (`BeycoOrderController` / `BeycoOrderService`) no
reciben al usuario: solo miran que la empresa del path tenga Beyco habilitado. No comprueban que el
usuario pertenezca a esa empresa, ni que los lotes pedidos sean de ella. Cualquier usuario con sesión
puede pedir `GET …/company/{id}/fields?id=…` con el id de una empresa que tenga Beyco y obtener, de
**cualquier lote** de cualquier empresa, el nombre interno, la fecha de cosecha, las certificaciones
de la empresa, la ubicación (dirección y coordenadas) de la instalación y los valores de zaranda,
puntaje de taza y grado. También puede llamar a los endpoints de token (`/token`, `/token/refresh`)
y de envío de ofertas (`/order`) a nombre de esa empresa.

**Verificado por lectura de código, no reproducido** (la copia aislada no tiene empresas con Beyco
habilitado).

**Ya está corregido en el proyecto original, y es más amplio:** `agstack/inatrace-backend`, commit
`69b55e0` (29.09.2026, *"fix: protect supply chain tenant boundaries"*). Agrega pruebas de
autorización a los 51 endpoints de la cadena de suministro y, según su descripción, esas pruebas
encontraron controles faltantes y escrituras parciales también en stock, procesamiento, pagos,
instalaciones, órdenes agrupadas y pedidos de productos. En Beyco agrega la comprobación de pertenencia
a la empresa y la de que cada lote pedido sea suyo. Nuestro repositorio no tiene **ninguna** parte de
ese commit (comprobado con `git apply --check`). Siete de los diez archivos aplican directo; tres
tienen conflictos: `BeycoOrderService` (por nuestro arreglo de nulos), `FacilityService` y
`StockOrderService`.

**Riesgo:** crítico para una instalación con varias instituciones. La parte de Beyco expone datos
de otras empresas; las demás (según el original, no verificadas una por una aquí) permitían leer o
escribir datos de otra empresa con cualquier sesión válida.

**Recomendación:** portar `69b55e0` completo (resolviendo los tres conflictos a mano) junto con sus
pruebas `*ApiAuthTest`, antes de abrir la instalación a varias instituciones. Un efecto visible:
`ProductOrder` responde 403 en vez de 401 a un usuario autenticado que no es de la empresa. No hace
falta reportarlo al original: ya lo corrigieron.

### H21 — Consulta al GIS y factores de conversión sin control de empresa 🟠 *(corregido)*

Código propio de esta adaptación, no del original. Encontrado al revisar qué endpoints no cubre la
campaña de autorización del original (30.10.2026):

- `GET /chain/gis/plots?producerCode=…` devolvía, a cualquier sesión, las parcelas de cualquier
  productor desde el GIS de la institución. Ahora exige `companyId`, pertenecer a esa empresa (o
  ser administración del sistema), y rechaza el código si es de un productor registrado en otra
  empresa. Un código sin productor registrado se puede consultar: es el alta de un productor nuevo.
  El frontend pasa la empresa del productor.
- `GET /chain/conversion/factors` sin `companyId` listaba los factores de todas las empresas.
  Ahora solo la administración del sistema los ve todos; el resto, solo los generales. Con
  `companyId` (y en `/estimate`) hay que pertenecer a la empresa.

Pruebas: `GisAuthorizationTest` (5) y `ConversionAuthorizationTest` (4).

### H22 — Dos regresiones del original en stock 🟠 *(corregido; PR #112 y #113 mergeados)*

Aparecieron al sincronizar con el original y probar con la nueva interfaz:

1. **Ver un lote con un pago con comprobante da 500.** Desde `1db6e5f` el original no admite una
   clave pública de archivo sin alcance explícito, pero el mapeo de lotes seguía mapeando los pagos
   sin usuario. Ahora pasa el usuario, y sin usuario el comprobante se omite (nunca es público).
   **Revisión del original (02.11.2026):** faltaban dos caminos que también mapeaban sin usuario,
   las órdenes resultantes de un procesamiento (sus pruebas de actividad y evidencias fallaban igual)
   y el historial con sesión (que con el arreglo perdía los comprobantes sin aviso). Ahora el usuario
   llega a esos mapeadores y solo la trazabilidad pública del QR va sin usuario. Corregido también
   en el contrato (parche 0006, 385 pruebas en verde) y subido al #112 (a90e5fc, 375 pruebas).
2. **Borrar una entrega da 500.** En `69b55e0` la anotación `@Transactional` quedó sobre un método
   privado nuevo en lugar de `deleteStockOrder`; la prueba del original corre dentro de su propia
   transacción y no lo vio.

Propuestos al original como Pull Requests (31.10.2026), a pedido de sus mantenedores: solo lo de
seguridad va por correo privado.
[#112](https://github.com/agstack/inatrace-backend/pull/112) (comprobantes, 324 pruebas en verde) y
[#113](https://github.com/agstack/inatrace-backend/pull/113) (transacción al borrar, 323 pruebas en verde; **mergeado** el 02.11.2026).
Parches y notas también en `upstream/correcciones/` (autor Rolando QR).

### H23 — La copia del producto en una etiqueta pierde datos 🟠 *(corregido; PR mergeado)*

Apareció al probar las etiquetas de la nueva interfaz contra el backend. También está en el original
(`main` 19d0ea3). Al crear una etiqueta, el backend copia el contenido del producto
(`ProductLabelContent.fromProduct`), y:

1. `Responsibility.copy()` devolvía un objeto vacío: la etiqueta nueva quedaba **sin políticas
   laborales** (y la ficha de la etiqueta, que las exige, no se podía guardar sin volver a escribirlas).
2. Los **lugares de origen** copiados no se vinculaban a la etiqueta (`ProductLocation.content`
   vacío): quedaban como filas huérfanas y la etiqueta, sin lugares.
3. Al actualizar el contenido de una etiqueta, los lugares se reemplazaban en una **copia de la
   lista** (`new ArrayList<>(p.getOriginLocations())`): nunca se guardaban.

Por eso la vitrina de cualquier etiqueta mostraba el origen sin lugares en el mapa.

**Corrección:** `copy()` copia las políticas; cada lugar copiado queda vinculado a la etiqueta; la
actualización trabaja sobre el conjunto real (las filas reemplazadas se borran por `orphanRemoval`).
Prueba: `ProductLabelContentCopyTest` (2 casos, fallan con el código anterior). Propuesto al original
como [#116](https://github.com/agstack/inatrace-backend/pull/116) (31.10.2026, 323 pruebas en verde);
parche en `upstream/correcciones/0003-fix-keep-labor-policies-and-origin-locations-in-label-content.patch`.

**Datos existentes:** las etiquetas creadas antes del arreglo siguen sin políticas laborales ni lugares
copiados; se completan editando la etiqueta. Quedan filas huérfanas en `ProductLocation`
(`product_id` y `content_id` nulos) que no afectan a nada y se pueden borrar.

### H24 — La lista pública de opiniones expone datos de los consumidores 🟠 *(corregido; PR #119 mergeado, frontend #33 aprobado)*

Apareció al migrar la página de opiniones a la nueva interfaz. `GET /api/public/product/label/feedback/list/{labelUid}`
no pide sesión y devuelve, de cada opinión de una etiqueta publicada, el **correo**, las
**respuestas del cuestionario** (edad, género) y los consentimientos. El identificador de la
etiqueta va impreso en cada código QR, así que **cualquiera con el producto en la mano** puede
listar esos datos. La interfaz actual usaba esa ruta pública para su página de opiniones. Está
igual en el original (`main` 19d0ea3; su issue #37 limitó la ruta a etiquetas publicadas, pero no
miró los campos). Comprobado en la copia aislada con un correo de prueba.

**Corrección:** la lista pública conserva el tipo y el texto, sin correo, respuestas ni
consentimientos; la nueva ruta con sesión `GET /api/product/label/{id}/feedback/list` entrega todo a
las empresas del producto (el mismo permiso que para borrar opiniones). La página de opiniones y la
exportación de correos de la interfaz actual pasan a esa ruta. Prueba
`ProductLabelFeedbackPrivacyTest` (3 casos); 380 pruebas del backend en verde.

**¿Es a propósito?** Que la ruta sea pública, sí: existe desde el primer commit (2020) y el issue #37
del original la revisó y la dejó anónima para etiquetas publicadas. Que entregue los datos personales,
probablemente no: lo único que la usa es la página de opiniones del panel (que ya tiene sesión), ninguna
pantalla pública lista opiniones y las notas del #37 no mencionan los campos. Por eso se plantea como
consulta y el arreglo respeta su decisión (la ruta sigue pública, con el texto; su prueba sigue pasando).
Severidad 🟠: expone datos personales de quienes opinaron, no cuentas ni datos de la cadena.

**Original:** se planteó primero por correo privado (gus@manaiba.tech), con parches y notas. AgStack pidió enviarlo por PR: backend
[#119](https://github.com/agstack/inatrace-backend/pull/119) y frontend
[agstack/inatrace-frontend#33](https://github.com/agstack/inatrace-frontend/pull/33) (02.11.2026,
desde los forks públicos reiterstahl; CI del backend en verde, imagen del frontend compila).

**Revisión del original (03.11.2026, #119 y frontend #33):** la lista pública se arma con una lista de
campos permitidos (tipo, texto y producto), sin `id` ni `labelId`; la documentación de rutas suma la
nueva y corrige conteos. En el frontend, el cliente de la ruta sale del generador oficial, la exportación
de correos recorre todas las páginas (se cortaba en 100) y un error ya no deja la página trabada.
Aplicado también en el contrato (parches 0009 y 0011).

### H25 — Un producto con base de conocimiento no se puede borrar 🟡 *(corregido; PR #117 mergeado)*

Apareció al limpiar la prueba real de la base de conocimiento de la nueva interfaz. También está en el
original (`main` 19d0ea3). `DELETE /api/product/{id}` borra las etiquetas y sus lotes, pero no las
entradas de `KnowledgeBlog` (que `Product` no mapea), así que la clave foránea
`KnowledgeBlog.product_id` hace fallar el borrado con **500** («Cannot delete or update a parent
row»). Y no hay ninguna ruta para borrar una entrada: **un producto con una sola entrada en su base de
conocimiento ya no se puede borrar** desde ninguna interfaz, solo a mano en la base de datos.
Comprobado en la copia aislada.

**Corrección:** al borrar el producto se borran también sus entradas, y la nueva ruta
`DELETE /api/product/knowledgeBlog/{id}` borra una entrada con el mismo permiso que editarla. Se
quitan los vínculos con los documentos; las filas de `Document` quedan, igual que cuando una edición
reemplaza los documentos. Prueba `KnowledgeBlogDeletionTest` (2 casos, fallan con el código anterior)
y rechazo a otra empresa y sin sesión en `ProductAndLabelApiTest`; 382 pruebas del backend en verde.
Propuesto al original como [#117](https://github.com/agstack/inatrace-backend/pull/117) (01.11.2026,
323 pruebas en verde); parche en
`upstream/correcciones/0004-fix-delete-knowledge-blogs-with-their-product-and-add-a-delete-route.patch`.

**Mientras tanto, en la nueva interfaz:** antes de borrar un producto se consulta su base de
conocimiento; si tiene entradas, avisa y no intenta borrarlo.

**Revisión del original (03.11.2026, #117):** el borrado del producto seguía fallando por otras
referencias (opiniones de sus etiquetas; productos finales, clientes y productores que apuntan al
producto) y dejaba huérfano el contenido de cada etiqueta. Ahora `removeProductLabel` (usado por los
dos borrados) quita lotes, opiniones, vínculos con productos finales, documentos elegidos y todo el
contenido; productos finales, clientes y productores responden 400 claro (como H27 y H28). Prueba
`ProductDeletionTest` (5 casos). Aplicado también en el contrato (parche 0010; 392 pruebas en verde).

### H26 — La «gerencia» de la empresa nunca se guarda 🟡 *(corregido; PR mergeado)*

Apareció al migrar la ficha de la empresa a la nueva interfaz. También está en el original (`main`
19d0ea3). `Company.manager` («Name of manager / CEO») se devuelve al leer la ficha, pero
`CompanyApiTools.updateCompany` no lo escribe y `setManager` no se llama en ningún lado: la interfaz
actual muestra el campo editable y el valor se pierde al guardar, sin aviso. Comprobado en la copia
aislada.

**Corrección:** `updateCompany` escribe `manager` junto con correo y teléfono. Prueba
`CompanyApiTest.updateSavesManager` (falla con el código anterior); 383 pruebas del backend en verde.
Propuesto al original como [#118](https://github.com/agstack/inatrace-backend/pull/118) (02.11.2026,
322 pruebas en verde); parche en
`upstream/correcciones/0005-fix-save-the-company-manager-on-profile-update.patch`.

### H27 — Borrar una acción de procesamiento con procesos responde 500 🟡 *(corregido; PR mergeado)*

Apareció al migrar las acciones de procesamiento a la nueva interfaz. También está en el original
(`main` 0a98868). `DELETE /api/chain/processing-action/{id}` hace `em.remove` sin revisar si hay
procesos (`ProcessingOrder`) hechos con la acción: la clave foránea hace fallar el borrado con **500**
(«Cannot delete or update a parent row») y la transacción se revierte. No se pierde nada, pero quien lo
intenta solo ve un error genérico. Las instalaciones sí revisan sus movimientos antes de borrar
(`assertFacilityHasNoBusinessHistory`). Comprobado en la copia aislada con la acción 1, que tiene un
proceso.

**Corrección:** antes de borrar se cuentan los procesos de la acción y, si hay, se responde un error de
validación (400) claro. Prueba `ProcessingActionApiAuthTest.deleteRefusesActionWithProcessingOrders`;
386 pruebas del backend en verde. Propuesto al original como
[#122](https://github.com/agstack/inatrace-backend/pull/122) (02.11.2026, 371 pruebas en verde); parche
en `upstream/correcciones/0007-fix-refuse-to-delete-a-processing-action-that-has-processing-orders.patch`.
La nueva interfaz explica la causa con o sin el arreglo.

### H28 — Borrar un cliente con pedidos, o inexistente, responde 500 🟡 *(corregido; PR mergeado)*

Apareció al migrar los clientes de la empresa a la nueva interfaz. También está en el original (`main`
0a98868). `DELETE /api/company/companyCustomers/{id}` hace `em.remove` sin revisar los pedidos del
cliente (`ProductOrder.customer`, `StockOrder.consumerCompanyCustomer`): con pedidos, la clave foránea
hace fallar el borrado con **500** y se revierte. Y si el id no existe, `em.find` devuelve `null` y la
respuesta es 500 por un NullPointerException. Comprobado en la copia aislada (cliente con 13 pedidos;
id inexistente).

**Corrección:** el id inexistente responde 400 («Invalid Company customer ID», con el mismo
`fetchCompanyCustomer` que ya usan leer y editar) y un cliente con pedidos de producto o de stock,
400 claro. Prueba `CompanyCustomerDeletionTest` (3 casos); 389 pruebas del backend en verde.
Propuesto al original como [#123](https://github.com/agstack/inatrace-backend/pull/123) (02.11.2026,
375 pruebas en verde); parche en
`upstream/correcciones/0008-fix-answer-clear-errors-when-deleting-a-company-customer.patch`.

### H29 — La administración regional puede dar el rol de administración del sistema 🔴 *(corregido; PR #129 integrado al original)*

Apareció al migrar la administración de usuarios a la nueva interfaz. También está en el original
(`main` 825f249). `POST /api/user/admin/execute/{action}` admite a la administración regional y
`UserService.changeUserStatus` solo le niega `DEACTIVATE_USER`: los cambios de rol
(`SET_USER_SYSTEM_ADMIN`, `UNSET_USER_SYSTEM_ADMIN`, `SET/UNSET_USER_REGIONAL_ADMIN`) pasan. El único
control extra (que la persona comparta una empresa con la regional) se salta si la persona no tiene
empresa, y cualquiera puede registrarse sin una. Una regional puede **registrar una segunda cuenta,
confirmarla, activarla y hacerla administración del sistema**, y también quitarle el rol a una
administración del sistema con la que comparta empresa. La interfaz actual solo muestra esas acciones a
la administración del sistema: la regla existía, pero solo del lado del cliente. **Comprobado en la
copia aislada** (03.11.2026): la segunda cuenta quedó como `SYSTEM_ADMIN` y listó todas las
cuentas; después se les quitó el rol y se desactivaron.

**Corrección:** la regional solo puede `CONFIRM_USER_EMAIL` y `ACTIVATE_USER` (lo que necesita para
dar de alta cuentas); el resto responde `UNAUTHORIZED` con el mensaje que ya existía. La ficha de
administración deja de ofrecerle `DEACTIVATE_USER`, que el servicio ya rechazaba. Prueba
`RegionalAdminUserActionTest` (4 casos): las dos de rechazo fallan sin el arreglo (`{"status":"OK"}`)
y pasan con él; 393 pruebas del original en verde con el parche.

**Original:** a pedido de Rolando, por PR (como AgStack pidió con H24): issue
[#128](https://github.com/agstack/inatrace-backend/issues/128) y PR
[#129](https://github.com/agstack/inatrace-backend/pull/129) (03.11.2026, desde el fork reiterstahl,
firmado DCO; 393 pruebas en verde).
**En el contrato:** aplicado, 396 pruebas en verde (2 omitidas); copia aislada con `dev-h29`.

**En la v2:** la administración de usuarios nunca ofrece a la regional cambios de rol ni desactivar,
aunque el backend todavía se los acepte.

### H30 — Borrar una cadena de valor en uso responde 500 🟡 *(corregido; PR #132 integrado al original)*

Apareció al migrar la administración de cadenas de valor a la nueva interfaz. También está en el original
(`main` 825f249). `DELETE /api/chain/value-chain/{id}` hace `em.remove` sin revisar quién usa la
cadena: `CompanyValueChain`, `FacilityValueChain`, `ProcessingActionValueChain` y `Product` la
referencian sin cascada, así que la clave foránea hace fallar el borrado con **500** y se revierte (no
se pierde nada). Comprobado en la copia aislada (03.11.2026) con la cadena 1 (2 empresas, 1 producto,
3 instalaciones). Mismo patrón que H27 y H28.

**Corrección:** antes de borrar se cuentan las empresas, instalaciones, acciones y productos que usan
la cadena; si hay alguno, 400 claro («Cannot delete a value chain that is used by …»). Una cadena sin
uso se sigue borrando con su configuración. Prueba `ValueChainDeletionTest` (2 casos; el de rechazo
falla sin el arreglo). Propuesto al original como
[#132](https://github.com/agstack/inatrace-backend/pull/132) (issue #131, 03.11.2026, firmado DCO,
406 pruebas en verde); parche en
`upstream/correcciones/0012-fix-refuse-to-delete-a-value-chain-that-is-in-use.patch`. **En el contrato:**
aplicado, 398 pruebas en verde (2 omitidas); copia aislada con `dev-h30`.

### H31 — Borrar un elemento de catálogo en uso responde 500 🟡 *(corregido; PR #137 integrado al original el 11.11.2026)*

Apareció al migrar los catálogos (settings/types) a la nueva interfaz. También está en el original
(`main` 4091886). Las rutas de borrado de semiproductos, tipos de producto, tipos de instalación,
unidades de medida y tipos y campos de evidencia hacen `em.remove` sin revisar quién usa el elemento
(cadenas de valor, instalaciones, acciones de procesamiento, órdenes de stock, productos finales,
factores de conversión, parcelas…). La clave foránea hace fallar el borrado con **500** y se revierte
(no se pierde nada). Comprobado en la copia aislada (06.11.2026) con el semiproducto 3 y la unidad 2.
Mismo patrón que H27, H28 y H30, y lo que pide el AGENTS.md propuesto en AgStack (#124): revisar las
FK y responder 400 claro. La v2 ya explica la causa probable.

**Corrección:** ayudante `Queries.isReferenced` y, en cada uno de los seis borrados, la lista de quién
referencia el elemento; si hay alguno, 400 claro («Cannot delete a … that is in use»). Las traducciones
se siguen borrando en cascada. Prueba `CodebookDeletionTest` (el caso de rechazo falla sin el arreglo).
Propuesto al original como [#137](https://github.com/agstack/inatrace-backend/pull/137) (issue #136,
06.11.2026, firmado DCO, sin atribución de IA como pide su AGENTS.md; 416 pruebas en verde); parche
`upstream/correcciones/0013-fix-refuse-to-delete-codebook-entries-that-are-in-use.patch`. **En el
contrato** se suma `ConversionFactor` (entidad propia del fork, también referencia semiproductos) con
su caso de prueba; 401 pruebas en verde (2 omitidas).

**Revisión del PR (11.11.2026).** El revisor (padovan) pidió probar cada referencia por separado (la
prueba solo ejercía la primera, la de la cadena de valor, y una ruta mal escrita más adelante pasaba
inadvertida) y cubrir la carrera entre la verificación y el borrado. Respondido con un segundo commit en
#137, sin reescribir el historial: listas `IN_USE_REFERENCES` en cada servicio, un caso por referencia (24
en el original, 26 en el contrato con `ConversionFactor`), una prueba que compara las listas con las claves
foráneas del esquema, y `Queries.removeUnreferenced` (borrar + `flush`) para que una referencia creada a la
vez también responda 400 y el borrado se revierta entero; `CodebookConcurrentDeletionTest` reproduce la
carrera (sin el `flush` responde 500). 441 pruebas en el original; en el contrato, 493 (2 omitidas).

### H32 — Borrar un tipo de producto lee el id de la consulta 🟡 *(conocido en el original; no se reporta)*

`DELETE /api/product-type/{id}` declara el id en la ruta pero lo lee con `@RequestParam("id")`: solo
funciona con `?id=` además de la ruta. El cliente generado del OpenAPI lo manda así (el spec dice
`query`), por eso la interfaz actual y la v2 funcionan; quien siga la ruta declarada recibe un error.
Comprobado en la copia aislada (06.11.2026). **AgStack ya lo tiene documentado** en
`docs/api-auth-coverage/38-codebooks.md` («Characterized contract finding», también para el GET de
detalle) y pide tratarlo aparte, porque corregirlo cambia el contrato OpenAPI. No se reporta; la v2
manda el id en la ruta y en la consulta, como la interfaz actual, y sirve con o sin la corrección.

### H33 — Activar una moneda puede colgar el pedido 🟠 *(corregido: traído del original)*

Apareció al migrar las monedas a la nueva interfaz. `CurrencyTypeService.updateCurrencies` (se llama al
activar una moneda) consulta exchangeratesapi.io con `WebClient...block()` **sin tiempo límite** y dentro
de la transacción. Si la conexión se cuelga, el pedido no termina nunca y ocupa un hilo del servidor: en
la copia aislada (06.11.2026), dos activaciones quedaron colgadas más de 8 minutos (volcado de hilos:
`Mono.block` en la línea 76) y hubo que reiniciar el backend. Repetirlo agota los hilos. **El original
ya lo corrigió** en el #101 (27.10.2026, `b5d2b87f` y `70342cdb`: tiempo límite configurable y respuestas
parciales del proveedor), después del punto en que se sincronizó el contrato (`19d0ea3`). Corrección
para el contrato: traer esos dos commits del original (no se reporta). La v2 avisa que activar puede
tardar.

**Portado al contrato (06.11.2026):** se trajeron del original los dos commits del #101 (`b5d2b87f`
pruebas del proveedor y tiempo límite, `70342cdb` respuestas parciales), con sus pruebas
(`CurrencyProviderContractTest`, `CurrencyProviderWiringTest`) y la nota `docs/stability/currency-provider.md`.
Propiedades nuevas con valor por defecto (`INAtrace.exchangerate.requestTimeoutMs = 30000`), así que los
despliegues no cambian. 438 pruebas en verde (2 omitidas).

### H34 — La regional edita capas de mapa, certificaciones y factores de cualquier empresa 🟡 *(corregido; código del contrato)*

Apareció al migrar estos catálogos a la nueva interfaz. Son código propio del contrato (H21 y siguientes).
`PUT /api/chain/map-layer`, `PUT /api/chain/certification-type` y `PUT /api/chain/conversion/factors`
admiten a la administración regional y sus servicios no distinguen crear de editar: la regional puede
**cambiar elementos existentes** (por ejemplo, desactivar una capa o un sello de toda la instancia), y en
los factores puede crear o editar uno **de cualquier empresa** (`companyId` libre), no solo de las suyas.
En los catálogos del original, editar lo existente es solo del sistema (regla #38 de AgStack). No es una
escalada de privilegios, pero sí más alcance del previsto. Corrección: rechazar la edición a la regional,
como el resto de los catálogos, y en los factores exigir que la empresa sea suya. La v2 ya aplica la regla
del original (la regional crea pero no edita ni borra).

**Corrección (06.11.2026):** los tres servicios reciben al usuario y rechazan la edición a la regional con
el mismo «Regional admin not authorized!» que el resto de los catálogos; en los factores, además, la
regional solo crea uno de empresa si está inscrita en esa empresa. Prueba `RegionalCatalogEditTest` (3
casos; los dos de rechazo fallan sin el arreglo) y `MapLayerValidationTest` adaptada a la firma nueva.
441 pruebas en verde (2 omitidas). No es para el original: estos catálogos no existen allá.

**Estado en AgStack (03.11.2026, 18:12):** mergeados #112, #113, #116, #117, #118, #119, #122 y #123;
frontend #33 aprobado por padovan (CI verde), falta el merge; #129 (H29) abierto, CI verde, sin revisión;
#132 (H30) abierto el mismo día.

### H10 — Frontend Angular 10 / Node 14 (EOL) 🟠 *(resuelto el 27.11.2026)*
Toolchain fuera de soporte → sin parches de seguridad. Funciona, pero conviene **plan de actualización**
como iniciativa priorizada aparte.

**Resuelto (27.11.2026).** El original llevó su frontend a Angular 22 y Node 26 en la `v3.0.0-rc.2`; el
del contrato se sincronizó con esa versión conservando lo propio (ver «Sincronización con la 3.0.0-rc.2»).

### H11 — Discrepancia de versión de MySQL 🟡
README del backend pide MySQL **8.4.6**; `backend/ci/docker-compose.yml` usa **8.0.26**. Alinear al valor del
seteo definitivo por institución (relevante para el Hito 2).

---

### H35 — Un productor con la dirección incompleta rompe la lista y la exportación de productores 🟡 *(corregido; PR #143 integrado al original el 11.11.2026)*

Apareció al cargar datos sintéticos en la copia aislada (07.11.2026). También está en el original
(`main` 99a1ba6), con el mismo código. Son tres fallas del mismo origen; en todas el usuario solo ve un
500 genérico:

1. **La exportación de productores falla para toda la empresa.** La API acepta un productor sin
   dirección o sin género (responde 200), pero desde ese momento `exportFarmerData` da 500:
   `fillFarmersExcelData` lee la dirección y el género sin revisar. Comprobado en la copia aislada: con
   un productor sin dirección, y luego con otro sin género, la exportación dio 500 hasta borrarlo.
2. **Un productor guardado sin país rompe la lista, la ficha y la exportación.** `CountryMapper` lee
   el país sin revisar, así que un solo registro así hace fallar el listado de productores de toda la
   empresa. En la base copiada de la instancia de referencia había 5 productores sin país.
3. **El alta o la edición con una dirección sin país da 500** al armar la respuesta (la transacción
   se revierte; no se guarda nada).

No es de seguridad (se envía por PR). Las interfaces (Angular y la v2) exigen el país, así que se llega
con datos viejos o con clientes de la API.

**Corrección:** `CountryMapper` devuelve null si falta el país (como ya hacía `CommonApiTools`), la
exportación deja celdas vacías y el alta responde 400 «The address needs a country». **En el contrato**
la edición conserva el criterio de H16 (una dirección sin país conserva el país guardado) y solo se
rechaza si no hay ninguno que conservar. Tres casos en `FarmerAndPlotApiTest` (fallan sin el arreglo) y
uno que exige `@Transactional` en el alta y la edición: en la primera versión el método auxiliar quedó
entre la anotación y `addUserCustomer`, el alta perdió su transacción y las pruebas no lo vieron (corren
dentro de una); lo detectó la copia aislada. 467 pruebas en verde (2 omitidas). Propuesto al original como
[#143](https://github.com/agstack/inatrace-backend/pull/143) (issue #142, 08.11.2026, firmado DCO, sin
atribución de IA; 419 pruebas en verde; dos commits: el segundo corrige la misma anotación desplazada); allí la edición siempre exige el país, porque el original lo lee
sin revisar. Parche `upstream/correcciones/0014-fix-keep-the-farmer-list-and-export-working-with-incomplete-addresses.patch`.

Quedan anotados, sin tocar: la exportación GeoJSON de productores falla con una parcela sin
coordenadas, la escritura de instalaciones lee el país sin revisar y la oferta a Beyco lee el país del
productor sin revisar (`BeycoOrderService`).

### H36 — La administración de una empresa puede entrar a cualquier otra fusionándolas 🔴 *(corregido; integrado al original como `11a12506` el 19.11.2026)*

Apareció al revisar el código para el borrador de política de roles que pidió el issue #168 del
original. También está en el original (`main` b6073264); el código es de 2021 (`mergeToCompany`) y
2023 (`executeAction`), no de cambios nuestros. `POST /api/company/execute/MERGE_TO_COMPANY` solo exige
ser admin de la empresa que se fusiona; de la empresa destino (`otherCompanyId`) solo se revisa que esté
activa. Al fusionar, todos los miembros pasan a la destino: **la administración de cualquier empresa
(por ejemplo, la de una cooperativa) puede entrar a cualquier otra empresa activa** y ver y cambiar sus
productores, parcelas, stock y pagos. **Comprobado en la copia aislada** (14.11.2026): una cuenta común,
admin solo de una empresa temporal, recibía 403 al ver la Exportadora; tras fusionar, 200 en su ficha y
en la lista de productores. Se le quitó la membresía y se desactivó la cuenta.

**Corrección:** salvo la administración del sistema, para fusionar hay que ser admin también de la
empresa destino (quien administra las dos puede seguir consolidando duplicados). Cuatro casos en
`CompanyApiTest`; los dos de rechazo fallan sin el arreglo. **Es de seguridad:** se
reportó al original por correo privado, como pide su `SECURITY.md`, con el parche (488 pruebas en
verde). Ya está en el original (`11a12506`).

**Integrado (19.11.2026).** El original lo integró tal cual en `main` como `11a12506` (autor Rolando QR,
fecha del commit 14.11.2026) y salió en la `v3.0.0-rc.2`, cuyas notas lo listan en «Security and access
control». La fila de fusión se sumó al borrador de política de roles (PR #169, actualizado al 20.11.2026).

### H37 — Buscar productores sin `searchBy` responde 500 🟡 *(integrado al original: #198)*

`GET /api/company/userCustomers/{companyId}/{type}` hace un `switch` sobre `searchBy` cuando llega una
búsqueda. Sin `searchBy` el `switch` recibe `null` y la lista responde 500; un valor desconocido ignoraba
la búsqueda sin avisar. También en el original (`main` 2e9a567e). Comprobado en la demo: 500 sin
`searchBy`, 200 con `BY_NAME`. **Corrección:** ambos casos buscan por nombre o apellido, como
`BY_NAME_AND_SURNAME`. Prueba en `FarmerAndPlotApiTest`; falla sin el arreglo.

### H38 — Guardar una instalación sin país o sin tipo responde 500 🟡 *(integrado al original: #199)*

`FacilityService` lee la ubicación, la dirección, el país y el tipo de la petición sin comprobarlos, así
que guardar una instalación sin ellos respondía 500 (comprobado en la demo). También en el original.
**Corrección:** responde 400 (`Facility country is required` / `Facility type is required`) después del
control de permisos y antes de escribir nada. Prueba en `FacilityApiAuthTest`. En el original además los
campos de Beyco fallaban con instalaciones sin país (el contrato ya lo había corregido en H15); el PR #199
lo resuelve allá, con su prueba, y la misma prueba queda en el contrato.

### H39 — Una parcela del GIS pierde su código externo al crear el productor 🟠 *(corregido; código propio)*

El código externo (`Plot.externalId`) une la parcela con el GIS de la institución y evita traerla dos veces.
Solo se guardaba al **editar** un productor: al darlo de alta con sus parcelas, o al agregar una parcela
suelta por la API, quedaba vacío y la misma parcela se volvía a ofrecer. Afecta a las dos interfaces. Se
encontró el 03.12.2026 al probar la importación desde la v2 contra un ArcGIS simulado. **Corrección:** se
guarda en las tres vías. Prueba en `FarmerAndPlotApiTest`; falla sin el arreglo.

**Pendiente para cuando se conecte el GIS de ANACAFÉ** (`ArcGisPlotGeometryProvider`): un polígono con
varias partes se guarda solo con la primera, los puntos se ignoran, y una falla del servicio se ve igual
que «no hay parcelas».

### H40 — El despliegue no podía enviar correos ni levantar la interfaz anterior 🔴 *(corregido; código propio)*

Encontrado el 04.12.2026 al preparar la instancia de FEDECOVERA. `deploy/base` afectaba a las tres instituciones:

- **Correo:** no pasaba al backend usuario, clave ni cifrado del SMTP, el remitente ni el encendido del envío
  (apagado por defecto). Nadie recibía la activación de su cuenta ni la clave nueva.
- **Enlaces:** los de los correos y el del QR de las etiquetas en PDF apuntaban a `localhost:4200`.
- **Interfaz anterior:** su nginx busca al backend como `inatrace-be`, nombre que `deploy/base` no definía.

Comprobado con una instalación limpia (MySQL vacío, SMTP con usuario, clave y STARTTLS en el 2525): registro,
aviso a la administración y clave olvidada llegan con enlaces al dominio público.
- **Actualizaciones:** al recrear solo el backend, los nginx seguían llamando a su dirección anterior y respondían
  502. Ahora reinician con él (`depends_on … restart: true`).

### H41 — Guardar dos veces un productor repetía sus parcelas y certificaciones 🟠 *(corregido; el original tiene el mismo código)*

Encontrado el 04.12.2026 al probar el alta desde Coffee Search. Al crear o editar un productor, la respuesta traía
las parcelas y certificaciones nuevas **sin `id`**, porque se armaba antes de escribir en la base. Si la interfaz
guardaba esa misma respuesta, el backend las tomaba por nuevas: las reemplazaba por otras, con otro registro de GeoID.

**Corrección:** escribir antes de armar la respuesta en `addUserCustomer` y `updateUserCustomer`. Prueba:
`FarmerAndPlotApiTest.savedFarmerReturnsTheIdsOfWhatItCreated`, que falla sin el cambio. La interfaz nueva vuelve a
leer la ficha si algo llega sin `id`, así también funciona con un INATrace estándar.

### H42 — El cálculo de conversiones ignoraba la unidad de medida 🟠 *(corregido; código propio)*

`ConversionService.estimate` multiplicaba la cantidad por el factor sin mirar en qué unidad se mide
cada producto. Con las dos en kilos el resultado era correcto; entrando en quintales y saliendo en
sacos de 69 kg, no. Ahora el factor es por peso y se convierte con el peso de cada unidad. Si a alguna
le falta el peso, se toman como la misma, igual que antes.

Ninguna pantalla usaba todavía este cálculo, así que no hay datos guardados que revisar.

### H43 — Del GIS solo llegaba el primer terreno de una parcela, y los puntos no llegaban 🟠 *(corregido; código propio)*

ArcGIS entrega un polígono de varias partes como una lista de anillos donde se mezclan contornos y agujeros. El
adaptador se quedaba con el primero: los demás terrenos se perdían sin aviso. En el servicio público de Esri, Rhode
Island tiene tres anillos y solo se leía uno. Además, una capa de puntos llegaba sin ubicación, y si varios registros
compartían código la interfaz nueva daba todos por traídos al traer uno.

**Corrección:** una parcela por terreno (`ArcGisGeometry`). Los agujeros se reconocen por contención, no por el orden
ni por el sentido de giro, que no todos los servicios respetan. El primer terreno conserva el código y los demás llevan
su número (`UP-1#2`). Se leen puntos y, si se configura `ARCGIS_PLOT_AREA_FIELD`, la superficie.

### H44 — Al cambiar el contorno de una parcela se conservaba el GeoID anterior 🔴 *(corregido; el original tiene el mismo código)*

El GeoID identifica un polígono. Al editar una parcela, el backend solo pedía uno cuando no tenía: si se corregía el
contorno, la parcela quedaba con el GeoID del terreno viejo. Ese GeoID es el que se verifica en Whisp y el que se
exporta, así que la debida diligencia podía hacerse sobre otra superficie. Encontrado el 29.12.2026 al preparar la
actualización de productores desde el GIS.

**Corrección:** si el contorno cambió (`CompanyService.contorno`), se borra el GeoID y se pide el del nuevo. Si AgStack
no responde, la parcela queda sin GeoID y se vuelve a pedir al guardar: es mejor que uno equivocado. Guardar sin tocar
el contorno no cambia nada. Prueba: `FarmerAndPlotApiTest.geoIdFollowsThePlotBoundary`.

**Datos anteriores:** una parcela cuyo contorno se editó antes de esta corrección puede tener el GeoID viejo, y la base
no guarda con qué contorno se pidió. Conviene volver a pedir los de las parcelas editadas.

## Traído del original después de la sincronización (07.11.2026)

El contrato se sincronizó con el original en `19d0ea3` (29.10.2026). Desde entonces, AgStack sumó arreglos
de otras personas que el contrato no tenía. Se trajeron los que corrigen fallas reales; se dejaron fuera los
que solo agregan pruebas o herramientas (presupuestos de consultas SQL, piloto de pruebas de mutación,
camino de actualización de la base #88), que se pueden sumar más adelante.

| Original | Qué corrige | Commit en el contrato |
|---|---|---|
| backend #120 (`da0b8b7`, `1721e72`) | Importar una planilla de productores inválida respondía 500; ahora 400 con un mensaje claro | `4bb2db2` |
| backend #110 (`32f4781`, `73999c3`) | La exportación de entregas hacía más consultas cuanto más entregas había, y fallaba con entregas incompletas | `c2093ad` |
| backend #100 (`21f80ae`) | Las fallas de Beyco (token inválido, respuesta vacía, red) respondían 500; ahora 503 con mensaje, y tiempos límite configurables (30 s por defecto) | `bc80607` |
| frontend #5 (`07c2f0b`, `9a22aad`, `a7af551`, `5c5432e`, `9becbda`) | La vitrina dejaba el recorrido vacío si la etiqueta no tenía historial; el mapa quedaba en blanco sin token de Mapbox o con el token rechazado; sin clave de Google Maps aparecía un diálogo de error | `eced3df` |
| frontend #32 (`29b0fd4`) | Una falla de Beyco daba la oferta por creada | `c2c6201` |

El componente del mapa se fusionó a mano con las capas del catálogo (D2). Se trajo además la base de pruebas
del frontend del original (`npm run test:ci`), y el aviso del mapa y el control de capas quedaron traducidos
al español. Pruebas: 463 del backend (2 omitidas) y 17 nuevas del frontend, en verde; la compilación de
producción del frontend pasa.

## Sincronización con la 3.0.0-rc.2 (27.11.2026)

El contrato se puso al día con la `v3.0.0-rc.2` del original (19.11.2026), en `main` desde el 27.11.2026:

- **Backend** (111 commits del original desde `19d0ea3`): Spring Boot 4.1, Java 25, PostgreSQL opcional
  (`DB_VENDOR`), importación de parcelas con geodatos y decisión de duplicados, y los arreglos que el
  contrato no tenía (#165 QR y stock consistentes, #167 exportación sin coordenadas, #145 exportación en
  alemán). Se conservó lo propio: capas, sellos, factores, GIS/ArcGIS, Coffee Search, integraciones y H16.
  793 pruebas en verde.
- **Frontend** (78 commits desde `d3bd3153`): Angular 22 y Node 26 (cierra H10), con lo propio reaplicado
  sobre la sintaxis nueva de plantillas. 183 pruebas unitarias en verde.
- **Imágenes sin privilegios:** el backend corre como `inatrace` y el frontend como `nginx` en el puerto
  8080. El despliegue entrega solo los volúmenes existentes al usuario nuevo (servicio `permisos`).
- **Ajustes encontrados al sincronizar:** H2 vuelve al contenido del original (ver H2); la colección de
  parcelas de origen del lote lleva `@BatchSize` (una consulta por página en las listas); los componentes
  propios del frontend necesitaban `standalone: false` y detección de cambios explícita para Angular 22;
  la actualización automática de tipos de cambio queda apagada por defecto (`CURRENCY_AUTOUPDATE_ENABLED`).

## Traído del original después de la 3.0.0-rc.2 (03.12.2026)

El original no publicó otra versión, pero sumó 21 cambios en su rama principal hasta `5b819e61` (02.12.2026). Se
trajeron todos; H37 y H38 ya estaban. Lo que cambia para quien usa la aplicación:

| Original | Qué aporta |
|---|---|
| #48 | El GeoJSON de un lote trae una figura por parcela, con productor, parcela, país, lugar y área (antes, una sola figura sin datos) |
| #202 | La administración de una empresa busca una cuenta activa por su correo exacto para sumarla |
| #185, #188 | Se rechazan coordenadas fuera de rango al subir geodatos y al crear o editar productores y parcelas |
| #193 | El servidor exige las evidencias obligatorias de cada procesamiento, no solo la pantalla |
| #203, #177, #179 | Pagos sin orden y geodatos sin cultivo responden 400; el total pagado vuelve en la respuesta |
| frontend #75 | Las listas de pagos se filtran por el tipo registrado (`paymentType`) |
| #194, #92 | Estados propios: `PRODUCT_ASSOCIATION_REQUIRED` (400) y `CONFLICT` (409) para cambios simultáneos |
| #175 | Coordenadas de 170 países para centrar los mapas (migración que corre sola) |

Conflictos: `BeycoOrderService` (queda la versión del original, equivalente a la nuestra) y `CompanyService` (se
conserva H16 junto con la validación nueva de coordenadas). Batería completa: 901 pruebas en verde.

## Traído del original hasta su rama principal del 08.12.2026 (incluye la 3.0.0-rc.3)

El contrato quedó al día con la rama principal del original:
- backend `93a2d50f`, del 08.12.2026: 10 cambios
- frontend `2334e644`, del 04.12.2026: 15 cambios

Las dos incluyen la `v3.0.0-rc.3`. Cada cambio entra como un commit propio, con su autor y su mensaje originales.

| Original | Qué aporta |
|---|---|
| backend #209 | Altas de productores y parcelas idempotentes: si se pierde la respuesta de una sincronización sin conexión, el reintento no duplica |
| backend #207 | La exportación de productores agrupa sus consultas y ya no crece con cada productor |
| backend #218 | El límite de cantidad usada también se controla al editar una orden de procesamiento |
| backend #229 | Los documentos Word con HTML incrustado ya no se cuelgan al generarse |
| frontend #57 | El mapa de parcelas se centra en el productor, y el pin guarda la longitud correcta (antes guardaba la latitud dos veces) |
| frontend #68, #70 | Las parcelas válidas se ven aunque otras tengan coordenadas inválidas (con aviso); el GeoID muestra su estado al actualizarse |
| frontend #13, #59, #18 | Entregas: muestra qué campos impiden guardar y el saldo abierto guardado, y recuerda la planta elegida |
| frontend #75, #78 | Pagos: listas con el tipo registrado y totales separados por moneda |
| frontend #14, #72, #194 | Administración: sumar usuarios existentes a una empresa, explicación de la visibilidad de proveedores y error claro al faltar la asociación de producto |
| frontend #55, #61, #63 | Doble clic en el mapa sin crear puntos, horas en formato de 24 horas y aviso cuando el mapa de origen no está disponible |

Además llegan pruebas y documentación del original: #213, #215, #221, #222, #225 y #226.

**Conflictos, todos resueltos conservando lo de las dos partes:**
- `Plot`: queda `externalId` (GIS del contrato) junto a `clientRequestId` (idempotencia del original).
- `CompanyService`: la idempotencia del original va antes de la validación de país del contrato (H16).
- `plots-form`: se conserva la protección de H13 y se adopta el centrado nuevo.
- Mapa:
  - quedan el control de capas del catálogo y el aviso de parcelas ocultas
  - el aviso se centró arriba para no tapar el control
  - se mantienen los textos de las dos partes
- Prueba nueva de `PlotsFormComponent`: se le pasa el `GisService` del contrato.
- La instantánea del esquema se regeneró; solo se corren las posiciones de las columnas de `Plot`.

**Pruebas:**

| Parte | Resultado |
|---|---|
| Backend | 964 pruebas en verde (4 omitidas) |
| Frontend | 266 pruebas en verde |
| Build de producción del frontend | correcto |

## Cómo se usan estos hallazgos en el contrato

- **Hito 4 (soporte correctivo):** H1–H5 son incidencias con diagnóstico y corrección documentados.
- **Hito 5 (co-creación con AGEXPORT):** H6–H7 (AgStack/EUDR) son el eje de las mejoras a priorizar.
- **Hito 6 (integraciones/mejoras):** H6–H7 acotadas dentro del tope de 25 días.
- **Hito 2/3 (documentación y seteo):** H1–H3, H10–H11 alimentan la guía de instalación por escenario.
- **Contribución upstream:** H2, H3 (y H4–H6) son fixes limpios candidatos a PR al proyecto AgStack/INATrace.
- **Seguridad:** H17, H18 y H36 se reportaron por el canal privado del original, como pide su `SECURITY.md`; H24 se consultó en privado y el original pidió enviarlo como PR (#119 y frontend #33). Los cuatro están integrados.

## Traído del original hasta la versión final 3.0.0 (16.12.2026)

El 14.12.2026 el original publicó la **3.0.0**, la primera versión final de la línea 3.0.
- backend: `81a074d5` (`v3.0.0`), 8 cambios nuevos desde la sincronización del 08.12
- frontend: `2334e644`, el mismo commit que la `v3.0.0-rc.3`, ya integrado el 08.12; no hay nada nuevo

Cada cambio entra como un commit propio, con su autor y su mensaje originales. No hay migraciones
nuevas: la única de la 3.0.0 (`Add Client Request Id`, #209) ya estaba. `application.properties` no cambia.

| Original | Qué aporta |
|---|---|
| backend #235 | Bloquea la fila de la empresa sin cargar todo su grafo (evita errores 500 en `confirm-plots` y `create-separate` con PostgreSQL) |
| backend #237 | Detecta productores duplicados igual en MySQL y en PostgreSQL |
| backend #243 | Los textos de las exportaciones se leen como UTF-8 (las etiquetas en español y alemán ya no salen con caracteres raros) |
| backend #247, #245, #246 | Documentos Word: sin el texto de relleno cuando el valor está vacío, enlaces que siguen siendo enlaces y valores de varias líneas completos |
| backend #189 | Spring Boot 4.1.3 |
| backend #168 | Primera política de acceso escrita (`docs/access-policy.md`), para revisión |

Sin conflictos. Las diferencias del contrato con el original quedaron idénticas antes y después
(mismos archivos, mismas líneas). Los parches se aplicaron con `git am --keep-cr`: varios archivos del
original usan CRLF y sin esa opción no entran.

