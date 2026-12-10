# FEDECOVERA en Coolify

Las dos interfaces en el mismo dominio: la anterior en `/` y la nueva en `/v2/`. El servidor solo
baja imágenes; no necesita acceso a este repositorio.

**Servidor:** Ubuntu 24.04 con 4 vCPU y 8 GB (recomendado). Medido sobre una base vacía: backend
655 MB y MySQL 510 MB, más lo que usa Coolify.

## Instalación

1. **Firewall de DigitalOcean.** Entrada: 80 y 443 para todos; 22 solo desde la VPN o una IP fija. El 8000,
   el 6001 y el 6002 solo durante la instalación de Coolify: se cierran cuando el panel ya responde
   por su dominio. Salida: todo permitido.
2. **Coolify**, con el panel en el dominio de administración.
3. **Acceso a las imágenes** (*Registries*, `ghcr.io`): usuario y token `read:packages` de una cuenta
   exclusiva, con lectura solo de `inatrace-backend` e `inatrace-frontend`. No usar el token de una
   persona: GitHub no permite limitarlo a un paquete.
4. **MySQL 8.4** como recurso aparte, sin puerto público.
5. **INATrace:** nuevo recurso *Docker Compose Empty* con el contenido de [`coolify.yml`](coolify.yml).
   - Cargar las variables de [`.env.example`](.env.example). `DB_HOST` es el host interno del MySQL.
   - Activar **Connect To Predefined Network**, para llegar al MySQL.
   - Dominio de `proxy`: `https://inatrace.fedecovera.com:8080` (el 8080 es el puerto interno).
6. **Primera cuenta.** Registrarse en `/v2/registro` y darle el rol en la terminal del MySQL:

   ```sql
   UPDATE User SET role='SYSTEM_ADMIN', status='ACTIVE' WHERE email='correo@de.la.cuenta';
   ```

   Las demás cuentas se administran desde la interfaz.
6b. **Logo en la interfaz nueva.** Copiar `logo.png` y `logo-oscuro.png` a la carpeta `marca` del
   recurso en el servidor (`/data/coolify/applications/<uuid>/marca/`) y dejar
   `MARCA_LOGO=/v2/marca/logo.png` y `MARCA_LOGO_OSCURO=/v2/marca/logo-oscuro.png`. La carpeta no se
   borra al redesplegar. La interfaz clásica no cambia.
7. **Respaldos a R2:** el MySQL y los volúmenes `files` y `documents` (fotos y adjuntos). Probar una
   restauración antes de cargar datos reales: Coolify no restaura los volúmenes desde el panel.
8. **Beszel** desde el catálogo. Al agregar el servidor, el host es `/beszel_socket/beszel.sock`.
   Crear para FEDECOVERA un usuario de solo lectura y compartirle el servidor.

## Comprobación antes de entregar

- `/` y `/v2/` abren, y una cuenta entra en las dos.
- Pedir «olvidé mi clave»: el correo llega y su enlace abre el dominio público.
- Subir una foto, reiniciar el recurso y verla otra vez.
- Generar un QR y abrirlo desde un teléfono.

## Quedarse solo con la interfaz nueva

`ANGULAR=no`, `QR_A_V2=si`, `RUTA_CORREOS=/v2` y `URL_ANTERIOR` vacía; después, volver a desplegar. Las
direcciones y los QR anteriores pasan a la nueva. Para volver atrás, se restauran los valores.

## Al cambiar el despliegue base

`deploy/generar-coolify.sh fedecovera` vuelve a armar `coolify.yml`.
