# Instalación y despliegue en Render y Neon

La aplicación publicada está en [ensename.onrender.com](https://ensename.onrender.com/). Render ejecuta el backend y las vistas web en un contenedor Docker. Neon aloja PostgreSQL y Brevo envía las confirmaciones de correo.

## Requisitos

- Repositorio conectado a GitHub.
- Proyecto y base PostgreSQL en Neon.
- Servicio web Docker en Render.
- Remitente verificado y clave de API de Brevo para activar el correo.

El contenedor incluye Java 21 y Tomcat embebido. Para consultar el código o ejecutar la aplicación localmente, seguir el [README](../README.md).

## 1. Preparar la base de datos

El despliegue utiliza la base `neondb` y el esquema `dbo`. Este esquema organiza las tablas dentro de PostgreSQL y permite mantener consultas compatibles con la alternativa SQL Server.

Con una identidad propietaria de la base, crear por SQL el rol de ejecución `ensename_runtime` con permiso de inicio de sesión y una contraseña propia. No debe ser propietario de las tablas ni pertenecer a `neon_superuser`.

Los archivos están en [deploy/postgres](../deploy/postgres). Para una instalación nueva, ejecutarlos en orden:

| Archivo | Función |
| --- | --- |
| `001-esquema.sql` | Tablas principales, restricciones y especialidades iniciales. |
| `002-permisos.sql` | Acceso limitado del rol de ejecución a las tablas principales. |
| `003-verificacion-correo.sql` | Solicitudes de registro pendientes de confirmación. |
| `004-permisos-correo.sql` | Permisos de la aplicación sobre los registros pendientes. |
| `005-especialidades.sql` | Ampliación del catálogo de especialidades. |
| `006-administradores.sql` | Tabla de cuentas con permiso administrativo. |
| `007-permisos-administradores.sql` | Consulta de administradores sin permiso para asignar roles. |

En una base existente, aplicar solo las migraciones pendientes. El archivo `001` está destinado a una base nueva. Antes de cambiar un esquema con datos, preparar un [respaldo](mantenimiento.md).

La estructura completa contiene siete tablas: `usuario`, `orientador`, `especialidad`, `orientadorespecialidad`, `suscripcion`, `registropendiente` y `administrador`.

## 2. Crear el servicio en Render

1. Conectar el repositorio `Herbert-GM/Integrador-proyecto`.
2. Crear un Blueprint con [render.yaml](../render.yaml) o un Web Service Docker con el [Dockerfile](../Dockerfile) de la raíz.
3. Configurar las variables del servicio indicadas abajo.
4. Establecer `/vivo` como ruta de comprobación de salud. El puerto lo proporciona Render mediante `PORT`.

El Dockerfile compila con Maven, ejecuta las pruebas independientes de bases externas y genera el JAR. La imagen de ejecución utiliza un usuario sin privilegios.

### Variables de configuración

| Variable | Valor o propósito |
| --- | --- |
| `SPRING_PROFILES_ACTIVE` | `postgres,produccion`. |
| `SERVER_ADDRESS` | `0.0.0.0`. |
| `DB_URL` | Conexión JDBC a PostgreSQL con TLS. |
| `DB_USERNAME` | `ensename_runtime`. |
| `DB_PASSWORD` | Contraseña privada del rol de ejecución. |
| `EMAIL_VERIFICACION` | `true` después de preparar las tablas y el servicio de correo. |
| `EMAIL_PUBLIC_URL` | URL HTTPS pública de la aplicación. |
| `EMAIL_FROM` | Dirección del remitente verificado en Brevo. |
| `BREVO_API_KEY` | Clave privada de la API de Brevo. |

Ejemplo de `DB_URL`, sustituyendo el servidor por el del proyecto:

```text
jdbc:postgresql://ep-del-proyecto-pooler.region.aws.neon.tech/neondb?sslmode=verify-full&sslfactory=org.postgresql.ssl.DefaultJavaSSLFactory
```

El usuario y la contraseña se configuran por separado, fuera de la URL. La conexión valida el certificado y el nombre del servidor. Las credenciales se guardan en la configuración privada de Render y no se incluyen en archivos versionados.

La referencia de variables está en [configuracion.env.example](../deploy/postgres/configuracion.env.example). En producción, `CATALOGO_EJEMPLOS` permite activar o desactivar los perfiles ilustrativos del catálogo, habilitados de forma predeterminada.

## 3. Habilitar el correo y el primer administrador

Verificar el remitente en Brevo y completar las variables de correo antes de establecer `EMAIL_VERIFICACION=true`. La URL pública se utiliza para construir los enlaces de confirmación.

Para asignar el primer administrador:

1. Registrar y confirmar la cuenta desde la aplicación.
2. Identificar su `usuario_id` en la base.
3. Añadir ese identificador a `dbo.administrador` usando la identidad propietaria.
4. Cerrar sesión y volver a ingresar para cargar los permisos.

El registro público siempre crea estudiantes. El panel no permite cambiar roles ni deshabilitar administradores. Ver [autenticación y permisos](seguridad.md).

## 4. Publicar una versión

1. Ejecutar las pruebas pertinentes con `mvnw.cmd verify`.
2. Guardar los cambios con un commit y hacer push a `main`.
3. En Render, abrir el servicio y elegir **Manual Deploy > Deploy latest commit**.
4. Esperar el estado **Live** y comprobar que el commit coincide con la versión que se quiere publicar.
5. Revisar el enlace público y las comprobaciones funcionales siguientes.

Un push actualiza el repositorio. El despliegue de la aplicación se realiza desde Render.

## Comprobación después de publicar

| Comprobación | Resultado esperado |
| --- | --- |
| `/vivo` | HTTP 200 y `estado=disponible`. |
| `/salud` | HTTP 200 cuando la conexión con PostgreSQL funciona. |
| Registro y confirmación | El correo permite confirmar la cuenta e ingresar. |
| Perfil propio | Los cambios permanecen al volver a cargar la página. |
| Publicación | Un perfil completo y vigente aparece cuando su propietario lo autoriza. |
| Panel administrativo | El administrador accede, el estudiante recibe 403 y el visitante debe ingresar. |
| Cierre de sesión | Las rutas privadas vuelven a solicitar ingreso. |

Los casos que cambian estados o visibilidad deben ensayarse con cuentas de prueba. La [guía de monitoreo](monitoreo.md) describe cómo comprobar el servicio y diagnosticar fallos.

La primera solicitud después de un periodo de inactividad puede tardar mientras se reactiva el servicio. Revisar las cuotas del alojamiento y la retención de respaldos como parte del mantenimiento.
