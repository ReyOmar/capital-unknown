# Día 11 — Interfaz de cuentas

Inicio en be6d217. La ruta privada /cuentas se carga bajo demanda y usa los endpoints del Día 10. La lista distingue una consulta fallida de una colección vacía. Las tarjetas muestran nombre, tipo, estado, apertura, saldo y fecha en Bogotá. El diálogo nativo conserva la navegación por teclado y permite cancelar antes del envío. Solo se permite renombrar cuentas activas. El archivo es definitivo y requiere confirmación.

## Decisiones

- Mantener el decimal como texto desde el campo hasta la API evita perder centavos en importes grandes. La interfaz acepta coma o punto decimal sin miles. El servidor determina el signo de la deuda.
- Una intención mantiene su UUID al reintentar los mismos datos en el diálogo abierto. Al cambiar el contenido se crea otra intención. Cerrar o recargar descarta la clave. Si hay dudas sobre un envío anterior, comprobar la lista antes de crear otra cuenta.
- La versión y el nombre se envían en PATCH junto con el estado de archivo. Ante un conflicto se ofrece recargar para evitar sobrescribir datos. Las escrituras solicitan CSRF. La información de cuentas solo vive en memoria.

## Evidencia local

Desde frontend ejecutar `npm run lint`, `npm run format:check`, `npm run build` y `npm run test:ci`. Pasaron las 13 pruebas, siete de ellas en [accounts.spec.ts](../../../frontend/src/app/accounts/accounts.spec.ts). Cubren precisión, validación y foco, reintento, conflicto, carga fallida, cancelación y archivo.

Playwright en Chrome con el JAR local, PostgreSQL 17 desechable y un perfil sintético verificó el recorrido de la [matriz de accesibilidad](../../accessibility/matrix.md). Se corrigió la cancelación por Escape, que Angular impedía al recibir false del manejador. La prueba de regresión verifica que se bloquea únicamente durante el envío. La comprobación del navegador se ejecutó fuera del repositorio. Quedan pendientes lector de pantalla y zoom real.

El historial y el rechazo de gastos tras archivar se verificarán con movimientos. La personalización HU-019 sigue siendo opcional. El próximo día previsto es el 12, categorías y etiquetas.
