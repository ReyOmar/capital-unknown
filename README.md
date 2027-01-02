# Capital Unknown

*Know where your money goes.*

Proyecto personal de gestión financiera para entender cómo cambia el saldo de cada cuenta, en qué se gasta el dinero y cuánto queda disponible. La primera versión se enfocará en operaciones manuales en pesos colombianos.

**Día 26 · Seguridad y privacidad** — La [guía de privacidad](docs/security/privacy.md) explica qué datos se conservan, cómo proteger las exportaciones y qué límites tiene el modo de privacidad. Consulta las [pruebas de aislamiento y registros](docs/development/daily/day-26.md).

**Pruebas de extremo a extremo** — El [flujo de integración continua](.github/workflows/ci.yml) comprueba acceso, privacidad, saldos, corrección, pago de tarjeta y anulación en Chromium para escritorio y móvil emulado. Consulta los [escenarios](docs/development/daily/day-25.md) y la [guía de ejecución](docs/testing/quality.md).

**Auditoría de accesibilidad** — Usa Tab y Enter para saltar al contenido de la pantalla actual. Se corrigieron el foco de formularios, los mensajes de error y el contraste de los ejemplos de entrada. Consulta la [matriz por criterio](docs/accessibility/matrix.md) y las [pruebas con zoom y teclado](docs/development/daily/day-24.md).

**Preferencias de accesibilidad** — En Configuración puedes elegir tema, tamaño del texto, alto contraste, movimiento reducido y privacidad. Espera el aviso de guardado para conservar los cambios en tu perfil. La privacidad sustituye los importes y oculta gráficos, edición de cantidades e intercambio CSV. Consulta el [recorrido de verificación](docs/development/daily/day-23.md).

**Intercambio CSV** — En Movimientos, elige **Importar o exportar CSV**. Descarga la plantilla, revisa los errores y posibles duplicados y confirma solo las filas elegidas. La exportación contiene importes y notas de tus movimientos vigentes. Consulta el [formato CSV](docs/api/README.md) y la [evaluación de v0.2.0](docs/development/daily/day-22.md).

**Movimientos recurrentes** — En Recurrentes puedes programar ingresos o gastos semanales, quincenales (cada 15 días), mensuales o anuales. Puedes pausar y reanudar los recordatorios. Elige Revisar y confirma la fecha solo cuando se haya realizado la operación. Consulta el [recorrido de prueba](docs/development/daily/day-21.md).

**Presupuestos y metas** — En Presupuestos puedes configurar alertas y comparar el consumo por categoría o etiqueta con el mes anterior. En Metas puedes reservar dinero, retirarlo y consultar el ahorro mensual estimado. Inicio descuenta las reservas del disponible y mantiene el patrimonio. En Informes puedes comparar periodos y consultar la evolución mensual y el gasto por categoría y etiqueta. En Inicio puedes consultar el patrimonio, el disponible, los resultados del mes y los últimos cinco movimientos vigentes. La [aplicación Angular](frontend/README.md) incluye guía, navegación y temas. El [backend](backend/README.md) permite registrar, corregir, anular y consultar ingresos y gastos por API. En Movimientos puedes registrar ingresos y gastos, transferir entre cuentas propias y pagar tarjetas. Consulta la [verificación del MVP](docs/development/daily/day-15.md). El acceso requiere iniciar ambos servicios según la guía de la interfaz. La persistencia de las migraciones está verificada. La [API de cuentas](docs/api/README.md) permite crear, consultar, renombrar y archivar cuentas. En Categorías y etiquetas puedes personalizar el catálogo inicial y archivar elementos sin perder sus versiones anteriores.

## Primer recorrido del MVP

Una persona abre una cuenta con 100 000 COP, registra un gasto de 20 000 COP y transfiere 30 000 COP a una segunda cuenta que estaba en cero. Al final tiene 50 000 y 30 000 COP respectivamente. Su gasto sigue siendo 20 000 COP. Este ejemplo sintético resume el caso de integración verificado en el Día 15.

## Guía del repositorio

| Para… | Consultar |
| --- | --- |
| Entender el problema y el primer lanzamiento | [Visión](docs/product/vision.md) · [Alcance](docs/product/scope.md) |
| Revisar criterios de diseño e ingeniería | [Directrices originales](docs/product/brief.md) |
| Revisar el comportamiento esperado | [Catálogo y prioridades](docs/requirements/functional.md) · [Historias](docs/requirements/user-stories.md) · [Reglas financieras](docs/requirements/business-rules.md) |
| Estudiar el diseño | [Arquitectura](docs/architecture/overview.md) · [Decisiones](docs/adr/README.md) · [API](docs/api/README.md) |
| Verificar los dos proyectos | [Guía de calidad](docs/testing/quality.md) · [Infraestructura local](infrastructure/README.md) |
| Planificar una sesión | [Plan de 30 días](docs/development/roadmap.md) · [Backlog](docs/development/backlog.md) |
| Continuar el trabajo | [Progreso](docs/development/progress.md) · [Instrucciones](AGENTS.md) |
| Colaborar y revisar cambios | [Contribución](CONTRIBUTING.md) · [Historial](CHANGELOG.md) |

## Dirección técnica

El monorepo incluye la base del monolito modular con Java 21, Spring Boot 4.2.0 y WebFlux. El cliente utiliza Angular 22, CDK y Tailwind CSS. El backend requiere [PostgreSQL local](infrastructure/README.md). Accesibilidad, privacidad y precisión monetaria forman parte del diseño desde el inicio.

Proyecto independiente inspirado en [Scaffold Clean Architecture](https://github.com/bancolombia/scaffold-clean-architecture). Sin afiliación oficial con Bancolombia. Usa exclusivamente datos sintéticos al colaborar.
