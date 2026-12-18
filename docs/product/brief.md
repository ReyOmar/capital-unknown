# Directrices originales del producto

Referencia de planificación aportada por el propietario. Conserva la numeración original. Las secciones 16 y 17 se concretan en el [roadmap](../development/roadmap.md), AGENTS.md y el registro de progreso. Las capacidades y tecnologías descritas son objetivos pendientes de validación e implementación.

## 1. CONTEXTO DEL PROYECTO

Nombre: Capital Unknown

Slogan: Know where your money goes.

Capital Unknown es una plataforma web de gestión financiera
personal, accesible e inclusiva.

Su propósito es ayudar a las personas a comprender sus hábitos
financieros, administrar su dinero, controlar sus gastos,
planificar presupuestos y alcanzar metas financieras.

El propietario del proyecto utilizará la aplicación para gestionar
sus propias finanzas personales.

Es también un proyecto de portafolio profesional orientado a
demostrar competencias de ingeniería de software aplicables al
sector financiero y empresarial.

Se busca demostrar buenas prácticas durante todo el ciclo de vida
del software.

El proyecto está inspirado en las prácticas de ingeniería y
herramientas open source de Bancolombia, especialmente su
Scaffold Clean Architecture.

Es un proyecto personal independiente y no representa un producto
oficial de Bancolombia.

## 2. OBJETIVOS

- Construir una aplicación funcional y mantenible.
- Aplicar Clean Architecture.
- Aplicar principios SOLID, DRY, KISS y YAGNI con criterio.
- Implementar programación reactiva en el backend.
- Demostrar buenas prácticas de ingeniería de software.
- Incorporar accesibilidad desde el inicio.
- Incorporar seguridad y privacidad desde el diseño.
- Mantener documentación técnica profesional.
- Implementar integración continua.
- Permitir ejecución local reproducible.
- Facilitar futuras integraciones mediante puertos y adaptadores.
- Mantener una experiencia de usuario moderna y sencilla.
- Aprender durante el desarrollo.

## 3. FUENTES TÉCNICAS

Consulta prioritariamente la documentación oficial.

Bancolombia Scaffold Clean Architecture:
https://github.com/bancolombia/scaffold-clean-architecture

Documentación:
https://bancolombia.github.io/scaffold-clean-architecture/

Spring:
https://spring.io/

Angular:
https://angular.dev/

PostgreSQL:
https://www.postgresql.org/docs/

WCAG:
https://www.w3.org/TR/WCAG22/

Antes de generar el backend, verifica la versión estable disponible
del scaffold, sus comandos actuales, sus requisitos y la matriz de
compatibilidad con Java, Gradle y Spring Boot.

No inventes comandos del plugin, versiones ni dependencias.

Utiliza el generador oficial para crear el backend.

No recrees manualmente una estructura que aparente haber sido
generada por el scaffold.

Si no tienes acceso a la documentación o al plugin, explica la
limitación y continúa únicamente con las tareas independientes.

Registra las versiones elegidas y su justificación.

## 4. STACK TECNOLÓGICO

### Backend

- Java 21 LTS como versión preferida.
- Spring Boot.
- Gradle Wrapper.
- Bancolombia Scaffold Clean Architecture.
- Spring WebFlux.
- Project Reactor.
- Spring Data R2DBC.
- PostgreSQL.
- Flyway para migraciones.
- Spring Security.
- Bean Validation cuando corresponda.
- OpenAPI.
- Spring Boot Actuator.
- Micrometer.
- JUnit 5.
- Mockito.
- Reactor Test y StepVerifier.
- Testcontainers.
- JaCoCo.

Selecciona versiones estables y compatibles.

Documenta cualquier desviación justificada del stack.

Flyway puede utilizar JDBC durante la inicialización sin introducir
operaciones bloqueantes en los flujos reactivos de la aplicación.

### Frontend

- Angular estable y compatible con la versión de Node seleccionada.
- TypeScript en modo estricto.
- Standalone Components.
- Angular Signals cuando aporten valor.
- RxJS.
- Reactive Forms.
- Angular Router.
- Tailwind CSS.
- Angular CDK y CDK A11y cuando corresponda.
- Apache ECharts.
- Playwright.
- axe-core.
- Herramientas de pruebas unitarias compatibles con Angular.

### Infraestructura

- Docker.
- Docker Compose.
- GitHub Actions.
- PostgreSQL.
- Variables de entorno.
- Archivos .env.example sin credenciales reales.
- Scripts reproducibles.
- k6 para pruebas de rendimiento.
- SonarQube cuando su configuración sea viable.

