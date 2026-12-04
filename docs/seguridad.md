# Autenticación, permisos y pruebas de seguridad

ENSEÑA-ME utiliza Spring Security para el ingreso, las sesiones y el control de rutas. Las cuentas se guardan en PostgreSQL y existen dos roles autenticados: `ESTUDIANTE` y `ADMINISTRADOR`.

## Registro y confirmación de correo

El registro valida nombre, correo y contraseña. Normaliza el correo y la base aplica un índice único sin distinguir mayúsculas. La contraseña admite de 12 a 64 caracteres y un máximo de 72 bytes UTF-8.

En producción, la cuenta se crea después de confirmar el correo. El enlace utiliza un token aleatorio de un solo uso, con vigencia de treinta minutos. La base almacena su hash. Abrir el enlace muestra la confirmación y una petición POST la completa, evitando que una vista previa del correo consuma el token.

El servicio limita los reenvíos. Si el proveedor de correo falla, la operación revierte los cambios del registro pendiente. La configuración local mantiene el correo desactivado de forma predeterminada.

## Contraseñas y sesiones

- Las contraseñas se almacenan como hashes BCrypt con coste 12.
- El ingreso devuelve un error genérico para credenciales incorrectas o cuentas deshabilitadas.
- Spring Security cambia el identificador de sesión al autenticar al usuario.
- La sesión vence después de treinta minutos de inactividad.
- El cierre de sesión invalida la sesión y elimina su cookie.
- En producción, las cookies utilizan `Secure`, `HttpOnly` y `SameSite=Lax`.

El hash permite comprobar una contraseña sin conservar su texto original. La recuperación de contraseña aún no está implementada.

## Roles y rutas

| Acceso | Rutas y permisos |
| --- | --- |
| Público | Inicio, catálogo, perfiles visibles, registro, ingreso y confirmación de correo. |
| Estudiante autenticado | `/mi-perfil`, `/suscripcion` y activación de su propio periodo simulado. |
| Administrador | Funciones de estudiante y panel `/admin/cuentas`, con consulta de cuentas y cambios de estado de estudiantes. |

El registro público siempre asigna `ESTUDIANTE`. El permiso administrativo se incorpora por separado en `dbo.administrador`, mediante una identidad propietaria de la base. La cuenta SQL de la aplicación solo puede consultar esa tabla.

`SeguridadConfig` exige `ROLE_ADMINISTRADOR` para `/admin` y sus subrutas. Además, `AdministracionService` comprueba que el actor siga habilitado y conserve el permiso en la base. Esto impide utilizar una sesión anterior después de una revocación.

Los controladores obtienen el propietario del perfil desde la sesión, no desde un identificador enviado por el formulario. Deshabilitar un estudiante bloquea nuevos ingresos y operaciones privadas de sesiones abiertas y oculta su perfil. Sus datos se conservan. El panel protege las cuentas administradoras frente a cambios de estado.

## Protección de solicitudes y datos

- Los formularios que modifican datos utilizan POST y un token CSRF.
- Las vistas Thymeleaf escapan el texto antes de mostrarlo.
- Los repositorios utilizan consultas parametrizadas y transacciones para operaciones relacionadas.
- El detalle y el contacto vuelven a comprobar la visibilidad del perfil. Los perfiles ilustrativos no permiten contacto.
- Producción redirige HTTP a HTTPS y exige TLS con certificado validado para PostgreSQL.
- Las cabeceras incluyen una política de contenido, protección contra marcos y restricciones de referencia, cámara, micrófono y geolocalización.

El límite de acceso admite diez solicitudes de ingreso por dirección IP cada quince minutos y cinco solicitudes de registro o reenvío por hora. Al superarlo, el servidor devuelve HTTP 429 con `Retry-After`. Los contadores residen en memoria por instancia y se reinician con el proceso. La configuración del proxy debe preservar una dirección de cliente confiable.

Las claves de base y de correo se configuran como variables privadas del alojamiento. El registro de peticiones evita incluir contraseñas, tokens, correos, teléfonos y cuerpos de formularios.

## Pruebas de seguridad

| Caso | Resultado esperado |
| --- | --- |
| Visitante abre el panel | Solicitud de inicio de sesión. |
| Estudiante abre el panel o intenta cambiar una cuenta | HTTP 403. |
| Registro envía parámetros para solicitar otro rol | La cuenta conserva el rol estudiante. |
| Escritura sin CSRF | HTTP 403 y ningún cambio. |
| Formulario intenta editar un propietario ajeno | Solo se modifica el perfil de la sesión. |
| Cuenta deshabilitada con sesión abierta | Rechazo de operaciones privadas. |
| Administrador pierde su permiso | La sesión anterior no permite operar en el panel. |
| Perfil real incompleto, oculto o vencido | Ausente del catálogo y HTTP 404 en su detalle. |
| Contacto de un perfil ilustrativo | HTTP 404. |
| Texto con etiquetas HTML | Contenido escapado en la vista. |

Las pruebas están en [src/test/java](../src/test/java/pe/edu/utp/ensename). `AdministracionTests` cubre los permisos con H2 y `PostgresAdministracionTests` repite esos casos contra PostgreSQL local aislado. `CuentasSeguridadTests` comprueba el ingreso, la propiedad y los formularios.

La ejecución de referencia del 2 de diciembre de 2026 detectó **111 pruebas: 110 correctas y una integración opcional de SQL Server omitida**, incluyendo las pruebas PostgreSQL. El contenedor de Render ejecuta la suite sin bases externas, por lo que tiene otras omisiones. Los comandos reproducibles están en el [README](../README.md#pruebas).

La cobertura corresponde a pruebas funcionales y de permisos. Quedan pendientes una auditoría externa y pruebas de carga. La revisión de accesos de Neon también contempla retirar el rol heredado `ensename_app`, ajeno a la identidad de ejecución `ensename_runtime`.

## Archivos principales

- [CuentasConfig](../src/main/java/pe/edu/utp/ensename/config/CuentasConfig.java): carga de usuarios y hash de contraseñas.
- [SeguridadConfig](../src/main/java/pe/edu/utp/ensename/config/SeguridadConfig.java): rutas, sesiones y cabeceras.
- [AdministracionService](../src/main/java/pe/edu/utp/ensename/service/AdministracionService.java): comprobación de permisos administrativos vigentes.
- [VerificacionCorreoService](../src/main/java/pe/edu/utp/ensename/service/VerificacionCorreoService.java): solicitudes y confirmaciones de registro.
