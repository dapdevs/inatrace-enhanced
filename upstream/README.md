# Paquete para el proyecto original

Correcciones que **no son adaptaciones nuestras** sino defectos de INATrace, listas para
proponer a [`agstack/inatrace-frontend`](https://github.com/agstack/inatrace-frontend) y
[`agstack/inatrace-backend`](https://github.com/agstack/inatrace-backend).

> Autorizado por GIZ el **08.09.2026**. La propiedad de los resultados es de GIZ conforme al
> contrato; INATrace es MPL-2.0.

---

## Qué contiene

| Parche | Repositorio | Archivos |
|--------|-------------|----------|
| `frontend-0001-null-safety-for-records-without-address.patch` | inatrace-frontend | 8 |
| `backend-0001-clean-install-and-null-safety.patch` | inatrace-backend | 2 |

Ambos **aplican limpiamente** sobre la rama por defecto de cada repositorio, verificado con
`git apply --check` el 08.09.2026.

## Cómo aplicarlos

```bash
# Por cada repositorio, sobre un fork propio
git clone https://github.com/<tu-cuenta>/inatrace-frontend.git
cd inatrace-frontend
git checkout -b fix/null-safety-records-without-address
git apply ../patches/frontend-0001-null-safety-for-records-without-address.patch
git commit -am "Fix null safety for records without an address"
```

El texto para la descripción del PR está en [`PR-frontend.md`](PR-frontend.md) y
[`PR-backend.md`](PR-backend.md).

---

## Qué se dejó fuera, y por qué

**Todo lo que es adaptación del encargo.** Catálogo de capas, integraciones con ArcGIS y
Coffee Search, sabores por institución, relación lote–parcela, conversiones, sellos, productos
de marca propia y el despliegue. Nada de eso es un defecto de INATrace: son funcionalidades
para un proyecto concreto, y proponerlas sin que nadie las haya pedido sería ruido.

**La externalización de la clave de firma JWT.** Es una corrección de seguridad real —la clave
venía escrita en `application.properties`, es decir, publicada— pero comunicarla en un PR
público equivale a señalar el problema antes de que exista el arreglo. Corresponde plantearlo
primero en privado a quienes mantienen el proyecto. Ver la nota al final.

**Las migraciones SQL de 2023 neutralizadas.** Nuestra solución sirve para instalaciones
nuevas, pero desactivar migraciones podría romper instalaciones existentes que dependan de
ellas. El diagnóstico es útil; la solución concreta debe decidirla quien conozca el histórico
de despliegues. Se propone como **incidencia**, no como parche.

**El hallazgo del mapa** (cambiar de vista borra los polígonos de las parcelas). Está
diagnosticado pero sin corregir: rehacer las parcelas exige volver a ejecutar la carga
completa, que también crea marcadores, con riesgo de duplicarlos. Se propone como incidencia.

---

## Cómo presentar lo que no va como parche

### Incidencias sugeridas

1. **Las migraciones SQL de 2023 impiden arrancar sobre una base de datos nueva.** Veinte
   parches hacen `DROP` de columnas y tablas que las entidades actuales ya no declaran.
2. **Cambiar la vista del mapa descarta los polígonos de las parcelas.** `setStyle()` elimina
   las capas añadidas a mano y el componente solo las pinta en el evento `load`, que ocurre una
   vez.

### Aviso privado, no público

La clave de firma de los tokens está escrita en `application.properties` y por lo tanto
publicada en el repositorio, compartida por toda instalación que no la cambie. Conviene
escribir a quienes mantienen el proyecto **por correo**, ofreciendo el arreglo ya preparado
—leerla de una variable de entorno y fallar al arrancar si falta—, y publicarlo cuando ellos
tengan lista una versión corregida.

---

## Contexto de los parches

El del frontend no son ocho arreglos sueltos: es **una sola asunción no verificada**. El modelo
permite registros sin dirección, pero buena parte de la interfaz da por hecho que la tienen.
La misma causa rompe las listas de productores y acopiadores, el editor de parcelas, la ficha
de edición y la importación.

Se detectó porque los datos con que trabajamos venían sin dirección —productores importados de
un sistema anterior—, algo que en una instalación con datos completos no aparece nunca.

El detalle técnico de cada caso está en
[`../docs/HALLAZGOS-tecnicos.md`](../docs/HALLAZGOS-tecnicos.md).