No agregar Redis, Kafka, RabbitMQ, Kubernetes o microservicios
hasta que exista un problema concreto que justifique su uso.

## 5. ARQUITECTURA

Utilizar un monorepo con un backend de arquitectura limpia
organizado como monolito modular.

Estructura raíz deseada:

~~~text
capital-unknown/
├── .github/
│   ├── workflows/
│   ├── ISSUE_TEMPLATE/
│   └── pull_request_template.md
├── backend/
├── frontend/
├── infrastructure/
├── docs/
├── scripts/
├── AGENTS.md
├── README.md
├── CHANGELOG.md
├── CONTRIBUTING.md
├── SECURITY.md
├── .editorconfig
├── .gitignore
└── .env.example
~~~

Crear los archivos y directorios progresivamente cuando tengan
contenido útil.

La estructura interna del backend debe respetar las convenciones
reales del scaffold oficial de Bancolombia.

Principios de arquitectura:

- Separación entre dominio, casos de uso e infraestructura.
- Inversión de dependencias.
- El dominio no debe depender de Spring ni de implementaciones
  concretas de infraestructura.
- Los casos de uso no deben conocer controladores ni detalles SQL.
- Utilizar gateways o puertos para dependencias externas.
- Implementar adaptadores de persistencia.
- Separar modelos de dominio, modelos de persistencia y DTO
  cuando exista una responsabilidad diferente.
- Evitar exponer entidades de persistencia mediante la API.
- Centralizar el manejo de errores.
- Validar las reglas de negocio en el dominio.
- Mantener límites transaccionales claros.
- Utilizar Mono y Flux de acuerdo con las convenciones del scaffold.
- Evitar block() y subscribe() manuales en flujos de negocio.
- No introducir llamadas bloqueantes en los event loops.
- Evitar abstracciones innecesarias.

Paquete base sugerido:

com.capitalunknown

## 6. ALCANCE FUNCIONAL

### 6.1 Usuarios

- Inicio y cierre de sesión.
- Perfil personal.
- Nombre.
- Correo electrónico.
- Moneda preferida.
- Zona horaria.
- Preferencias de accesibilidad.
- Preferencias visuales.
- Aislamiento de información entre usuarios.

El producto puede iniciar como una aplicación personal de un
único usuario, manteniendo la propiedad explícita de los datos
para permitir su evolución.

### 6.2 Cuentas financieras

Permitir administrar cuentas como:

- Efectivo.
- Cuentas de ahorros.
- Cuentas corrientes.
- Billeteras digitales.
- Tarjetas de crédito.
- Otras cuentas personalizadas.

Cada cuenta debe permitir, según su naturaleza:

- Nombre personalizado.
- Tipo.
- Saldo inicial.
- Moneda.
- Color.
- Icono.
- Estado activo o archivado.
- Fecha de creación.
- Consulta de movimientos.
- Inclusión en el patrimonio.

Las tarjetas de crédito deben distinguir las obligaciones de los
activos.

Permitir registrar pagos de tarjetas como transferencias que
reducen la deuda sin duplicar los gastos.

La gestión completa de créditos, cuotas e intereses puede quedar
para una versión posterior.

### 6.3 Movimientos

Tipos iniciales:

- INCOME.
- EXPENSE.
- TRANSFER.
- ADJUSTMENT.

Cada movimiento incluirá:

- Identificador.
- Usuario propietario.
- Cuenta.
- Cuenta destino cuando corresponda.
- Importe.
- Moneda.
- Descripción.
- Categoría.
- Etiquetas.
- Fecha efectiva.
- Notas opcionales.
- Estado.
- Fecha de creación.
- Fecha de actualización.

Permitir:

- Registrar movimientos.
- Consultar movimientos.
- Corregir movimientos.
- Anular movimientos.
- Buscar por descripción.
- Filtrar por cuenta.
- Filtrar por categoría.
- Filtrar por etiquetas.
- Filtrar por rango de fechas.
- Filtrar por monto.
- Ordenar.
- Paginar.
- Mostrar historial cuando corresponda.

### 6.4 Categorías

Categorías predeterminadas de gastos:

- Alimentación.
- Vivienda.
- Transporte.
- Salud.
- Educación.
- Entretenimiento.
- Servicios.
- Suscripciones.
- Compras.
- Mascotas.
- Deudas.
- Otros.

