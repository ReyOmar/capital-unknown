# Plan de desarrollo

Cada título identifica el objetivo de una sesión. Los números indican dependencias entre sesiones. Los días son estimaciones y los commits son sugerencias. Registrar tareas incompletas en [progreso](progress.md) antes de reanudar. Las versiones son candidatas sujetas a verificación. Ninguna implica publicar.

## Día 01 — Inicialización del proyecto

**Depende de** ninguna sesión previa.

- Inspeccionar el repositorio.
- Definir visión del producto.
- Documentar objetivos y alcance.
- Definir MVP.
- Crear README profesional inicial.
- Crear AGENTS.md.
- Crear CONTRIBUTING.md.
- Crear CHANGELOG.md inicial.
- Crear .gitignore apropiado.
- Crear .editorconfig.
- Crear roadmap completo.
- Crear registro de progreso.
- Crear backlog inicial.
- Definir convenciones de desarrollo.
- Crear plantillas de GitHub cuando corresponda.

**Aceptación** — Un clon permite retomar el plan con enlaces válidos y sin generar aplicaciones.

**Commit sugerido** `docs: define product and delivery plan`.

## Día 02 — Análisis de requerimientos

**Depende de** 01.

- Requerimientos funcionales.
- Requerimientos no funcionales.
- Reglas de negocio.
- Historias de usuario.
- Criterios de aceptación.
- Priorización MoSCoW.
- Definition of Done.
- Casos de uso principales.

**Aceptación** — Cada historia prioritaria enlaza reglas, pruebas y criterios medibles.

**Commit sugerido** `docs: specify MVP requirements`.

## Día 03 — Arquitectura y diseño

**Depende de** 02.

- Arquitectura C4.
- Modelo de dominio.
- Modelo entidad-relación.
- Diagramas de secuencia.
- Diseño de componentes.
- Decisiones arquitectónicas.
- Estrategia de consistencia financiera.
- Definición de límites del MVP.
- Contratos iniciales de API.

**Aceptación** — Diagramas y contratos explican propiedad, precisión, atomicidad y errores. ADR compara sesiones con JWT.

**Commit sugerido** `docs: model financial architecture`.

## Día 04 — Backend

**Depende de** 03.

- Verificar versiones oficiales.
- Generar backend con el scaffold de Bancolombia.
- Configurar Java y Gradle.
- Configurar arquitectura reactiva.
- Validar estructura.
- Ejecutar compilación y pruebas.
- Documentar comandos reproducibles.

**Aceptación** — Se documentan fuentes, matriz compatible y comandos oficiales. Wrapper compila y supera pruebas y validación de arquitectura.

**Commit sugerido** `build: generate reactive backend`.

## Día 05 — Frontend

**Depende de** 03.

- Inicializar Angular.
- Configurar TypeScript.
- Configurar Tailwind CSS.
- Crear tokens de diseño.
- Crear estructura de navegación.
- Configurar rutas.
- Crear componentes base accesibles.
- Crear estructura responsive.
- Incorporar tema inicial.

**Aceptación** — Compila en modo estricto y se puede navegar con teclado en móvil y escritorio.

**Commit sugerido** `build: initialize accessible Angular shell`.

## Día 06 — Infraestructura local

**Depende de** 04, 05.

- Docker Compose.
- PostgreSQL.
- Configuración de entornos.
- Migraciones Flyway.
- Configuración R2DBC.
- Health checks.
- Persistencia local mediante volúmenes.
- Datos sintéticos opcionales.
- Documentación de ejecución.

**Aceptación** — Una instalación limpia migra la base, responde al chequeo de salud y conserva datos tras reiniciar.

**Commit sugerido** `chore: provision local database`.

## Día 07 — Integración continua

**Depende de** 04–06.

- GitHub Actions.
- Compilación backend.
- Compilación frontend.
- Pruebas automatizadas.
- Validación de arquitectura.
- JaCoCo.
- Lint y formato.
- Dependabot.
- Documentación de calidad.

**Aceptación** — Los flujos cubren ambos proyectos y rechazan errores. Distinguir revisión local de ejecución remota.

**Commit sugerido** `ci: validate application builds`.

## Día 08 — Usuarios y autenticación

**Depende de** 07.

- Modelo de usuario.
- Perfil.
- Autenticación.
- Cierre de sesión.
- Protección de rutas.
- Propiedad de recursos.
- Interfaz de acceso.
- Pruebas.

**Aceptación** — Cerrar sesión invalida el acceso y un segundo usuario no puede leer el perfil ajeno.

**Commit sugerido** `feat: secure user sessions`.

## Día 09 — Dominio de cuentas

**Depende de** 08.

