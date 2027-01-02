# Integración continua

El [flujo CI](../../.github/workflows/ci.yml) define tres trabajos independientes en Ubuntu 24.04 para cambios en main, pull requests dirigidos a main y ejecuciones manuales. Permisos de lectura del contenido, acciones fijadas por SHA, cancelación de ejecuciones reemplazadas en la misma referencia y sin credenciales de despliegue. Un fallo detiene el trabajo correspondiente. Exigir estos resultados para integrar una rama requiere una regla adicional en GitHub que no se ha configurado.

## Backend

En Linux con Temurin 21, ejecutar primero `export JAVA_TOOL_OPTIONS="-Djava.security.egd=file:/dev/./urandom"` en una terminal dedicada. El trabajo de backend replica la configuración de entropía del [Dockerfile](../../backend/deployment/Dockerfile) en las JVM de pruebas, PIT y verificación del JAR. La ruta con punto permite usar DRBG con la fuente del sistema y evita lecturas repetidas de NativePRNG en hilos reactivos al generar tokens CSRF. Mantener BlockHound activo. En Windows se usa la configuración predeterminada del JDK.

Desde la raíz con JDK 21, Docker y PowerShell 7.2+:

```powershell
.\backend\gradlew.bat -p backend clean validateStructure build jacocoTestReport --no-build-cache --console=plain
if ($LASTEXITCODE) { throw 'Falló la compilación o una comprobación' }
try { ./scripts/database.ps1 Verify } finally { ./scripts/database.ps1 Down }
```

Verify reinicia el PostgreSQL del proyecto. Down conserva los datos locales. En CI el runner es efímero y genera claves propias. Ver [guía de infraestructura](../../infrastructure/README.md).

- El scaffold valida las dependencias entre capas. Checkstyle revisa fuentes y pruebas de Java. Dos archivos inyectados por el generador se excluyen solo del análisis de estilo. Las pruebas de arquitectura se ejecutan.
- El build incluye JUnit y las tareas de mutación del scaffold. Se comprueba que los XML JaCoCo de app-service y reactive-web existan y tengan contenido. Los informes JUnit, Checkstyle y JaCoCo se solicitan como artefactos por siete días, incluso cuando falla una tarea previa. Los XML de JUnit excluyen los flujos de consola. Las aserciones fallidas pueden incluir valores de prueba. Usar solo datos sintéticos según la [guía de privacidad](../security/privacy.md).
- Consultar build/reports/jacoco.xml dentro de cada módulo. En el corte local del Día 07, app-service tenía una línea cubierta de cuatro y reactive-web catorce de catorce. Es una medición de las pruebas instrumentadas por Gradle. El arranque del JAR con PostgreSQL se ejecuta por separado.
- Model y usecase carecen de clases de negocio. Revisar la meta orientativa del 80 % cuando tengan código y dar prioridad a las reglas financieras críticas. No hay un umbral global de cobertura ni un análisis remoto de SonarQube.

## Frontend

Desde frontend con Node 24.24.0 y npm:

```sh
npm ci
npm run lint
npm run format:check
npm run build
npm run test:ci
```

Se utiliza el lockfile, sin regenerarlo. ESLint valida TypeScript y las plantillas Angular, incluidas las embebidas. Las advertencias hacen fallar el comando. Prettier comprueba src, e2e y la configuración de Playwright sin modificarlos. Vitest se ejecuta sin modo de vigilancia. Las reglas de plantillas complementan la [matriz de accesibilidad](../accessibility/matrix.md).

## Pruebas de extremo a extremo

El trabajo `e2e` usa el mismo JAR, migraciones y configuración de proxy que el desarrollo local, con destinos temporales. Necesitas JDK 21, Docker con Compose, Node 24.24.0 y PowerShell 7.2 o posterior disponible como `pwsh`. Deja libre el puerto 4200. Con las indicaciones de Java para Linux de esta página, ejecuta desde la raíz en PowerShell.

```powershell
if ($IsWindows) { ./backend/gradlew.bat -p backend :app-service:bootJar }
else { ./backend/gradlew -p backend :app-service:bootJar }
if ($LASTEXITCODE) { throw 'Falló la compilación del servicio' }
Set-Location frontend
npm ci
npx playwright install --only-shell chromium
npm run test:e2e
```

En el agente Ubuntu se añade `--with-deps` al instalar Chromium. Para consultar un resultado local desde frontend, ejecutar `npx playwright show-report playwright-report`. En GitHub Actions, abrir **CI**, descargar **e2e-accessibility**, extraer el archivo y abrir el informe con `npx playwright show-report <directorio>`. Se conserva siete días. Si la infraestructura falla antes de iniciar Playwright, revisar el primer paso fallido.

- El [arranque](../../scripts/e2e.ps1) prepara un contenedor PostgreSQL desechable con las funciones de acceso del proyecto, elige puertos efímeros de bucle local para la base y el servicio, y espera la disponibilidad de la API. El [proxy de pruebas](../../frontend/e2e/proxy.cjs) conserva el origen HTTPS. Playwright rechaza un servidor de interfaz existente. El cierre detiene los recursos propios incluso si fallan las aserciones.
- Cada caso parte de una identidad sintética nueva. Los datos financieros se crean desde el navegador. Un solo proceso de pruebas ejecuta cada recorrido en dos configuraciones de Chromium, sin reintentos automáticos. El entorno móvil emula una pantalla táctil de 360 × 780 y el escritorio usa 1280 × 800.
- Cada adjunto `axe-*.json` contiene versión, recuento de reglas superadas, infracciones, comprobaciones incompletas, selectores y anchos. Una infracción o un desbordamiento de página hace fallar el caso. Los resultados incompletos requieren inspección manual en la [matriz](../accessibility/matrix.md). La suite no acredita conformidad WCAG.
- Se publican los informes HTML de pruebas con sus adjuntos. Los registros del servicio, secretos de conexión, sesiones y trazas quedan fuera del artefacto. Consultar el [registro del Día 25](../development/daily/day-25.md) para los escenarios y límites.

## Mantenimiento

[Dependabot](../../.github/dependabot.yml) propone revisiones semanales de GitHub Actions, Gradle, npm, Compose y el Dockerfile. Hay un máximo de tres solicitudes abiertas por configuración de actualizaciones de versión. No existe fusión automática. Comprobar compatibilidad del scaffold, Node y PostgreSQL antes de integrar cambios. Una actualización mayor de PostgreSQL requiere planificar la migración del volumen.

Tras publicar, revisar la ejecución de los tres trabajos, descarga de informes y estado de Dependabot en GitHub. Nunca subir .env, logs completos del servicio ni datos reales. Referencias de [GitHub Actions](https://docs.github.com/en/actions/reference/workflows-and-actions/workflow-syntax) y [ecosistemas de Dependabot](https://docs.github.com/en/code-security/reference/supply-chain-security/supported-ecosystems-and-repositories).
