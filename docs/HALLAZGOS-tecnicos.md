# INATrace — Compendio de hallazgos técnicos

> Consultoría GIZ · daBio TraDe · G-011317-007.
> Hallazgos detectados al clonar, comprender y **levantar** la plataforma (backend + frontend + móvil)
> sobre una instalación limpia. Material para la **co-creación (Hito 5)**, el **soporte correctivo (Hito 4)**
> y candidatos a **contribuir upstream / a la instancia de AGEXPORT**.
>
> Severidad: 🔴 crítico · 🟠 medio · 🟡 bajo.

## Resumen

| # | Hallazgo | Componente | Severidad | Estado |
|---|----------|-----------|-----------|--------|
| H1 | Falta el bean `JavaMailSender` en arranque | Backend | 🟠 | Mitigado (config) |
| H2 | Migraciones SQL 2023 rompen instalación limpia (`DROP` de columnas inexistentes) | Backend / Flyway | 🔴 | Corregido |
| H3 | `JpaMigrationResolver` no resuelve las migraciones Java → no se siembran datos base | Backend / Flyway | 🔴 | Corregido (parche 1 línea) |
| H4 | NPE al crear parcela si `crop` es null (sin validación) | Backend | 🟠 | Reportado |
| H5 | Varios endpoints "create" lanzan NPE con payload mínimo (producto, cadena de valor) | Backend / API | 🟠 | Reportado |
| H6 | Integración AgStack: **falla silenciosa** y **deshabilitada por defecto** | Backend / AgStack | 🔴 | Reportado (Hito 6) |
| H7 | Sin registro por lote de GeoID en import masivo de farmers | Backend / AgStack | 🔴 | Reportado (Hito 6) |
| H8 | Repo de blockchain incompleto (falta el compose de la red principal) | Blockchain | 🟠 | Reportado |
| H9 | Lista de farmers en el frontend muestra filas en blanco (data/API correctos) | Frontend | 🟡 | **Corregido** |
| H10 | Frontend en Angular 10 / Node 14 (EOL, sin parches de seguridad) | Frontend | 🟠 | Reportado |
| H11 | Discrepancia de versión de MySQL (README 8.4.6 vs ci 8.0.26) | Infra | 🟡 | Reportado |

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
`POST /api/product/create` y `PUT /api/chain/value-chain` lanzan `NullPointerException` cuando el request no
trae los sub-objetos que el formulario del frontend siempre envía (p. ej. product persiste
`process/settings/journey/B2C` que quedan null).
**Impacto:** dificulta automatización/integración por API. **Sugerencia:** inicializar sub-entidades o
validar y devolver errores explícitos.

### H6 — AgStack: falla silenciosa + deshabilitada por defecto 🔴 *(Hito 6)*
`AgStackClientService`/`generatePlotGeoID` capturan cualquier excepción y **devuelven null** (el GeoID no se
genera y nadie se entera). Además, la config `INATrace.agstack.*` viene **vacía** → integración inactiva en
la mayoría de despliegues. *(Ver `NOTAS-HITO6-agstack-eudr.md`; el flujo funciona al habilitarlo — probado
con un Asset Registry mock.)*
**Sugerencia:** feature flag `assetRegistry.enabled`, estado de error visible, reintentos.

### H7 — Sin registro por lote de GeoID en import de farmers 🔴 *(Hito 6)*
La importación masiva de productores (Excel) **no registra los polígonos** en el Asset Registry → los
farmers importados quedan sin GeoID hasta refrescar uno por uno. Alto impacto para AGEXPORT.

### H8 — Repo de blockchain incompleto 🟠
`inatrace-coffee-network` apunta a **Hyperledger Fabric 2.1** (2 orgs), pero **falta el `docker-compose.yaml`
de la red principal** que menciona el README (solo hay `base.yaml` sin usar y una red dev-mode con imágenes
sin tag). No es desplegable directamente. *(Ver `NOTAS-FASE5-blockchain.md`.)* Es **opcional** (el backend no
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

### H10 — Frontend Angular 10 / Node 14 (EOL) 🟠
Toolchain fuera de soporte → sin parches de seguridad. Funciona, pero conviene **plan de actualización**
como iniciativa priorizada aparte (no dentro de los 48 días sin acuerdo de GIZ). *(Ver
`RESUMEN-FASE1-comprension.md`.)*

### H11 — Discrepancia de versión de MySQL 🟡
README del backend pide MySQL **8.4.6**; `backend/ci/docker-compose.yml` usa **8.0.26**. Alinear al valor del
seteo definitivo por institución (relevante para el Hito 2).

---

## Cómo se usan estos hallazgos en el contrato

- **Hito 4 (soporte correctivo):** H1–H5 son incidencias con diagnóstico y corrección documentados.
- **Hito 5 (co-creación con AGEXPORT):** H6–H7 (AgStack/EUDR) son el eje de las mejoras a priorizar.
- **Hito 6 (integraciones/mejoras):** H6–H7 acotadas dentro del tope de 25 días.
- **Hito 2/3 (documentación y seteo):** H1–H3, H10–H11 alimentan la guía de instalación por escenario.
- **Contribución upstream:** H2, H3 (y H4–H6) son fixes limpios candidatos a PR al proyecto AgStack/INATrace.