- Modelos.
- Reglas de negocio.
- Gateways.
- Casos de uso.
- Pruebas unitarias.

**Aceptación** — Pruebas distinguen activos y deudas y rechazan cuentas inválidas.

**Commit sugerido** `feat: model account lifecycle`.

## Día 10 — Persistencia y API de cuentas

**Depende de** 09, 06.

- Adaptadores R2DBC.
- Endpoints.
- DTO.
- Validaciones.
- Manejo de errores.
- OpenAPI.
- Pruebas de integración.

**Aceptación** — PostgreSQL conserva importes exactos y la API impide consultar o modificar cuentas ajenas.

**Commit sugerido** `feat: persist and expose accounts`.

## Día 11 — Interfaz de cuentas

**Depende de** 10, 05.

- Listado.
- Creación.
- Edición.
- Archivado.
- Saldo inicial.
- Validaciones.
- Estados vacíos.
- Pruebas de componentes.

**Aceptación** — Desde una lista vacía se crea, edita y archiva una cuenta con teclado y errores asociados.

**Commit sugerido** `feat: manage accounts in the UI`.

## Día 12 — Categorías y etiquetas

**Depende de** 11.

- Backend.
- Persistencia.
- API.
- Interfaz.
- Categorías predeterminadas.
- Etiquetas personalizadas.
- Validaciones.
- Pruebas.

**Aceptación** — Categorías y etiquetas persisten por usuario y un movimiento admite varias etiquetas.

**Commit sugerido** `feat: organize categories and tags`.

## Día 13 — Ingresos y gastos

**Depende de** 10, 12.

- Modelos.
- Casos de uso.
- Persistencia.
- Registro.
- Correcciones.
- Anulaciones.
- Cálculo consistente de saldos.
- Pruebas financieras.

**Aceptación** — Pruebas de registro, corrección y anulación recuperan el saldo esperado sin perder actualizaciones.

**Commit sugerido** `feat: record income and expenses`.

## Día 14 — Interfaz de movimientos

**Depende de** 13, 11.

- Registro rápido.
- Listado.
- Filtros.
- Búsqueda.
- Paginación.
- Selección de categorías.
- Selección de etiquetas.
- Edición y anulación.
- Pruebas.

**Aceptación** — Un gasto nuevo se encuentra por filtro, se corrige y se anula desde la interfaz.

**Commit sugerido** `feat: browse and edit transactions`.

## Día 15 — Transferencias y primera versión

**Depende de** 14.

- Transferencias internas.
- Operaciones atómicas.
- Idempotencia.
- Consistencia de saldos.
- Pruebas de concurrencia aplicables.
- Interfaz de transferencias.
- Verificación del MVP.
- Actualización de documentación.
- Preparación de v0.1.0.

**Aceptación** — Reintentar produce una sola transferencia. Un fallo revierte ambos lados. Patrimonio y gasto se conservan. Revisar MVP antes de v0.1.0.

**Commit sugerido** `feat: transfer funds atomically`.

## Día 16 — Dashboard financiero

**Depende de** 15.

- Patrimonio.
- Ingresos.
- Gastos.
- Balance.
- Dinero disponible.
- Últimos movimientos.

**Aceptación** — El resumen coincide con un libro sintético y contempla meses sin ingresos.

**Commit sugerido** `feat: summarize monthly finances`.

## Día 17 — Análisis financiero

**Depende de** 16.

- Distribución de gastos.
- Tendencias.
- Comparaciones.
- Gráficos accesibles.
- Tablas alternativas.
- Filtros temporales.

**Aceptación** — Tablas y gráficos coinciden por periodo y varias etiquetas no duplican importes globales.

**Commit sugerido** `feat: compare spending trends`.

## Día 18 — Presupuestos

**Depende de** 12, 13, 17.

- Modelo.
- Reglas.
- Persistencia.
- API.
- Interfaz.
- Pruebas.

**Aceptación** — Se puede guardar y editar un límite mensual por categoría o etiqueta con validación.

**Commit sugerido** `feat: set monthly budgets`.

## Día 19 — Seguimiento de presupuestos

**Depende de** 18.

- Progreso.
- Alertas.
- Límites.
- Comparaciones.
- Estados visuales accesibles.

**Aceptación** — Casos por debajo, en el límite y por encima muestran restantes y alertas comprensibles sin color.

**Commit sugerido** `feat: track budget thresholds`.

## Día 20 — Metas financieras

**Depende de** 19, 16.

- Creación.
- Aportes.
- Retiros.
- Progreso.
- Proyecciones.
- Cálculo de dinero reservado.
- Pruebas.

**Aceptación** — Aportes y retiros cambian el disponible y dejan intacto el patrimonio.

**Commit sugerido** `feat: track savings goals`.

