# Día 07 — Integración continua

Inicio en `8c3a30e`, con la infraestructura del Día 06 comprobada. La [guía de calidad](../../testing/quality.md) describe los dos trabajos, las condiciones de fallo y cómo repetir las verificaciones. Localizar el cierre con `git log -1 --oneline -- docs/development/daily/day-07.md`.

## Evidencia local

- Gradle completó 28 tareas sin caché de compilación. Validación de arquitectura, Checkstyle, 13 pruebas sin fallos, nueve mutaciones detectadas de nueve en reactive-web y dos informes JaCoCo. El JAR volvió a pasar Verify con Docker y se retiró el contenedor sin borrar el volumen.
- npm ci, lint, formato, compilación y cuatro pruebas de Angular correctos. La primera revisión detectó un catch vacío en la lectura del tema. Se documentó la razón de la recuperación sin ocultar la regla. npm mantuvo las advertencias sobre scripts de instalación y una dependencia transitiva obsoleta.
- Controles negativos fuera de las fuentes del repositorio. Un tabulador en una copia temporal de MainApplication provocó fallo de Checkstyle. ESLint rechazó una variable sin uso y Prettier rechazó formato incorrecto por entrada estándar.
- actionlint 1.7.12 validó el workflow y JSON Schema de SchemaStore validó la configuración de Dependabot. Los SHA de las acciones se resolvieron desde sus etiquetas oficiales.

## Límites

Verificación en Windows. El runner de Ubuntu, la publicación de artefactos y las actualizaciones de Dependabot siguen sin comprobar en GitHub. No se publicaron cambios ni se modificaron reglas de rama. CU-03 se cierra en su alcance local. La próxima sesión solicitada podrá iniciar CU-04, usuarios y autenticación.
