# Biblioteca Lemons

Proyecto de Taller I. Incluye una web de gestión bibliotecaria y una app Ionic para consultar préstamos.

## Ejecutar

Requisitos: Java 25, Maven, PostgreSQL 18, Node.js 24 y pnpm.

1. Crea la base «biblioteca» en PostgreSQL con un usuario propietario.
2. En PowerShell abre «Biblioteca Web» y ejecuta `.\iniciar-backend.ps1`. Introduce las credenciales de PostgreSQL. En una base nueva, indica una contraseña de al menos 12 caracteres para crear la cuenta inicial `bibliotecario`. Las tablas se crean al iniciar.
3. En otra terminal abre `Biblioteca Web/frontend` o `Biblioteca Movil` y ejecuta:

   ```powershell
   pnpm install --frozen-lockfile
   pnpm start
   ```
4. Abre [Biblioteca Web](http://localhost:4200) o [Biblioteca Móvil](http://localhost:8100). Ambas usan la API en el puerto 8080.

## Ejemplo de cuentas

| Usuario de la aplicación | Roles de ejemplo | Cómo crearlo |
| --- | --- | --- |
| `bibliotecario` | ADMINISTRADOR y LECTOR | Indica una contraseña nueva al iniciar el backend por primera vez. |
| `admin_ejemplo` | ADMINISTRADOR y LECTOR | Crea el acceso en Gestión usuarios y asigna los roles. |
| `lector_ejemplo1` | LECTOR | Registra una persona de tipo Público y crea su acceso. |
| `lector_ejemplo2` | LECTOR | Registra otra persona de tipo Público y crea su acceso. |

Elige una contraseña nueva de al menos 12 caracteres para cada cuenta. PostgreSQL utiliza su propio usuario y contraseña de conexión.

## Avances

| Presentación | Avance                                                 |
| ------------- | ------------------------------------------------------ |
| 1             | Estructura web, fecha e inicio de sesión con JWT.     |
| 2             | Perfil, fotografía y navegación por roles.           |
| 3             | Personas y cuentas de acceso.                          |
| 4             | Áreas, editoriales, tipos y autores.                  |
| 5             | Textos, documentos digitales y ejemplares.             |
| 6             | Préstamos, devoluciones y anulación de devoluciones. |
| 7             | Roles, menús y asignaciones.                          |
| 8             | Búsqueda y lectura de documentos digitales.           |
| 9             | Consulta de préstamos propios en la web.              |
| 10            | Inicio de sesión y consulta de préstamos en Ionic.   |
