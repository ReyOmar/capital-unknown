# Decisiones de arquitectura

Las decisiones aceptadas para diseño describen el MVP previsto. Su implementación y comprobación siguen pendientes.

| ADR | Decisión | Revisar cuando |
| --- | --- | --- |
| [001](001-modules.md) | Monolito modular y puertos | Surja una necesidad de despliegue independiente |
| [002](002-sessions.md) | Sesión de servidor y protección CSRF | Haya clientes externos o varias instancias |
| [003](003-consistency.md) | Historial versionado y escrituras por titular | La medición muestre contención o consultas lentas |

Para registrar otra decisión usar la [plantilla](template.md), conservar el identificador y enlazar al reemplazo si se sustituye.