## Día 21 — Movimientos recurrentes

**Depende de** 13, 20.

- Configuración.
- Frecuencias.
- Próximas fechas.
- Confirmación.
- Prevención de duplicados.
- Pruebas.

**Aceptación** — Probar fin de mes, pausa y reintento. Solo la confirmación genera un movimiento único.

**Commit sugerido** `feat: schedule recurring transactions`.

## Día 22 — Importación y exportación

**Depende de** 14, 21.

- CSV.
- Plantillas.
- Vista previa.
- Validaciones.
- Duplicados.
- Exportación.
- Preparación de v0.2.0.

**Aceptación** — Vista previa señala duplicados y errores. Importar requiere confirmación y exportar neutraliza fórmulas. Evaluar v0.2.0.

**Commit sugerido** `feat: exchange transactions through CSV`.

## Día 23 — Preferencias de accesibilidad

**Depende de** 22.

- Centro de preferencias.
- Alto contraste.
- Tamaños de texto.
- Reducción de movimiento.
- Modo de privacidad.
- Persistencia de configuración.

**Aceptación** — Preferencias sobreviven a la recarga y la privacidad oculta cifras también al lector de pantalla.

**Commit sugerido** `feat: persist accessibility preferences`.

## Día 24 — Auditoría de accesibilidad

**Depende de** 23.

- Teclado.
- Foco.
- Contraste.
- Formularios.
- Lectores de pantalla cuando estén disponibles.
- Zoom.
- Matriz de cumplimiento WCAG.
- Corrección de problemas identificados.

**Aceptación** — Matriz por criterio registra evidencias, barreras corregidas y pruebas manuales pendientes.

**Commit sugerido** `docs: record accessibility audit`.

## Día 25 — Pruebas end-to-end

**Depende de** 24, 07.

- Playwright.
- axe-core.
- Flujos financieros críticos.
- Estados de error.
- Pruebas responsive.
- Integración en CI.

**Aceptación** — La suite cubre éxito y error en móvil y escritorio y registra resultados de axe y Playwright.

**Commit sugerido** `test: automate critical user journeys`.

## Día 26 — Seguridad y privacidad

**Depende de** 25.

- Revisión de configuración.
- Propiedad de recursos.
- Manejo de errores.
- Protección de datos.
- Gestión de secretos.
- Sanitización de logs.
- Documentación de privacidad.

**Aceptación** — Accesos cruzados fallan y la revisión de logs, errores y configuración documenta riesgos residuales.

**Commit sugerido** `fix: harden data isolation`.

## Día 27 — Observabilidad y rendimiento

**Depende de** 26.

- Actuator.
- Micrometer.
- Métricas.
- Consultas SQL.
- Índices.
- Pruebas de carga locales con k6.
- Reporte de resultados reales.

**Aceptación** — Un ensayo reproducible con datos sintéticos informa tiempos, errores y condiciones de carga.

**Commit sugerido** `perf: measure local workload`.

## Día 28 — Despliegue y recuperación

**Depende de** 27.

- Dockerfiles.
- Docker Compose completo.
- Configuración de producción.
- Backups.
- Restauración verificada.
- Documentación operativa.
- Diseño de despliegue cloud y estimación de recursos.

**Aceptación** — Compose arranca desde cero y una restauración aislada reproduce datos de control. Diseño cloud sin aprovisionar.

**Commit sugerido** `build: package and verify recovery`.

## Día 29 — Presentación del proyecto

**Depende de** 28.

- README definitivo.
- Capturas reales con datos sintéticos.
- Diagramas actualizados.
- Documentación API.
- Guía de instalación.
- Guía de usuario.
- Guía de contribución.
- Evidencias de pruebas.
- Explicación de decisiones técnicas.

**Aceptación** — Guías reproducibles y capturas sintéticas corresponden al producto y sus limitaciones reales.

**Commit sugerido** `docs: prepare local project guides`.

## Día 30 — Estabilización

**Depende de** 29.

- Ejecutar validaciones completas.
- Corregir defectos pendientes.
- Verificar criterios de aceptación.
- Verificar ejecución desde una instalación limpia.
- Actualizar CHANGELOG.
- Documentar limitaciones conocidas.
- Preparar v1.0.0 si cumple los criterios.
- Definir roadmap posterior.

**Aceptación** — Instalación limpia y validaciones registradas. Justificar si procede v1.0.0 o detallar bloqueos y seguimiento.

**Commit sugerido** `chore: assess release readiness`.

## Después del Día 30

Evaluar OpenFinance en otro repositorio. Antes de integrar, estudiar el origen de movimientos, la referencia externa y la deduplicación mediante un puerto independiente del proveedor.
