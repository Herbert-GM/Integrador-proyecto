# Monitoreo y diagnóstico

El monitoreo permite distinguir un problema del proceso, de la conexión con PostgreSQL o de una operación de la aplicación. Las comprobaciones de disponibilidad se complementan con los logs de Render.

## Disponibilidad

| Ruta | Qué comprueba | Respuesta |
| --- | --- | --- |
| `/vivo` | Que el proceso atienda solicitudes, sin consultar PostgreSQL. | HTTP 200 y `{"estado":"disponible"}`. |
| `/salud` | Una consulta `SELECT 1` a la base cuando se utiliza un perfil con persistencia. | HTTP 200 si funciona o HTTP 503 con un estado genérico si falla. |

Render utiliza `/vivo` como comprobación de salud. `/salud` se consulta después de publicar o al investigar un fallo de conexión. En el modo `demo`, sin base configurada, no representa una prueba de PostgreSQL.

### Comprobación desde PowerShell

Ejecutar desde la raíz del repositorio:

```powershell
.\scripts\Comprobar-Monitoreo.ps1
.\scripts\Comprobar-Monitoreo.ps1 -IncluirBaseDeDatos -Guardar
```

El script realiza una solicitud por ruta y comprueba el código HTTP y el contenido JSON. Así evita confundir una página de arranque del alojamiento con una respuesta de la aplicación. Devuelve código de salida `0` cuando todas las comprobaciones pasan y `1` si alguna falla.

La opción `-Guardar` añade el resultado a `target/monitoreo/comprobaciones.jsonl`, excluido de Git. Cada resultado contiene fecha UTC, ruta, estado HTTP, disponibilidad, duración total e identificador de petición cuando está disponible. El destino se puede cambiar con `-BaseUrl` y el tiempo de espera con `-TimeoutSegundos`.

## Registro de peticiones

En el perfil `produccion`, `MonitoreoFilter` genera un UUID por petición y lo devuelve en la cabecera `X-Request-ID`. El mismo valor permite localizar la operación en Render Logs.

El formato del registro es:

```text
peticion id=<uuid> metodo=<metodo> ruta=<ruta-normalizada> estado=<http> duracion_ms=<tiempo>
```

Las rutas con identificadores se normalizan, por ejemplo `/admin/cuentas/{id}/estado`. El registro de peticiones no incorpora correos, teléfonos, cuerpos de formularios, consultas de URL, cookies, tokens ni credenciales.

| Nivel | Condición |
| --- | --- |
| `ERROR` | HTTP 5xx o excepción durante el procesamiento. |
| `WARN` | HTTP 429 o procesamiento de al menos 1000 ms, sin un error 5xx. |
| `INFO` | Resto de peticiones registradas. |

Las comprobaciones `/vivo` y los recursos estáticos correctos se omiten salvo lentitud. Sus fallos sí se registran. El filtro mide el procesamiento de solicitudes síncronas en el servidor. La duración del script incluye también la espera de red y de arranque del servicio.

## Diagnóstico

| Síntoma | Qué revisar | Acción |
| --- | --- | --- |
| `/vivo` no responde o devuelve HTML | Estado del servicio, eventos y último despliegue en Render. | Distinguir arranque y suspensión de un fallo. Revisar logs antes de reiniciar. |
| `/vivo` funciona y `/salud` falla | Estado de Neon, conexión, cuotas y variables privadas. | Comprobar configuración y TLS sin desactivar la validación del certificado. |
| HTTP 5xx | Momento del fallo y registro asociado al `X-Request-ID`. | Reproducir el caso, corregirlo y probarlo antes de publicar. |
| HTTP 429 | Ruta y frecuencia de solicitudes. | Respetar la ventana indicada en `Retry-After`. |
| Lentitud repetida | Duraciones de visitas posteriores al arranque. | Separar demora de reactivación, red y procesamiento. Investigar si persiste. |
| Perfil ausente del catálogo | Cuenta habilitada, datos completos, publicación y suscripción. | Comprobar las reglas de visibilidad. |
| Correo de confirmación no recibido | Estado del envío, remitente y configuración de Brevo. | Revisar el servicio y utilizar el reenvío cuando corresponda. |

Después de una corrección, comprobar las rutas de salud y repetir la operación afectada. Para fallos del código puede desplegarse un commit anterior compatible con el esquema. La [guía de recuperación](mantenimiento.md) cubre los incidentes que requieren restaurar datos.

## Uso operativo

Realizar las consultas de salud puntualmente después de publicar o al diagnosticar un incidente. La primera solicitud tras inactividad puede tardar mientras se reactiva el servicio. Esperar a que termine ese arranque antes de comparar tiempos habituales.

Los logs se consultan desde la cuenta de administración de Render. No existe un visor público de logs ni un sondeo externo periódico configurado en el proyecto.

## Código y pruebas

- [SaludController](../src/main/java/pe/edu/utp/ensename/controller/SaludController.java): respuestas de disponibilidad.
- [MonitoreoFilter](../src/main/java/pe/edu/utp/ensename/config/MonitoreoFilter.java): identificador y registro de peticiones.
- [Comprobar-Monitoreo.ps1](../scripts/Comprobar-Monitoreo.ps1): consulta manual y guardado de resultados.
- [MonitoreoTests](../src/test/java/pe/edu/utp/ensename/MonitoreoTests.java): niveles, normalización de rutas y exclusión de datos sensibles.
