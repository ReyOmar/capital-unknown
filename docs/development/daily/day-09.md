# Día 09 — Dominio de cuentas

Modelo de cuentas en COP con apertura fija, deuda firmada, renombrado, archivo y control de versión.

## Evidencia local y límites

Account y AccountUseCases viven en el dominio y dependen de AccountGateway. La entrada decimal se valida antes de construir BigDecimal y se normaliza a escala dos. Solo la tarjeta invierte el signo. El archivo es definitivo en el MVP y mantiene la apertura. El contenido de cada intención se normaliza con campos de formato fijo y nombre al final. La persistencia implementará la transacción y la recuperación del resultado.

Gradle validateStructure build jacocoTestReport correcto. Pasaron 11 pruebas del modelo y dos de casos de uso, con límites monetarios, signos, cambios de versión, aislamiento y rechazo previo a la escritura. El gasto en una cuenta archivada requiere el futuro flujo de movimientos.

Siguiente sesión prevista para persistir cuentas y ofrecer su API.
