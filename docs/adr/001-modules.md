# ADR-001 — Monolito modular reactivo

**Estado** — Aceptada para el diseño del Día 03.

## Contexto

Un solo equipo mantiene la aplicación. HU-010 requiere comprobar cuentas y confirmar un traslado sin estados intermedios visibles.

## Alternativas

Un monolito organizado solo por capas simplifica el inicio, pero facilita mezclar responsabilidades. Los servicios independientes permiten desplegar por separado y requieren coordinación adicional para el traslado. Un monolito modular conserva una transacción local y exige vigilar las dependencias entre módulos.

## Decisión

Separar identidad, cuentas, catálogo y movimientos dentro de un despliegue de backend. Mantener reglas en el dominio y acceso externo detrás de puertos. WebFlux y R2DBC forman la ruta reactiva prevista. Flyway queda limitado al inicio. La estructura de compilación dependerá del generador oficial.

## Consecuencias

Un solo despliegue simplifica el entorno y las pruebas de atomicidad. Los módulos comparten despliegue y escalado. Verificar las dependencias del dominio con la validación del scaffold y pruebas sin servidor. Revisar ante necesidades reales de operación independiente.
