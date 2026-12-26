# Capital Unknown · Backend

Base reactiva generada el Día 04. El diagnóstico de salud es público. Desde el Día 06 requiere [PostgreSQL local](../infrastructure/README.md). Se ofrece autenticación por sesión y perfil propio. Las pruebas de integración requieren Docker activo. El [contrato OpenAPI](../docs/api/README.md) identifica las rutas disponibles y las futuras. Usar solo en local con datos sintéticos.

## Ejecutar desde un clon

Requisitos para reproducir el entorno probado: JDK 21, JAVA_HOME apuntando al JDK y acceso a la red para descargar Gradle y dependencias la primera vez. Desde la raíz en PowerShell, si se usa el JDK instalado para esta sesión:

```powershell
$env:JAVA_HOME = Join-Path $env:LOCALAPPDATA 'CapitalUnknown\tools\jdk-21.0.13.1+2'
Set-Location backend
.\gradlew.bat clean validateStructure build
Set-Location ..
.\scripts\database.ps1 Run
```

Con otro JDK 21 poner su ruta en JAVA_HOME. En Linux o macOS sustituir el ejecutable por `./gradlew`. El Wrapper descarga Gradle y verifica la suma SHA-256 de su distribución. No hace falta instalar Gradle globalmente.

En otra terminal, ejecutar `Invoke-RestMethod http://127.0.0.1:8080/actuator/health`. Se espera status UP. También están disponibles los sufijos /liveness y /readiness. Detener el proceso con Ctrl+C. Para comprobar el artefacto con PostgreSQL y reiniciar la base desde la raíz:

```powershell
.\scripts\database.ps1 Verify
```

El puerto se configura con SERVER_PORT y la interfaz con SERVER_ADDRESS. Conservar el valor predeterminado 127.0.0.1 hasta contar con controles de acceso. La exposición web de Actuator está limitada a health. El cliente usa el mismo origen. El Dockerfile es una plantilla generada pendiente de validación en la sesión de despliegue.

## Matriz y procedencia

| Componente | Selección | Criterio |
| --- | --- | --- |
| Scaffold Clean Architecture | 5.5.1 | Coincidieron la [publicación estable](https://github.com/bancolombia/scaffold-clean-architecture/releases/tag/v5.5.1) y los [metadatos de publicación](https://plugins.gradle.org/m2/co/com/bancolombia/cleanArchitecture/co.com.bancolombia.cleanArchitecture.gradle.plugin/maven-metadata.xml) al generar. |
| JDK | Temurin 21.0.13.1+2 | [El generador](https://github.com/bancolombia/scaffold-clean-architecture/blob/v5.5.1/docs/docs/tasks/1-generate-project.md) admite 17, 21 y 25. Se eligió 21 LTS por preferencia del proyecto, aunque 25 es el predeterminado. |
| Gradle | 9.9.3 | Igual al [Wrapper del scaffold](https://github.com/bancolombia/scaffold-clean-architecture/blob/v5.5.1/gradle/wrapper/gradle-wrapper.properties). La [guía de esa versión](https://github.com/bancolombia/scaffold-clean-architecture/blob/v5.5.1/docs/docs/2-getting-started.md) requiere 9.4.1 o superior. |
| Spring Boot | 4.2.0 | Versión resuelta por el plugin. [Spring Boot](https://docs.spring.io/spring-boot/4.2/system-requirements.html) admite Java 17 a 27 y Gradle 9.x. |

## Cómo se generó

Referencia histórica para un directorio vacío. No ejecutar estos pasos en el backend existente. El archivo inicial build.gradle contenía únicamente:

```groovy
plugins {
    id 'co.com.bancolombia.cleanArchitecture' version '5.5.1'
}
```

Se usó Gradle 9.9.3 local para el arranque:

```powershell
gradle wrapper --gradle-version 9.9.3 --gradle-distribution-sha256-sum 4f2135b741f272acc88c168a52202a0a63fceee0cd61ee753da79694cd2b1e4b
gradle ca --name=CapitalUnknown --package=com.capitalunknown --type=reactive --java-version=21 --metrics=true
gradle gep --type=webflux --router=true
```

El plugin informa que sus analíticas están activadas por defecto y ofrece `gradle analytics --enabled false`. Revisar esta opción antes de generar módulos adicionales. No enviar datos privados al generador.

## Módulos y pruebas

- domain/model y domain/usecase aplican las reglas de las cuentas sin Spring.
- infrastructure/driven-adapters/postgres implementa perfiles y cuentas en R2DBC. La operación write bloquea la fila del titular, recupera el resultado previo o confirma la cuenta y su comprobante en una misma transacción. El permiso de bloqueo se limita a una columna de valor fijo.
- MovementUseCases coordina las escrituras de ingresos y gastos. PostgresMovements conserva las revisiones, mientras que la vista finance.account_balance calcula el saldo de cada cuenta. Ver el [protocolo de escritura](../docs/architecture/consistency.md).
- SessionIntegrationTest crea PostgreSQL 17 desechable mediante Testcontainers, aplica Flyway y verifica el contrato HTTP con WebTestClient.
- infrastructure/entry-points/reactive-web aporta WebFlux, los filtros de origen y cabeceras. Las rutas de muestra del generador se conservan en src/test para evitar respuestas de éxito ficticias en producción.
- applications/app-service ensambla el servicio. La prueba de descubrimiento usa una clase de prueba sin anotaciones. El scaffold inyecta las pruebas de arquitectura al validar.
- Consultar los resultados JUnit en build/test-results/test de cada módulo y los informes correspondientes en build/reports. El build también ejecuta PIT para reactive-web. Las cifras actuales no representan cobertura de reglas financieras.

Ver [arquitectura](../docs/architecture/overview.md).
