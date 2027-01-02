# Día 26 — Seguridad y privacidad

Se revisaron [HU-001 y HU-002](../../requirements/user-stories.md#hu-001), [RNF-01, RNF-02 y RNF-10](../../requirements/non-functional.md) y la iniciativa CU-12. Véanse la [guía de privacidad](../../security/privacy.md), el [ADR-009](../../adr/009-private-errors.md) y el [contrato de la API](../../api/README.md).

## Comprobaciones

| Área | Evidencia local | Límites |
| --- | --- | --- |
| Titular y mutaciones | En [SessionIntegrationTest](../../../backend/applications/app-service/src/test/java/com/capitalunknown/SessionIntegrationTest.java), un segundo perfil recibe el mismo 404 con cuatro campos para una cuenta o movimiento ajeno que para un identificador inexistente. Se cubren lectura, edición, historial, anulación y transferencias en ambos sentidos. | Se compara el contrato y el estado persistido. No se mide equivalencia de tiempos. |
| Integridad y exportación | Tras un gasto de 12,34 COP sobre 100, el primer saldo sigue en 87,66 y el segundo en 80. La exportación del segundo conserva solo la cabecera. Reutilizar la clave del primer titular en un ingreso propio de 5 deja el segundo saldo en 85 y el primero sin cambios. | Casos sintéticos en PostgreSQL aislado. |
| Sesión y origen | Se comprueba el rechazo de una escritura con origen distinto pese a presentar sesión y CSRF válidos. La lista sigue vacía. Con el origen correcto, la misma intención crea una cuenta. Token, 401, 403 y 404 probados incluyen protección de caché. | Mantener el proxy de confianza y HTTPS. La sesión en memoria sigue limitada a una instancia. |
| Errores | [ApiPrivacyTest](../../../backend/infrastructure/entry-points/reactive-web/src/test/java/com/capitalunknown/api/ApiPrivacyTest.java) provoca fallos controlados 500 y 503. Se comprueban las respuestas completas, la presencia de eventos de diagnóstico reducidos y la ausencia del marcador privado. Integración cubre además 400 y 422. | Las respuestas iniciadas y los fallos externos al controlador tienen límites distintos. |
| Registros y secretos | Se verificó la captura de consola con marcadores sintéticos y la exclusión de las salidas de proceso en los XML de JUnit. El ejemplo de entorno tiene las tres contraseñas vacías. Git ignora el entorno local, exportaciones, almacenes de claves e informes de Playwright. | Revisión del árbol actual y salidas probadas, sin certificar todo el historial, los registros de terceros o los equipos. |
| Interfaz | Pasaron los seis recorridos del [Día 25](day-25.md) con el nuevo JAR, incluidos cierre, acceso protegido y privacidad tras recargar. | Continúan los pendientes manuales de la [matriz](../../accessibility/matrix.md). |

También se revisaron las pruebas existentes de catálogos, presupuestos, metas, recordatorios, CSV y preferencias. Se conserva la separación por titular del adaptador PostgreSQL. El cambio refuerza las garantías con pruebas y limita los datos de diagnóstico.

## Reproducción

1. Con JDK 21 y Docker, desde backend ejecutar `./gradlew --max-workers=2 clean validateStructure build jacocoTestReport --no-build-cache`. En Windows usar `.\gradlew.bat`. Revisar los resultados en `build/test-results/test` de cada módulo.
2. Para repetir las pruebas focalizadas ejecutar `./gradlew :app-service:test --tests '*SessionIntegrationTest' :reactive-web:test --tests '*ApiPrivacyTest'`. Revisar que el resultado no dependa del orden de los identificadores ni de datos del entorno local.
3. Revisar los XML de JUnit y las salidas de compilación y navegador. Buscar los marcadores del test, importes de prueba inválidos y cabeceras sensibles sin copiar coincidencias en registros públicos. Los XML no deben incorporar salida estándar ni de error del proceso.
4. Validar `docs/api/openapi.yaml` con openapi-spec-validator desde la raíz. Para el navegador seguir la [guía de pruebas](../../testing/quality.md) y ejecutar `npm run test:e2e` desde frontend.

Resultado local de Java — 84 pruebas en 18 suites, sin errores, fallos ni omisiones. OpenAPI 3.1 validado, con respuesta 500 documentada en las 37 operaciones. PIT agotó el tiempo en dos mutaciones artificiales de `CsvFile.parse` que invierten incrementos del índice. Las pruebas del analizador original pasaron.

El Día 27 queda pendiente de solicitud.
