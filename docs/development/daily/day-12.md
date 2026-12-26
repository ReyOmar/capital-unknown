# Día 12 — Categorías y etiquetas

Inicio en 469c827. CU-06 incorpora el catálogo de HU-004. La [interfaz](../../../frontend/src/app/catalog/catalog.ts) separa gastos, ingresos y etiquetas. Cada usuario recibe copias independientes de las 18 categorías de las directrices. Se pueden editar nombre, color e icono. Archivar conserva los datos y requiere confirmación.

## Persistencia y decisiones

La migración V4 inicializa titulares existentes y usa un disparador para altas futuras. El catálogo guarda revisiones inmutables en vez de sobrescribir la fila anterior. La última versión determina la lista activa o archivada. Cada revisión creada por API es también el comprobante de reintento por titular, operación y UUID. El bloqueo por titular y la versión esperada protegen contra cambios simultáneos. Conservar versiones incrementa el almacenamiento.

[Classification](../../../backend/domain/model/src/main/java/com/capitalunknown/model/catalog/Classification.java) reúne una categoría compatible y etiquetas únicas por movimiento y revisión. El adaptador enlaza versiones concretas y conserva una referencia archivada únicamente si sigue presente desde la revisión anterior. Las asociaciones carecen de importes. Una asignación inválida revierte toda la operación. El [contrato](../../api/README.md) limita las rutas públicas de este día a las de gestión del catálogo con sesión.

## Evidencia

- Desde backend con Docker activo ejecutar `./gradlew clean validateStructure build jacocoTestReport --no-build-cache`. Pasaron 34 pruebas de Java, incluida integración con dos usuarios, dos etiquetas simultáneas, aislamiento, edición obsoleta, reintento, archivo, conservación y reversión. En la raíz, `./scripts/database.ps1 Verify` comprobó la persistencia de V4 tras reiniciar y Down retiró el contenedor local.
- Desde frontend pasaron `npm run build`, `npm run lint`, `npm run format:check` y `npm run test:ci` con 16 pruebas. OpenAPI pasó openapi-spec-validator. Playwright en Chrome con una base temporal y axe verificó el [recorrido](../../accessibility/matrix.md). Quedan pendientes lector de pantalla y zoom real.
- La asignación se probó internamente con identificadores de movimiento sintéticos. En el Día 13 conectar la clasificación con la revisión financiera en la misma transacción, añadir la referencia a la revisión real y probar que un gasto de 80 con dos etiquetas suma 80. El formulario de movimientos corresponde al Día 14. No se adelantaron registros ni cálculos de saldos.
