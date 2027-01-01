# ADR-008 — Pruebas de navegador con datos desechables

## Estado

Aceptada el Día 25 para [CU-11](../development/backlog.md).

## Contexto

Los recorridos de saldos, corrección y anulación requieren comprobar la interfaz, las cookies seguras, la API y la base de datos como un conjunto. Las pruebas deben repetirse cada vez que cambia el código sin utilizar las cuentas de desarrollo.

## Alternativas

Simular las respuestas HTTP reduce el tiempo de ejecución y facilita provocar fallos específicos, pero no detecta inconsistencias entre la interfaz y la persistencia. Reutilizar la base local ahorra el arranque del contenedor y deja resultados que dependen del historial existente. El entorno temporal cuesta un arranque adicional y permite comprobar la integración completa desde un estado conocido.

## Decisión

Ejecutar un trabajo independiente de Playwright con Angular en HTTPS, el JAR de la aplicación y PostgreSQL temporal. Crear una identidad aleatoria por prueba en la base aislada. Todas las operaciones financieras se realizan mediante controles de la interfaz. Adjuntar los resultados de axe al informe del navegador en éxito y en error, sin guardar sesiones. Mantener las verificaciones manuales de accesibilidad.

## Consecuencias

El entorno requiere Docker, PowerShell y Chromium. La ejecución serial simplifica el diagnóstico y evita compartir perfiles entre casos. El [procedimiento](../testing/quality.md) reproduce el trabajo de CI. Revisar el grado de paralelismo y los navegadores si aumentan los tiempos o cambia la matriz de compatibilidad.
