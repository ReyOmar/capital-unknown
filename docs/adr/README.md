# Decisiones de arquitectura

El [progreso](../development/progress.md) recoge la implementación y verificación de las decisiones.

| ADR | Decisión | Revisar cuando |
| --- | --- | --- |
| [001](001-modules.md) | Monolito modular y puertos | Surja una necesidad de despliegue independiente |
| [002](002-sessions.md) | Sesión de servidor y protección CSRF | Haya clientes externos o varias instancias |
| [003](003-consistency.md) | Historial versionado y escrituras por titular | La medición muestre contención o consultas lentas |
| [004](004-goal-reserves.md) | Reservas de metas como entradas firmadas | Las reservas se asignen a cuentas concretas o aumente el coste de lectura |
| [005](005-recurring.md) | Confirmación por serie y fecha | Se permitan excepciones o saltos de fecha |
| [006](006-csv.md) | Revalidación y confirmación de CSV por lote | Crezca el límite de importación o cambien las columnas |
| [007](007-accessibility.md) | Preferencias por perfil y ocultación de importes en la interfaz | Se requiera filtrar las respuestas financieras o sincronizar pestañas en tiempo real |
| [008](008-browser-tests.md) | Pruebas de navegador sobre una base desechable | Aumente el tiempo de CI o cambien los navegadores objetivo |
| [009](009-private-errors.md) | Limitar los campos de errores y registros | Se requiera correlación de eventos o cambie el destino de los registros |

Para registrar otra decisión usar la [plantilla](template.md), conservar el identificador y enlazar al reemplazo si se sustituye.