Categorías predeterminadas de ingresos:

- Salario.
- Trabajo independiente.
- Rendimientos.
- Regalos.
- Reembolsos.
- Otros.

Permitir categorías personalizadas con nombre, color e icono.

### 6.5 Etiquetas

Un movimiento puede tener múltiples etiquetas.

Ejemplos:

- restaurantes
- domicilios
- amigos
- vacaciones
- trabajo
- gastos-hormiga
- videojuegos
- fin-de-semana
- necesario
- impulsivo

Permitir crear, editar, archivar, filtrar y consultar estadísticas
por etiquetas.

Una categoría representa la clasificación principal.

Las etiquetas representan dimensiones adicionales de análisis.

Evitar duplicar importes en totales cuando un mismo movimiento
tenga varias etiquetas.

### 6.6 Transferencias

- Transferencias entre cuentas propias.
- Validación de propiedad de ambas cuentas.
- Validación de cuentas activas.
- Validación de cuenta origen diferente a destino.
- Consistencia transaccional.
- Protección frente a solicitudes duplicadas.
- Trazabilidad de la operación.
- Reversión consistente.

Las transferencias internas no representan ingresos ni gastos.

### 6.7 Presupuestos

- Presupuestos mensuales.
- Presupuestos por categoría.
- Presupuestos por etiqueta.
- Límites personalizados.
- Porcentaje consumido.
- Dinero restante.
- Alertas configurables.
- Comparación con periodos anteriores.

### 6.8 Metas financieras

Permitir crear metas como:

- Comprar un computador.
- Fondo de emergencia.
- Viaje.
- Vivienda.
- Educación.
- Compra de vehículo.

Cada meta debe incluir:

- Nombre.
- Descripción.
- Importe objetivo.
- Importe reservado.
- Fecha objetivo opcional.
- Aportes.
- Retiros.
- Progreso.
- Estado.
- Ahorro mensual estimado.

El dinero reservado para una meta sigue formando parte del
patrimonio y no debe contabilizarse dos veces.

### 6.9 Movimientos recurrentes

- Ingresos recurrentes.
- Gastos recurrentes.
- Suscripciones.
- Frecuencia semanal.
- Frecuencia quincenal.
- Frecuencia mensual.
- Frecuencia anual.
- Próxima fecha.
- Pausar y reanudar.
- Recordatorios.
- Confirmación antes de registrar movimientos reales.

Evitar duplicados durante la generación de recurrencias.

Definir el comportamiento de fechas como el día 31 de cada mes.

### 6.10 Dashboard

Mostrar:

- Patrimonio neto.
- Saldo de cuentas.
- Dinero disponible.
- Ingresos del mes.
- Gastos del mes.
- Balance mensual.
- Tasa de ahorro.
- Distribución por categorías.
- Distribución por etiquetas.
- Evolución mensual.
- Próximos pagos.
- Progreso de metas.
- Presupuestos.
- Últimos movimientos.

Incluir estados de carga, error, datos vacíos y primera utilización.

### 6.11 Importación y exportación

- Exportar movimientos en CSV.
- Importar movimientos desde CSV.
- Plantilla de importación.
- Vista previa.
- Validación de datos.
- Reporte de filas inválidas.
- Detección de posibles duplicados.
- Confirmación antes de importar.
- Protección frente a fórmulas peligrosas al exportar CSV.

Utilizar exclusivamente datos sintéticos en pruebas, documentación,
capturas de pantalla y demostraciones públicas.

## 7. REGLAS FINANCIERAS

Estas reglas deben redactarse formalmente y contar con pruebas.

- La moneda inicial será COP.
- La configuración regional será es-CO.
- La zona horaria inicial será America/Bogota.
- Usar BigDecimal para dinero en Java.
- Usar NUMERIC en PostgreSQL.
- Evitar float y double para cálculos monetarios.
- Definir precisión, escala y redondeo explícitamente.
- Evitar pérdida de precisión monetaria en JavaScript.
- Definir el contrato de importes en la API.
- Mantener una única fuente de verdad para los saldos.
- Los importes ordinarios deben ser positivos.
- Definir explícitamente la dirección de los ajustes.
- Las transferencias no alteran el patrimonio total.
- Las metas no crean dinero adicional.
- Los pagos de tarjetas no duplican gastos.
- Los ajustes de saldo no deben distorsionar los informes
  ordinarios de ingresos y gastos.
