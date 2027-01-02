# Historial de cambios

## Sin publicar

### Corregido

- La API limita los detalles de los errores y aplica las cabeceras de privacidad antes de las comprobaciones de acceso. Los XML de JUnit omiten la salida de consola. Se amplió la verificación del aislamiento entre titulares. Ver el [Día 26](docs/development/daily/day-26.md).

- El enlace de salto conserva la ruta y lleva el foco al contenido. Los formularios asocian los errores con el campo correspondiente y Recurrentes descarta los avisos al cerrar. Se reforzó el contraste de los ejemplos de entrada. La [auditoría del Día 24](docs/development/daily/day-24.md) recoge las comprobaciones y los pendientes.

### Añadido

- Trabajo de Playwright y axe en GitHub Actions para comprobar operaciones financieras y errores en escritorio y móvil emulado. Usa PostgreSQL desechable y conserva el informe de navegador durante siete días. Ver el [Día 25](docs/development/daily/day-25.md).

- Centro de accesibilidad con tema del sistema, claro u oscuro, tres tamaños de texto, alto contraste, movimiento reducido y privacidad de importes. La migración V12 guarda las preferencias por perfil y admite reintentos.
- Intercambio CSV con plantilla, validaciones por fila, detección de coincidencias, confirmación de la selección y exportación protegida frente a fórmulas. V11 permite reintentar un lote sin duplicarlo.
- Recordatorios de ingresos y gastos con cuatro frecuencias, pausa y confirmación manual. V10 vincula cada fecha a un único movimiento y conserva el comprobante incluso tras una anulación.
- Seguimiento de presupuestos con alertas configurables, consumo, restante y comparación con el mes anterior. V8 conserva los límites existentes con umbral inicial del 80 %.
- Metas financieras con aportes, retiros, estado y proyección mensual. V9 registra las reservas y el panel descuenta su total del disponible sin modificar el patrimonio.

- Presupuestos mensuales por categoría de gasto o etiqueta en COP. La API conserva cada revisión, reconoce reintentos y rechaza ediciones obsoletas. La migración V7 incorpora los límites.

- Informes por periodo con comparación de ingresos, gastos y balance, evolución mensual y distribución por categorías y etiquetas. Las barras y las tablas comparten los mismos importes.

- Panel de Inicio con patrimonio, disponible, saldos por cuenta, ingresos, gastos, balance del mes, tasa de ahorro y cinco movimientos recientes. Incluye la consulta autenticada GET /api/v1/dashboard.

- Transferencias internas y pagos de tarjeta con revisión antes de confirmar, protección contra duplicados, consulta desde ambas cuentas y anulación conjunta. La migración V6 conserva los movimientos ordinarios y sus clasificaciones.

- Registro rápido de ingresos y gastos en Angular, búsqueda con filtros y paginación, edición, anulación confirmada e historial con consulta del saldo actualizado.

- Registro, corrección, historial y anulación de ingresos y gastos por API, con búsqueda paginada y saldos calculados sobre la versión vigente.

- Catálogo personal de 18 categorías iniciales y etiquetas personalizadas con icono, color, archivo y asociaciones múltiples por revisión.

- Interfaz de cuentas en COP con validación de importes, cambio de nombre, archivo confirmado y consulta de cuentas archivadas.

- API de cuentas con PostgreSQL, idempotencia, aislamiento por titular y control de concurrencia.

- Modelo de cuentas en COP con apertura fija, deuda firmada, renombrado, archivo y control de versión.

- Acceso con sesión de servidor, perfil propio, rutas privadas y cierre de sesión.

- Flujo de integración continua para Java y Angular, Checkstyle, ESLint, revisión de formato, informes JaCoCo y configuración de Dependabot.

- PostgreSQL local con Docker Compose, roles separados, migración Flyway, readiness R2DBC y prueba de persistencia.

- Interfaz Angular con ocho destinos, guía por pasos, temas y navegación por teclado. Se registraron pruebas iniciales de accesibilidad.

- Backend reactivo generado con Scaffold Clean Architecture 5.5.1, Gradle Wrapper, validación de arquitectura, pruebas de origen y diagnóstico local.

- Diseño del MVP con vistas C4, dominio, modelo relacional, secuencias, tres ADR y contrato OpenAPI inicial.

- Especificación del Día 02 con historias, prioridades MoSCoW, requisitos de calidad, reglas financieras y casos de aceptación sintéticos.

- Visión del producto, alcance del MVP y plan de 30 sesiones con seguimiento local.
- Instrucciones persistentes, guía de contribución y plantillas de GitHub.
- Convenciones de edición, finales de línea y exclusión de archivos locales y privados.
