# Día 23 — Preferencias de accesibilidad

[HU-018](../../requirements/user-stories.md#hu-018) permite configurar el tema del dispositivo, claro u oscuro, texto al 100 %, 125 % o 150 %, contraste, movimiento reducido y privacidad. Los cambios se aplican al elegirlos en [Configuración](../../../frontend/src/app/settings.html). El aviso de guardado confirma la persistencia. La antigua elección local de tema carece de titular y no se transfiere al perfil.

## Decisiones

[PreferenceService](../../../backend/domain/usecase/src/main/java/com/capitalunknown/usecase/owner/PreferenceService.java) guarda una revisión bajo el bloqueo del titular y reconoce reintentos. [Appearance](../../../frontend/src/app/theme.ts) agrupa cambios rápidos mientras espera la versión confirmada. Configura la presentación antes de entrar a una vista privada. Consultar [ADR-007](../../adr/007-accessibility.md) y [contrato](../../api/README.md).

La privacidad sustituye importes por texto y omite barras, porcentajes, descripciones de movimientos, edición de importes y operaciones CSV. Las cuentas, clasificaciones y metas mantienen sus nombres. Los datos financieros siguen disponibles para el cliente autenticado. La preferencia no cambia los saldos.

## Evidencia y reproducción

- En backend con Docker y JDK 21 ejecutar `./gradlew --max-workers=2 clean validateStructure build jacocoTestReport --no-build-cache`. Pasaron las 78 pruebas, las validaciones de arquitectura y estilo, PIT y la generación de informes. La [integración](../../../backend/applications/app-service/src/test/java/com/capitalunknown/SessionIntegrationTest.java) comprueba dos perfiles, CSRF, versiones antiguas, claves repetidas, tipos y valores inválidos.
- En la raíz ejecutar `./scripts/database.ps1 Verify` y después `./scripts/database.ps1 Down`. Se verificaron permisos, salud y persistencia de V12 tras reiniciar PostgreSQL. Se validó [OpenAPI](../../api/openapi.yaml) con openapi-spec-validator.
- En frontend ejecutar `npm run lint`, `npm run build`, `npm run test:ci` y `npm run format:check`. Pasaron 45 pruebas, entre ellas el guardado de cambios consecutivos, el reintento tras una respuesta perdida, el cambio de perfil y la ocultación en panel e informes.
- Con una cuenta sintética de 8.765.432,19 COP y un gasto de 123.456,78 COP, activar privacidad y recargar. Revisar las pantallas con teclado y árbol de accesibilidad. Tras desactivar la privacidad se recuperan 8.641.975,41 COP. El recorrido local de Playwright, los resultados de axe y las comprobaciones manuales pendientes figuran en la [matriz](../../accessibility/matrix.md).

El Día 24 queda pendiente de solicitud.