- Las modificaciones y anulaciones deben conservar consistencia.
- Evitar actualizaciones perdidas por concurrencia.
- Los movimientos futuros no deben confundirse con movimientos
  ya realizados.
- La información de un usuario debe permanecer aislada.
- Evitar operaciones duplicadas por reintentos.
- Los periodos financieros deben respetar la zona horaria.
- Definir el resultado de la tasa de ahorro cuando no existan
  ingresos.
- No sumar diferentes monedas sin una política de conversión.

La primera versión puede trabajar exclusivamente con COP.

Documentar las fórmulas de cada indicador financiero.

## 8. DISEÑO UI/UX

El producto debe tener una identidad visual propia.

Nombre visible: Capital Unknown.

Diseñar una aplicación fintech moderna, minimalista, profesional y
agradable para el uso cotidiano.

Dirección visual sugerida:

- Fondos neutros.
- Verde esmeralda como acento principal.
- Tonos grafito.
- Tipografía Inter o una alternativa equivalente.
- Espaciado consistente.
- Bordes redondeados moderados.
- Iconografía coherente.
- Gráficos claros.
- Jerarquía visual marcada.
- Diseño responsive mobile-first.

Paleta de referencia inicial:

- Primary: #047857
- Accent: #34D399
- Dark background: #0F172A
- Light background: #F8FAFC
- Primary text: #0F172A

Verificar contraste real en todas las combinaciones utilizadas.

No copiar el diseño, logotipos ni identidad de Bancolombia
u otras aplicaciones financieras.

Evitar interfaces genéricas sobrecargadas de tarjetas, gradientes
y elementos decorativos.

La aplicación debe priorizar la lectura rápida de la información
financiera y permitir registrar un gasto con pocos pasos.

### Navegación principal

- Inicio.
- Movimientos.
- Cuentas.
- Presupuestos.
- Metas.
- Recurrentes.
- Informes.
- Configuración.

Incluir un acceso rápido para registrar movimientos.

En escritorio utilizar navegación lateral cuando sea conveniente.

En dispositivos móviles priorizar las acciones frecuentes y una
navegación cómoda.

Utilizar español para todos los textos visibles de la interfaz.

## 9. ACCESIBILIDAD E INCLUSIÓN

La accesibilidad es un requisito transversal desde el primer
componente desarrollado.

Objetivo de conformidad WCAG 2.2 AA.

Implementar progresivamente:

- HTML semántico.
- Navegación completa mediante teclado.
- Foco visible.
- Orden de tabulación lógico.
- Enlace para saltar al contenido principal.
- Gestión de foco en modales.
- Etiquetas accesibles en formularios.
- Mensajes de error asociados a los campos.
- Compatibilidad con lectores de pantalla.
- Contraste suficiente.
- Texto escalable.
- Reflow.
- Modo claro.
- Modo oscuro.
- Alto contraste.
- Reducción de movimiento.
- Respeto por preferencias del sistema operativo.
- Lenguaje sencillo.
- Alternativas textuales y tablas para gráficos.
- Indicadores independientes del color.
- Tamaños adecuados para objetivos táctiles.
- Centro de preferencias de accesibilidad.
- Modo de privacidad para ocultar cantidades financieras.

El modo de privacidad también debe considerar el contenido
expuesto a tecnologías de asistencia.

Utilizar ARIA únicamente cuando sea necesario.

Incorporar pruebas automatizadas con axe-core y verificaciones
manuales de teclado, zoom y lectores de pantalla.

No afirmar conformidad WCAG completa únicamente por superar
pruebas automatizadas.

Mantener una matriz de criterios, evidencias y pendientes.

## 10. SEGURIDAD Y PRIVACIDAD

La aplicación podrá almacenar información financiera personal.

Aplicar:

- Protección de credenciales.
- Hash seguro de contraseñas.
- Autenticación y autorización con Spring Security.
- Validación de propiedad de recursos.
- Validación de entradas.
- Manejo seguro de sesiones.
- Política de CORS explícita.
- Protección CSRF cuando corresponda.
- Cookies seguras y HttpOnly cuando corresponda.
- Principio de mínimo privilegio.
- Configuración mediante variables de entorno.
- Manejo centralizado de excepciones.
- Exclusión de información sensible en logs.
- Respuestas de error sin detalles internos innecesarios.
- Protección de exportaciones.
- Backups y restauración.
- Dependencias actualizadas.
- Separación de entornos.

Para una aplicación web personal del mismo origen, evaluar primero
el uso de sesiones seguras mediante cookies antes de introducir
JWT y mecanismos de renovación.

