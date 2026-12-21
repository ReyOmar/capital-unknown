# Día 04 — Backend reactivo

Inicio en main limpio, alineado con origin/main en `47e64b5`. Se revisaron las instrucciones, el roadmap, el progreso, el backlog y la arquitectura. El commit `4c54643` contiene el backend. Para localizar el cierre usar `git log -1 --oneline -- docs/development/daily/day-04.md`.

## Generación y alcance

Se verificaron la publicación estable, los metadatos de Gradle, las opciones del plugin y los requisitos de Spring. La [guía del backend](../../../backend/README.md) registra enlaces, matriz y comandos. Se comprobaron las sumas de Temurin, de la distribución de Gradle y del JAR del Wrapper. Se instalaron las herramientas de arranque fuera del repositorio sin modificar el PATH global.

Se generó CapitalUnknown con el plugin 5.5.1, Java 21, Gradle 9.9.3 y Spring Boot 4.2.0. Se añadió el punto de entrada WebFlux con el generador oficial. Se trasladaron los ejemplos HTTP a pruebas y se limitó la exposición a salud local. El filtro de origen sigue el ADR-002. La prueba de descubrimiento verifica el escaneo de una clase sin anotaciones y ya no acepta excepciones de inyección como éxito.

## Evidencias

- Ejecutado en backend con JDK 21, `.\gradlew.bat clean validateStructure build --no-build-cache --console=plain --warning-mode all`. Repetido sobre una exportación del índice de Git sin archivos locales, reutilizando el caché de dependencias. Ambas compilaciones finales terminaron correctamente.
- JUnit registró 13 pruebas, cero errores, fallos u omisiones. Seis comprueban arquitectura, una el descubrimiento de casos de uso, tres las rutas de prueba y tres los filtros. Los informes de incidencias de los cuatro módulos estaban vacíos.
- PIT dejó inicialmente dos mutaciones de CORS sin detectar. Una prueba aislada del filtro ante orígenes distintos e iguales permitió detectar las nueve mutaciones de reactive-web. Los informes JaCoCo y PIT corresponden a la base técnica. No hay casos de negocio que medir.
- Se arrancó CapitalUnknown.jar con puerto aleatorio sobre 127.0.0.1 y se detuvo al finalizar. Salud, liveness y readiness devolvieron HTTP 200 y UP. Prometheus y las tres rutas de demostración devolvieron 404. Para repetir manualmente, usar los comandos del README y el puerto predeterminado.
- Se corrigió un salto de línea literal introducido durante la edición que impedía compilar y se repitió el build. Se revisaron diff, archivos ignorados, identificadores privados y permisos de ejecución de gradlew.

## Pendientes

Gradle advierte sobre una API obsoleta y la JVM sobre agentes de prueba. El exportador del scaffold registró una advertencia sobre build/issues.json en la raíz. Los informes por módulo se comprobaron por separado. Revisar la agregación antes de CI. La plantilla Docker no se ejecutó. El generador informó que las analíticas están activadas por defecto. La elección de futuras herramientas debe revisar esta opción.

CU-03 continúa abierta. Próximo paso bajo solicitud, Día 05, inicialización de Angular. Sin cambios en frontend, almacenamiento ni CI en esta sesión.
