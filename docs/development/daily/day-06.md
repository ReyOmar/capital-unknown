# Día 06 — Infraestructura local

Inicio en 0b31d87. Se verificaron las instrucciones, el plan, el progreso y CU-03. Ver [configuración local](../../../infrastructure/README.md). Localizar el commit con `git log -1 --oneline -- docs/development/daily/day-06.md`.

## Decisiones

PostgreSQL 17.12 en Compose, puerto local y volumen con nombre. Roles separados para administración, Flyway 12.11.0 y ejecución reactiva con R2DBC PostgreSQL 1.1.3.RELEASE. Spring Boot gestiona las versiones. Se optó por exigir la base al arrancar para descubrir errores de configuración. La nueva dependencia local es el coste de una comprobación real de disponibilidad. No hay datos financieros ni credenciales en el repositorio.

## Validación

- Gradle clean validateStructure build terminó correctamente. Trece pruebas sin errores. El primer intento paralelo arrancó un JAR anterior. La ausencia de historial impidió un falso positivo. La verificación se repitió con el JAR nuevo.
- El contenedor inicializó un volumen vacío. Verify comprobó salud, actividad, disponibilidad, privilegios y la misma fecha de instalación de V1 después del reinicio y segundo arranque.
- Al combinar llamadas en PowerShell se detectó y corrigió la restauración de variables inicialmente ausentes. Tras Down y Up la misma marca persistió. En una transacción revertida se verificó que una tabla de prueba admitía lectura de cu_app y denegaba DELETE.
- Servicio detenido al terminar y volumen conservado. No se probaron copias de seguridad, reservadas al Día 28.

CU-03 sigue abierta para integración continua.