Registrar la decisión mediante un ADR.

Nunca incluir en Git:

- Contraseñas reales.
- Tokens.
- Archivos .env con valores privados.
- Extractos bancarios reales.
- Datos financieros personales.
- Backups de bases de datos.
- Información personal.
- Certificados privados.

No publicar la aplicación con datos reales en una demostración
pública.

No solicitar credenciales bancarias ni implementar conexiones a
bancos reales durante este proyecto.

## 11. API

Utilizar API REST versionada.

Prefijo sugerido:

/api/v1

Recursos previstos:

/api/v1/auth
/api/v1/users
/api/v1/accounts
/api/v1/transactions
/api/v1/transfers
/api/v1/categories
/api/v1/tags
/api/v1/budgets
/api/v1/goals
/api/v1/recurring-transactions
/api/v1/dashboard
/api/v1/reports
/api/v1/preferences
/api/v1/imports
/api/v1/exports

- Documentar mediante OpenAPI.
- Utilizar códigos HTTP apropiados.
- Aplicar paginación cuando corresponda.
- Implementar filtros consistentes.
- Definir DTO de entrada y salida.
- Utilizar respuestas de error compatibles con RFC 9457.
- Documentar ejemplos con información ficticia.
- Mantener contratos consistentes entre frontend y backend.

## 12. ESTRATEGIA DE PRUEBAS

Backend:

- Pruebas unitarias de dominio.
- Pruebas de casos de uso.
- Pruebas de reglas financieras.
- Mockito.
- StepVerifier.
- WebTestClient.
- Pruebas de integración con PostgreSQL mediante Testcontainers.
- Pruebas de persistencia.
- Pruebas de asignación de propiedad de datos.
- Pruebas de límites transaccionales.
- Pruebas de concurrencia cuando corresponda.
- Validación de arquitectura proporcionada por el scaffold.

Frontend:

- Pruebas unitarias.
- Pruebas de componentes.
- Pruebas de formularios.
- Pruebas de estados vacíos y de error.
- Pruebas de accesibilidad.
- Pruebas E2E con Playwright.

Objetivo orientativo:

- Cobertura mínima del 80 % en dominio y casos de uso.
- Cobertura rigurosa de reglas financieras críticas.

Priorizar la utilidad de las pruebas sobre el porcentaje.

No crear pruebas triviales para aumentar artificialmente métricas.

## 13. DOCUMENTACIÓN

Mantener documentación en español.

Utilizar inglés para código fuente, identificadores, nombres de
clases, métodos y mensajes de commits.

Crear progresivamente:

~~~text
docs/
├── product/
│   ├── vision.md
│   ├── scope.md
│   ├── personas.md
│   └── roadmap.md
├── requirements/
│   ├── functional.md
│   ├── non-functional.md
│   ├── business-rules.md
│   └── user-stories.md
├── architecture/
│   ├── overview.md
│   ├── c4-context.md
│   ├── c4-container.md
│   ├── c4-component.md
│   ├── domain-model.md
│   ├── entity-relationship.md
│   └── sequence-diagrams.md
├── adr/
│   ├── README.md
│   └── template.md
├── api/
├── accessibility/
├── testing/
├── operations/
├── security/
├── development/
│   ├── roadmap.md
│   ├── progress.md
│   ├── backlog.md
│   └── daily/
└── assets/
~~~

Utilizar diagramas Mermaid compatibles con GitHub.

Documentar decisiones relevantes mediante Architecture Decision
Records con:

- Estado.
- Contexto.
- Alternativas consideradas.
- Decisión.
- Consecuencias.

Generar documentación útil y coherente con el estado real del
proyecto.

No presentar funcionalidades pendientes como implementadas.

## 14. GESTIÓN DEL PROYECTO

Organizar el trabajo mediante historias de usuario.

Formato:

HU-001 — Nombre

Como [tipo de usuario],
quiero [acción],
para [beneficio].

Incluir:

- Descripción.
- Prioridad.
- Criterios de aceptación.
- Dependencias.
- Escenarios de prueba.
- Definition of Done.

Utilizar prioridades:

- Must Have.
- Should Have.
- Could Have.
- Won't Have for Now.

Mantener un backlog local compatible con su posterior
incorporación a GitHub Issues y GitHub Projects.

Crear plantillas de:

- Bug report.
- Feature request.
- User story.
- Pull request.

No crear issues remotos ni publicar contenido en GitHub sin que
se solicite explícitamente.

