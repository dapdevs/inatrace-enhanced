# Sabor: AGEXPORT

Todo lo que se coloque en `src/` de esta carpeta **sobrescribe** el `src/` del frontend
justo antes de compilar. Así se personaliza la instancia **sin bifurcar el código**.

## Qué colocar acá

| Archivo | Para qué |
|---------|----------|
| `src/_variables.scss` | Colores del tema (`$theme-primary`, `$theme-secondary`, `$secondary`…) |
| `src/app/shared-services/theme.service.ts` | Mismos colores para gráficos y elementos dinámicos |
| `src/assets/…` | Logo, favicon e imágenes institucionales |

> ⚠️ Los colores del tema se compilan (Angular 10 no usa CSS custom properties), por eso el
> sabor se aplica en **build**, no en runtime. La configuración funcional (URLs, tokens de
> mapas) sí es runtime vía `env.js`.

## Cómo activarlo

1. Copiar `src/_variables.scss.example` a `src/_variables.scss` y poner los colores reales
   del manual de marca de AGEXPORT.
2. Dejar el logo y el favicon en `src/assets/`.
3. Reconstruir solo este sabor; el otro no se toca.

**Estado actual:** pendiente de recibir el manual de marca de AGEXPORT. Mientras tanto, este sabor
compila con el tema por defecto de INATrace.
