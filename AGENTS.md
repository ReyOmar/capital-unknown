# Capital Unknown

Aplicación personal accesible para comprender gastos, saldos y metas. Proyecto independiente y educativo.

## Sesiones

1. Lee este archivo, [roadmap](docs/development/roadmap.md), [progreso](docs/development/progress.md), [backlog](docs/development/backlog.md), [directrices](docs/product/brief.md) y documentación relacionada. Revisa `git status -sb`, ramas y últimos commits. Preserva el trabajo ajeno.
2. Identifica el día solicitado y explica objetivo y plan. Ejecuta exclusivamente ese día. Si falta trabajo, registra subtareas y deja la sesión abierta. Nunca avances automáticamente.
3. Implementa, prueba, corrige y documenta. Actualiza progreso, backlog, docs/development/daily/day-XX.md y CHANGELOG cuando corresponda. Registra decisiones importantes mediante ADR. Distingue lo planificado de lo comprobado.
4. Sigue [CONTRIBUTING](CONTRIBUTING.md). Antes de cada commit revisa estado, diff, validaciones, privacidad e índice. Crea de uno a tres commits locales significativos si procede. Nunca inventes identidad, alteres fechas, reescribas historial, agregues coautores ni hagas operaciones destructivas. Sin push, issues remotos, publicación, despliegue ni recursos pagos sin autorización explícita.
5. Cierra en español con cambios, decisiones, alternativas, ventajas, limitaciones, verificación reproducible, commits, archivos de estudio, conceptos y de tres a cinco preguntas de entrevista con respuestas. Indica pendientes y próxima sesión.

## Ingeniería

- Documentación e interfaz en español. Código y Conventional Commits en inglés. Usa solo dependencias justificadas.
- Monorepo y monolito modular. Día 04, verifica fuentes oficiales, comandos, versión estable y compatibilidad del scaffold de Bancolombia con Java 21 preferido, Gradle y Spring Boot. Usa el generador oficial. Si falta acceso, informa y limita el trabajo a tareas independientes. Nunca imites el scaffold.
- Dominio sin Spring. Casos de uso con puertos, adaptadores WebFlux y R2DBC, PostgreSQL y Flyway al inicio. Evita bloqueo y suscripciones manuales en negocio. API REST /api/v1, OpenAPI y errores RFC 9457.
- Angular estricto y standalone, Tailwind, CDK y gráficos con tablas. Objetivo WCAG 2.2 AA desde el primer componente. Verifica teclado, foco, contraste, zoom, lector y privacidad también en tecnologías de asistencia. Mantén evidencias manuales junto a axe.
- COP, es-CO, America/Bogota. BigDecimal y NUMERIC con escala y redondeo explícitos. Conserva precisión en API y cliente. Una fuente de saldos. Evita duplicar importes por etiquetas, pagos, metas y reintentos. Transferencias atómicas y neutras en patrimonio. Prueba concurrencia y anulaciones.
- Spring Security, propiedad por usuario, mínimo privilegio y secretos externos. Evalúa sesiones con cookies mediante ADR. Solo datos sintéticos en repositorio, pruebas y demos. Sin credenciales bancarias ni datos privados en logs.
- Prioriza reglas críticas con JUnit, Mockito, StepVerifier, WebTestClient y Testcontainers. Valida arquitectura y JaCoCo. Prueba componentes y flujos con Playwright y axe. Docker Compose y GitHub Actions según el plan. Nunca inventes resultados ni desactives pruebas.
