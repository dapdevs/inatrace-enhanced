# Marca de ANACAFÉ en la interfaz nueva

Colocar acá `logo.svg` (o `.png`) y, si existe, `logo-oscuro.svg` para el tema oscuro. En el `.env`:

```bash
MARCA_LOGO=/v2/marca/logo.svg
MARCA_LOGO_OSCURO=/v2/marca/logo-oscuro.svg
```

No hace falta reconstruir la imagen: se leen al arrancar.

## Aviso de cooperación, logos y enlaces

Copiar `institucion.ejemplo.json` como `institucion.json`, completarlo y poner en el `.env`
`MARCA_INSTITUCION=/v2/marca/institucion.json`. Los logos se muestran en el orden de la lista. Con
`"vitrina": true` también aparecen en la página pública de los QR. **Los textos legales los definen GIZ y ANACAFÉ.**