## 15. CONVENCIONES GIT

Utilizar Conventional Commits.

Tipos:

- feat
- fix
- docs
- refactor
- test
- chore
- ci
- perf
- build
- style
- revert

Ejemplos:

feat(accounts): implement account creation use case
test(transactions): cover expense validation rules
docs(architecture): add financial domain model
fix(budgets): correct monthly spending calculation
ci: configure backend validation workflow

Cada sesión diaria debe generar entre uno y tres commits
significativos cuando exista trabajo suficiente.

No fragmentar artificialmente cambios para aumentar el número de
commits.

No crear commits vacíos.

No modificar fechas de commits.

No fabricar historial de contribuciones.

No agregar atribuciones de coautoría sin autorización.

Antes de cada commit:

1. Revisar git status.
2. Revisar los cambios realizados.
3. Ejecutar validaciones aplicables.
4. Incluir únicamente archivos relacionados.
5. Verificar que no existan secretos ni información personal.
6. Crear el commit local con un mensaje descriptivo.

Tienes autorización para crear commits locales de las tareas
diarias completadas.

No ejecutar git push automáticamente.

No modificar el historial existente.

No ejecutar operaciones destructivas.

No alterar cambios locales ajenos a la tarea actual.

Si Git no tiene configurada una identidad, informa al usuario
sin inventar nombres ni correos electrónicos.

## 18. PROCESO DE TRABAJO DIARIO

Para cada día:

1. Analiza el estado actual del proyecto.
2. Explica brevemente el objetivo.
3. Presenta un plan corto.
4. Implementa las tareas del día.
5. Agrega pruebas relevantes.
6. Ejecuta las validaciones disponibles.
7. Corrige los problemas encontrados.
8. Actualiza la documentación.
9. Actualiza el registro de progreso.
10. Revisa el diff.
11. Crea los commits locales correspondientes.
12. Presenta el resumen final.

No avances automáticamente al siguiente día.

No solicites confirmación para cada archivo o decisión rutinaria.

Resuelve autónomamente decisiones técnicas razonables y
documéntalas.

Solicita aclaración cuando exista una ambigüedad importante que
afecte el producto o una operación irreversible.

## 19. ENFOQUE EDUCATIVO

Estoy desarrollando este proyecto para utilizarlo personalmente,
mejorar mis competencias y prepararme profesionalmente.

Al terminar cada sesión explícame en español:

- Qué implementamos.
- Por qué lo implementamos así.
- Qué conceptos de ingeniería se aplicaron.
- Qué alternativas existían.
- Qué ventajas y desventajas tiene la decisión.
- Qué archivos son importantes para estudiar.
- Cómo ejecutar y verificar el resultado.
- Qué preguntas podrían hacerme en una entrevista técnica.
- Qué debería ser capaz de explicar sin ayuda.

Incluye entre tres y cinco preguntas de entrevista relacionadas
con el trabajo del día y una respuesta orientativa para cada una.

Evita generar complejidad que no pueda justificarse.

Quiero comprender y poder defender técnicamente el código.

## 20. FUTURA INTEGRACIÓN CON OPENFINANCE

En el futuro desarrollaré un segundo proyecto independiente
llamado OpenFinance.

Su repositorio será diferente.

OpenFinance se encargará de agregar información financiera
procedente de proveedores externos simulados o APIs autorizadas.

Capital Unknown podrá consumir información de ese sistema en una
versión posterior.

Durante el diseño actual:

- Mantener independencia entre ambos proyectos.
- Considerar el origen de los movimientos.
- Permitir futuras referencias externas.
- Considerar mecanismos de deduplicación.
- Evitar acoplar el dominio a un proveedor financiero específico.
- Registrar la posible integración en el roadmap futuro.

No implementar OpenFinance durante estos 30 días.

No crear microservicios preventivamente.

## 21. CRITERIOS DE CALIDAD

- No inventar resultados de pruebas.
- No reportar compilaciones exitosas sin ejecutarlas.
- No crear métricas falsas.
- No incluir badges que indiquen resultados inexistentes.
- No simular funcionalidades terminadas.
- No ocultar errores.
- No desactivar pruebas para obtener una compilación exitosa.
- No introducir dependencias innecesarias.
- No utilizar datos financieros reales.
- No dejar credenciales en el código.
- No generar documentación desconectada de la implementación.
- Mantener coherencia entre código y documentación.
- Utilizar comentarios para explicar decisiones relevantes.
- Priorizar código legible y mantenible.
