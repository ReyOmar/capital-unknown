# Privacidad y protección de datos

Esta guía describe el comportamiento de la aplicación personal y del entorno de prueba del [Día 26](../development/daily/day-26.md). El alcance de la revisión son los [requisitos RNF-01, RNF-02 y RNF-10](../requirements/non-functional.md).

## Qué datos se tratan

| Datos | Uso y conservación | Control disponible |
| --- | --- | --- |
| Nombre, correo, moneda y zona horaria | Identificar el perfil y presentar cantidades y fechas. PostgreSQL conserva los datos del perfil y el hash de contraseña. | El alta local pide la contraseña de forma interactiva. No proporcionar credenciales bancarias. |
| Cuentas, movimientos, importes, fechas, notas, categorías, metas y recordatorios | Calcular saldos e informes. Los cambios conservan revisiones. | Corregir o anular cambia el resultado financiero. El historial se conserva. Evitar números de tarjeta, documentos o información confidencial en los nombres y notas. |
| Preferencias de presentación | Recuperar la configuración del titular tras recargar o iniciar sesión. | El [modo de privacidad](../adr/007-accessibility.md) oculta los importes en pantalla y en la representación accesible. Los nombres siguen visibles y el navegador autenticado recibe datos financieros. |
| Sesión y token CSRF | Mantener el acceso e identificar las escrituras de la sesión. | Sesión en memoria con 30 minutos de inactividad. Salir invalida la sesión. Cerrar sesión antes de compartir el equipo. |
| CSV | El contenido de importación se envía para revisión y confirmación. La exportación contiene datos financieros y texto libre. | El modo de privacidad oculta el intercambio en la interfaz. Los archivos ya descargados siguen en el dispositivo aunque se cierre la sesión. Protegerlos y eliminarlos cuando dejen de ser necesarios. |

No hay un plazo automático de eliminación del historial financiero ni una función de borrado integral del perfil. Detener los contenedores conserva el volumen local. La aplicación no requiere conexiones a bancos.

## Protección de las operaciones

- La [sesión](../adr/002-sessions.md) usa una cookie con Secure, HttpOnly, SameSite=Lax, ruta raíz y sin dominio compartido. El acceso renueva el identificador y el token CSRF. Las escrituras requieren protección CSRF también al entrar y salir.
- Spring Security restringe las rutas. El identificador del titular procede de la sesión en el servidor. Los controladores delegan en casos de uso y adaptadores que consultan por titular. Los identificadores de recursos y las claves de idempotencia no conceden acceso.
- El filtro de origen actúa antes del procesamiento de negocio. Se aplica `Cache-Control: no-store` a las respuestas de la API, incluidos los rechazos de seguridad probados. Un recurso privado de otro titular y uno inexistente producen el mismo problema de tipo 404 en las operaciones verificadas.
- El [contrato de errores](../api/README.md) y el [ADR-009](../adr/009-private-errors.md) delimitan los campos que pueden salir por la API y los registros. Evitar incluir datos financieros en enlaces o capturas que se compartan.

## Configuración y secretos

1. Ejecutar el [entorno local](../../infrastructure/README.md) en un equipo de confianza. El archivo de ejemplo contiene nombres de variables y valores de contraseña vacíos. El script de base de datos genera valores locales en `.env`. Excluirlo de Git y de carpetas compartidas, restringir sus permisos al usuario y usar secretos distintos en cada entorno.
2. Mantener separados los roles de administración, migración y aplicación. El servicio usa `cu_app` en las consultas y `cu_migrator` para las migraciones. PostgreSQL y la API escuchan en bucle local por defecto. Exponerlos en otra red exige revisar autenticación, permisos y transporte.
3. Usar HTTPS y un único origen en el navegador. El servicio interpreta cabeceras reenviadas por el proxy. El proxy de confianza debe reemplazar las cabeceras reenviadas por el cliente y limitar el acceso directo al servicio. El proxy de desarrollo no es una configuración para producción.
4. Si se expone un secreto, revocarlo o rotarlo en el sistema que lo valida, actualizar sus consumidores y revisar accesos, registros y artefactos afectados de forma privada. Cambiar solo el archivo local no actualiza las contraseñas de un volumen de PostgreSQL ya inicializado.

## Riesgos pendientes

- La aplicación impone la separación entre titulares. Un administrador de la base o una persona con acceso al equipo puede tener acceso al volumen y a copias. No se ha verificado cifrado en reposo ni restauración en esta sesión.
- El servicio carga credenciales de migración durante el arranque. En un despliegue compartido conviene separar esa fase y entregar al proceso de ejecución solo las credenciales de aplicación.
- Las consultas pueden incluir filtros en la URL. Proxies, registros de acceso, controladores de base de datos y herramientas de diagnóstico externas requieren su propia revisión. Evitar registrar URL completas, cuerpos, cookies, cabeceras de autorización, tokens y parámetros SQL. No activar trazas detalladas con datos reales.
- Las pruebas cubren respuestas HTTP antes de iniciar el envío. Si falla una descarga CSV que ya empezó, el archivo puede quedar incompleto. Verificarlo antes de usarlo y repetir la descarga si se interrumpió.
- Los informes de CI usan datos sintéticos. Los XML de JUnit excluyen las salidas estándar y de error, pero un informe de prueba fallida puede conservar detalles de la aserción. Revisar antes de compartir y mantener los datos reales fuera de las pruebas y de los reportes de incidencias.

Para comunicar una incidencia, usar un canal privado con el responsable del proyecto. Indicar versión, operación y código de error con un ejemplo ficticio. Omitir las credenciales, archivos personales y registros completos.
