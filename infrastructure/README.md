# PostgreSQL local

Requiere Docker con contenedores Linux, Compose con soporte para --wait, PowerShell 7.2 o posterior y Java 21. Ejecutar desde la raíz del repositorio. El backend ahora necesita PostgreSQL. La interfaz sigue siendo independiente.

```powershell
# En el equipo de desarrollo. Omitir si JAVA_HOME ya apunta al JDK 21.
$env:JAVA_HOME = Join-Path $env:LOCALAPPDATA 'CapitalUnknown\tools\jdk-21.0.13.1+2'
.\backend\gradlew.bat -p backend clean validateStructure build
.\scripts\database.ps1 Verify
.\scripts\database.ps1 Run
```

En Linux usar ./backend/gradlew y ejecutar el script con pwsh -File desde la raíz. En otra terminal comprobar `Invoke-RestMethod http://127.0.0.1:8080/actuator/health/readiness`. Esperar UP. Ctrl+C detiene el backend. Para parar PostgreSQL ejecutar `./scripts/database.ps1 Down`.

| Acción | Resultado |
| --- | --- |
| Up | Valida Compose, inicia PostgreSQL y espera conexiones TCP. El esquema lo migra el JAR al arrancar. |
| Verify | Arranca el JAR en puerto aleatorio, comprueba tres indicadores de salud, privilegios e historial, reinicia el servicio de base de datos y repite el arranque. Interrumpe otras conexiones locales al mismo proyecto. |
| Run | Inicia PostgreSQL y ejecuta el JAR existente con las credenciales de migración y aplicación. Recompilar después de cambiar el backend. |
| Down | Retira el contenedor y la red del proyecto. Conserva el volumen. |

## Configuración y recuperación

El script genera .env solo si falta, con tres valores aleatorios independientes. No copiar la plantilla vacía sobre el archivo generado. El formato admitido es una variable por línea, sin comillas, con valores alfanuméricos, guion o guion bajo. El archivo está excluido de Git. Protegerlo y evitar compartir salidas de inspección del contenedor. El puerto predeterminado es 55432 en 127.0.0.1. Si está ocupado, ajustar DB_PORT antes de arrancar. El script fuerza DB_HOST local. Las credenciales son solo de desarrollo.

PostgreSQL 17.12 Alpine está fijado por digest. El volumen capital-unknown_pgdata usa la ruta de datos de la versión 17. La inicialización crea roles y esquemas solo sobre un volumen vacío. Cambiar .env no cambia contraseñas ya creadas. Si se pierde el archivo, restaurar sus valores o rotar las claves desde una sesión administrativa autorizada. No eliminar el volumen para corregir una conexión.

Flyway usa JDBC con cu_migrator al iniciar y registra versiones en migrations. La primera migración configura los permisos de objetos futuros en finance. Calificar las tablas nuevas como finance.nombre y revisar permisos específicos de historial inmutable. Nunca editar una migración aplicada. La aplicación usa cu_app mediante R2DBC, sin privilegios de administración o creación. Liveness mide el proceso y readiness incluye R2DBC. El diagnóstico público oculta detalles.

V2 añade perfiles y V3 añade cuentas y comprobantes de reintentos. La apertura se conserva como NUMERIC(19,2). El saldo se deriva sin una columna mutable. V4 crea el catálogo individual para titulares existentes y nuevos, con versiones de cada clasificación y asociaciones históricas. V5 enlaza clasificaciones con revisiones financieras y calcula el saldo desde los efectos vigentes. Los comprobantes de edición de cuentas conservan el saldo de la respuesta original para reintentos. V6 incorpora el destino de las transferencias y deriva los dos efectos de la misma revisión. V7 conserva revisiones de límites mensuales vinculadas al catálogo del titular. V8 añade el umbral de alerta a cada presupuesto. V9 guarda metas y aportes o retiros firmados por titular. V10 registra series, cambios de pausa y comprobantes por fecha con claves únicas. V11 conserva el comprobante de cada importación sin retener el archivo. V12 almacena versiones de las preferencias de accesibilidad por titular. Verify valida V12 y los límites de escritura del rol de ejecución. La verificación usa el historial real de Flyway. Referencias en [imagen oficial](https://hub.docker.com/_/postgres), [Compose](https://docs.docker.com/compose/how-tos/startup-order/) y [Spring Boot](https://docs.spring.io/spring-boot/how-to/data-initialization.html).
