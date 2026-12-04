# Plan de mantenimiento y recuperación

El mantenimiento de ENSEÑA-ME comprende respaldos de PostgreSQL, revisión de errores, actualización de dependencias y recuperación del servicio. Git conserva versiones del código; los datos requieren copias de la base.

**Responsable:** Herbert Alain Gadea Mendoza. La cuenta administradora de la aplicación gestiona estados de estudiantes. El mantenedor prepara las publicaciones, migraciones y cambios de configuración del alojamiento.

## Actividades programadas

| Frecuencia o evento | Actividad | Comprobación |
| --- | --- | --- |
| Después de publicar | Consultar `/vivo` y `/salud` y recorrer las funciones afectadas. | Versión desplegada, respuesta de la base y resultado funcional. |
| Antes de cambios de esquema o datos | Preparar un respaldo y revisar su retención. | Fecha, base de origen, disponibilidad y compatibilidad con las migraciones. |
| Semanal mientras esté en uso | Revisar logs, errores 5xx, respuestas 429, lentitud y cuotas. | Incidentes identificados y correcciones priorizadas. |
| Mensual y ante avisos de seguridad | Revisar Java, Spring Boot y las dependencias. | Actualización probada antes de publicarse. |
| Después de cambios de esquema | Ensayar la recuperación en un destino aislado. | Tablas, relaciones, secuencias y recorridos de la aplicación. |

Estas actividades son manuales. No hay una tarea recurrente de respaldo ni un tiempo de recuperación garantizado configurados en el proyecto.

## Respaldos

### Snapshot en Neon

Antes de una migración, crear una copia reciente de la base y registrar su fecha, origen, vencimiento y versión del esquema. Comprobar las cuotas y la retención desde el panel antes de depender de una copia.

El respaldo registrado el **2 de diciembre de 2026**, `ensename-antes-roles-final-20261202`, tiene vencimiento configurado para el **9 de diciembre de 2026 a las 00:00, hora de Lima**. Se creó antes de las migraciones `006-administradores.sql`, `007-permisos-administradores.sql` y de la asignación del administrador. Una recuperación de esa copia requiere revisar y aplicar esos cambios antes de utilizar el código que los necesita.

Se comprobó su creación por listado. Ese snapshot de producción no se ha restaurado; el ensayo descrito abajo utiliza una base local de prueba.

### Exportación cifrada

[Respaldar-Postgres.ps1](../scripts/Respaldar-Postgres.ps1) exporta el esquema `dbo`, sus datos y secuencias con `pg_dump`. Requiere PowerShell 7 y PostgreSQL 18 en Windows.

```powershell
.\scripts\Respaldar-Postgres.ps1 -Servidor 'ep-del-proyecto.region.aws.neon.tech' -Base neondb -Usuario usuario_de_respaldo
```

La conexión debe ser directa, sin `-pooler`, y utiliza TLS con validación del certificado y del nombre del servidor. El script solicita la contraseña mediante entrada segura. La identidad de respaldo necesita acceso a las tablas y al estado de las secuencias; no se amplían los permisos de la aplicación para esta tarea.

El resultado queda en `.local/respaldos` como un archivo `.dump.dpapi` y su huella SHA256. DPAPI `CurrentUser` cifra la copia para la misma cuenta de Windows en el mismo equipo. No es una copia portátil: debe conservarse el perfil de Windows que la cifró.

Los respaldos contienen datos personales y hashes de contraseñas, por lo que quedan fuera de Git y de los paquetes de distribución. La exportación no incluye roles ni permisos SQL; estos se preparan por separado mediante los archivos de despliegue. La huella detecta corrupción del archivo, pero no acredita su procedencia.

## Ensayo local de recuperación

Usar una base aislada y una copia propia de confianza:

```powershell
.\scripts\Iniciar-PostgresPruebas.ps1
.\scripts\Respaldar-Postgres.ps1 -LocalDePrueba -Base ensename
.\scripts\Probar-Restauracion.ps1 -Respaldo 'RUTA_DE_LA_COPIA.dump.dpapi' -BaseNueva ensename_restauracion_ensayo
```

[Probar-Restauracion.ps1](../scripts/Probar-Restauracion.ps1) comprueba que el puerto `127.0.0.1:55432` corresponde a la instancia aislada del proyecto. Valida la huella y el nombre del destino, que debe comenzar por `ensename_restauracion_`, y rechaza bases existentes.

La restauración utiliza una sola transacción, sin propietarios ni permisos del origen. Comprueba las siete tablas de la aplicación y sus conteos. Conserva el destino para inspección incluso si ocurre un error, sin sustituir ni eliminar una base existente.

El ensayo realizado recuperó las siete tablas con datos ficticios locales y verificó sus conteos. También se comprobaron el rechazo de un destino existente y de una huella inválida. La prueba acredita esas operaciones del script; queda pendiente completar un recorrido funcional sobre una base restaurada y ensayar la recuperación del snapshot de producción.

## Actualización del código y las dependencias

1. Preparar el cambio en una rama de Git e identificar si requiere migraciones.
2. Si afecta datos o esquema, obtener una copia reciente antes de aplicarlo.
3. Ejecutar `mvnw.cmd verify` y las pruebas PostgreSQL cuando corresponda.
4. Revisar el cambio y guardar el commit sin secretos ni respaldos.
5. Publicar en Render y comprobar la versión y las funciones afectadas.
6. Si aparece un fallo del código, corregirlo o volver a un commit compatible con el esquema vigente.

La actualización de una dependencia debe conservar las funciones de registro, ingreso, perfil, catálogo y administración. Los pasos de publicación están en la [guía de despliegue](render-neon.md).

## Respuesta a incidentes

1. Registrar fecha, síntoma, ruta y `X-Request-ID`, sin credenciales ni datos del formulario.
2. Consultar la [guía de diagnóstico](monitoreo.md) para distinguir un fallo del proceso, código, configuración, correo o base.
3. Ante pérdida de datos, identificar la copia, su fecha y los cambios posteriores que se perderían. La recuperación de producción requiere la aprobación del responsable.
4. Restaurar preferentemente en una base o rama nueva. Revisar migraciones, tablas, integridad, secuencias, permisos y acceso con la aplicación.
5. Cambiar la conexión del servicio solo después de validar el destino. Comprobar `/salud` y los recorridos principales.
6. Cerrar el incidente con el resultado de la recuperación y las medidas para evitar que se repita.

Los tiempos de recuperación y la pérdida de datos admisible aún no se han medido. El plan debe revisarse cuando cambien el esquema, los servicios utilizados o los requisitos de disponibilidad.
