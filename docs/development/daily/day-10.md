# Día 10 — Persistencia y API de cuentas

API de cuentas con PostgreSQL, idempotencia, aislamiento por titular y control de concurrencia.

## Evidencia local y límites

Se implementaron GET y POST en /api/v1/accounts y GET y PATCH por identificador. Ver [contrato](../../api/README.md) y [consistencia](../../architecture/consistency.md). El adaptador usa una transacción R2DBC y FOR UPDATE por titular. Conserva los campos editables originales en el comprobante y recupera los inmutables de la cuenta. Repetir el alta después del archivo conserva la respuesta inicial. La base limita la modificación de cuentas a nombre, archivo y versión. El bloqueo del titular requiere UPDATE en una columna, por lo que se concede únicamente sobre write_guard, restringida a verdadero.

## Comprobaciones

- Desde backend con Docker activo, ejecutar `./gradlew clean validateStructure build jacocoTestReport --no-build-cache`. En Windows usar gradlew.bat. Pasaron 31 pruebas sin omisiones. La primera ejecución limpia detectó contención de Jackson al procesar dos primeras ediciones simultáneas. Preparar lectores al arrancar resolvió el error con BlockHound activo. La prueba exige un 200 y un 409.
- SessionIntegrationTest cubre 404 indistinguible para cuenta ajena y ausente, permisos, precisión del máximo, rechazo de números JSON y ownerId, reintentos tras cambio, archivo, apertura neta de 60 y reversión de escritura interrumpida seguida de reintento. Verificación local de V3 con scripts/database.ps1 Verify y cierre con Down sin eliminar el volumen.
- openapi-spec-validator 0.9.0 validó docs/api/openapi.yaml. Angular pasó build, lint, formato y seis pruebas. Chrome con Playwright y PostgreSQL temporal verificó error de credenciales, acceso, perfil, salida y retorno a acceso. axe sin infracciones detectadas en la pantalla de acceso a 360 y 1280 px. El alta interactiva CreateUser queda sin prueba manual.
- PIT detectó 31 de 36 mutaciones del modelo y 8 de 10 de casos de uso. En postgres detectó 0 de 18 dentro del módulo. La integración con PostgreSQL se ejecuta desde app-service. Mejorar pruebas específicas del adaptador. Ninguna prueba simula aún el gasto tras el archivo. El saldo se limita a la apertura hasta incorporar movimientos.

Siguiente sesión prevista para crear la interfaz de cuentas.
