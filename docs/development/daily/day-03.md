# Día 03 — Arquitectura y diseño

Se partió de main limpio en `54c8964`. Se revisaron las instrucciones, el roadmap, el progreso, el backlog, el alcance y las reglas del Día 02. El commit `1dbde6c` reúne la [arquitectura](../../architecture/overview.md), las [decisiones](../../adr/README.md) y la [API](../../api/README.md). Para encontrar el cierre usar `git log -1 --oneline -- docs/development/daily/day-03.md`.

## Resultado

CU-02 queda completada en diseño. Las historias continúan pendientes de implementación. Se propone una instancia con sesión de servidor, revisión inmutable por cambio, dos efectos derivados de un solo traslado y exclusión de escrituras por titular. Mantener en revisión la política de sobrepagos para fechas pasadas, la inactividad de 30 minutos y la retención de resultados de reintento. Medir la contención antes de cambiar el bloqueo.

## Evidencia y límites

- Validación de OpenAPI 3.1 con openapi-spec-validator 0.9.0. Para repetirla en un entorno con esa herramienta, ejecutar `openapi-spec-validator docs/api/openapi.yaml` desde la raíz.
- Se comprobaron 21 operaciones en 15 rutas, nombres únicos, sesión, CSRF y claves de intención. Con JSON Schema 2020-12 se aceptaron cuatro ejemplos y tres importes límite. Se rechazaron 15 variantes, entre ellas escala excesiva, titular inyectado, fecha inválida, moneda ajena y transferencia con categoría.
- Se verificaron enlaces locales y las ocho definiciones Mermaid con mermaid.parse. Cuatro necesitaron jsdom para proporcionar el entorno de documento. No se comprobó la presentación visual en GitHub.
- Las herramientas de validación adicionales se instalaron en un directorio temporal externo al proyecto. No se añadieron dependencias a la aplicación. Revisar diferencias con `git diff --check 54c8964 HEAD`.

Los ejemplos prueban las restricciones del esquema. Persistencia, concurrencia, autorización real, accesibilidad y recuperación de fallos requieren software ejecutable. No se generaron aplicaciones ni migraciones.

Próxima sesión, solo por solicitud expresa, verificar las fuentes oficiales y la compatibilidad antes de generar el backend con el scaffold.
