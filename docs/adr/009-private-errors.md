# ADR-009 — Errores públicos y registros de fallos

## Estado

Aceptada el Día 26 para [HU-002](../requirements/user-stories.md#hu-002) y [RNF-02](../requirements/non-functional.md).

## Contexto

Una excepción puede incluir el valor que falló, parte de una consulta o datos de un registro. La interfaz necesita códigos estables para orientar al usuario y las pruebas deben poder distinguir una indisponibilidad temporal de un fallo inesperado.

## Alternativas

Reenviar mensajes de excepciones facilita el diagnóstico inmediato, pero expone detalles fuera del servidor. Enmascarar texto con expresiones regulares exige anticipar cada formato de secreto y dato financiero. Limitar los campos desde el origen reduce lo que puede salir y permite verificar el resultado exacto.

## Decisión

El [manejador de errores](../../backend/infrastructure/entry-points/reactive-web/src/main/java/com/capitalunknown/api/ApiErrors.java) construye respuestas con tipo, título, estado y código definidos por la aplicación. Los conflictos de preferencias usan un motivo enumerado. Para fallos de persistencia o transacción se conserva el 503 y para otras excepciones inesperadas de controlador se devuelve 500. El registro de esos fallos incluye solo el estado y el código, sin interpolar la excepción ni la solicitud.

Los filtros de seguridad aplican protección de caché antes de rechazar peticiones. La configuración de errores de Spring excluye ruta, excepción, mensaje, detalles de validación y traza. Los XML de JUnit publicados prescinden de la salida de consola. Las pruebas de integración usan datos sintéticos y verifican rechazo sin cambios y ausencia de marcadores en las salidas capturadas.

## Consecuencias

Hay menos contexto para investigar un fallo. Reproducirlo en un entorno aislado con datos sintéticos. Si se requiere correlación, revisar los campos y su retención antes de añadir identificadores. No usar correos, claves de idempotencia ni tokens para correlacionar eventos. Los registros externos y las respuestas ya iniciadas se tratan por separado en la [guía de privacidad](../security/privacy.md).

Referencias de diseño en [OWASP sobre registro de eventos](https://cheatsheetseries.owasp.org/cheatsheets/Logging_Cheat_Sheet.html#data-to-exclude), [OWASP sobre autorización](https://cheatsheetseries.owasp.org/cheatsheets/Authorization_Cheat_Sheet.html) y [RFC 9457, sección 5](https://www.rfc-editor.org/rfc/rfc9457.html#section-5).
