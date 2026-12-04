# ENSEÑA-ME

Aplicación web de orientación académica entre estudiantes. Permite encontrar personas que ofrecen apoyo en distintas especialidades y coordinar una sesión por WhatsApp. Una misma cuenta puede buscar orientación y publicar su propio perfil.

**Aplicación:** [ensename.onrender.com](https://ensename.onrender.com/)

Proyecto individual del curso Integrador I: Sistemas - Software, de la Universidad Tecnológica del Perú.

## Documentos del proyecto

- [Documento técnico final (PDF)](docs/entrega-final/ENSENA-ME_Documento_Tecnico_Final.pdf)
- [Presentación final (PDF)](docs/entrega-final/ENSENA-ME_Exposicion_Final_Rubrica.pdf)

## Funciones

- Buscar orientadores por especialidad, nombre o tema.
- Consultar perfiles y acceder al contacto de los orientadores publicados.
- Crear una cuenta, confirmar el correo e iniciar y cerrar sesión.
- Editar el perfil propio, elegir especialidades y configurar el número de WhatsApp con su código de país.
- Activar una suscripción simulada y decidir cuándo publicar el perfil.
- Administrar el acceso de las cuentas desde un panel privado.

Para aparecer en el catálogo, un perfil real debe estar completo, pertenecer a una cuenta habilitada, tener una suscripción vigente y contar con la autorización de su propietario para publicarse. La suscripción dura un mes calendario y no procesa pagos. Los perfiles de demostración están identificados y no permiten contacto.

## Tecnologías

Java 21, Spring Boot, Spring MVC, Spring Security, Thymeleaf y Spring JDBC. La base de datos del despliegue es PostgreSQL. Las pruebas utilizan JUnit, MockMvc y H2, además de pruebas de integración con PostgreSQL.

## Arquitectura

El proyecto sigue el patrón MVC. Los controladores reciben las solicitudes y preparan los datos para las vistas. Las entidades representan el dominio; los servicios aplican las reglas y los repositorios se encargan de las consultas SQL.

```text
src/main/java/pe/edu/utp/ensename/
  controller/    Rutas y formularios
  model/         Entidades y reglas del dominio
  service/       Casos de uso
  repository/    Acceso a la base de datos
  config/        Seguridad y configuración

src/main/resources/
  templates/     Vistas Thymeleaf
  static/        Estilos e imágenes

deploy/postgres/ Migraciones y permisos
scripts/         Ejecución, respaldo y verificación
docs/            Documentación técnica
```

## Ejecución local con PostgreSQL

Requisitos: JDK 21, PostgreSQL 18 y PowerShell 7 en Windows. La variable `JAVA_HOME` debe apuntar al JDK.

```powershell
git clone https://github.com/Herbert-GM/Integrador-proyecto.git
cd Integrador-proyecto
.\scripts\Iniciar-PostgresPruebas.ps1
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=postgres"
```

Abrir [localhost:8080](http://localhost:8080/). El script prepara una instancia de desarrollo independiente en `127.0.0.1:55432` y aplica el esquema necesario. Si PostgreSQL está instalado en otra carpeta, indicar su directorio `bin` con el parámetro `-PgBin`.

En la configuración local predeterminada, el envío de correos está desactivado y el registro crea la cuenta directamente. Para activar la confirmación por correo, consultar la [guía de configuración](docs/render-neon.md).

También se puede recorrer el catálogo sin preparar una base de datos:

```powershell
.\mvnw.cmd spring-boot:run
```

Este modo utiliza perfiles ficticios en memoria. El registro, la edición de perfiles y la administración requieren el perfil `postgres`.

## Roles y seguridad

**Estudiante:** gestiona su perfil y su suscripción. El registro público asigna este rol.

**Administrador:** conserva las funciones de estudiante y accede a `/admin/cuentas` para consultar cuentas y habilitar o deshabilitar estudiantes. La asignación de administradores se realiza por separado en la base de datos.

Las contraseñas se almacenan como hashes BCrypt. Spring Security protege las rutas privadas y los formularios con CSRF. El servidor comprueba la propiedad del perfil y los permisos administrativos antes de guardar cambios.

## Pruebas

Para compilar, ejecutar las pruebas y generar el JAR:

```powershell
.\mvnw.cmd verify
```

Para incluir las pruebas de integración con la instancia PostgreSQL local:

```powershell
.\scripts\Iniciar-PostgresPruebas.ps1
$env:RUN_POSTGRES_TESTS='true'
.\mvnw.cmd verify
```

## Despliegue y mantenimiento

| Servicio | Función |
| --- | --- |
| GitHub | Repositorio del código y control de versiones con Git. |
| Render | Ejecución de la aplicación y sus vistas en un contenedor Docker. |
| Neon | Base de datos PostgreSQL. |
| Brevo | Envío de confirmaciones de correo mediante API HTTPS. |

La publicación en Render es manual: después de las pruebas se guarda el commit, se hace push y se ejecuta **Manual Deploy**. Las credenciales de la base y la clave de Brevo se configuran como variables privadas del servicio.

Las rutas `/vivo` y `/salud` permiten comprobar el proceso y la conexión con la base, respectivamente. El mantenimiento contempla respaldos, ensayos de recuperación, revisión de logs y actualización de dependencias.

- [Instalación y despliegue en Render y Neon](docs/render-neon.md)
- [Autenticación, permisos y pruebas de seguridad](docs/seguridad.md)
- [Monitoreo y diagnóstico](docs/monitoreo.md)
- [Plan de mantenimiento y recuperación](docs/mantenimiento.md)
