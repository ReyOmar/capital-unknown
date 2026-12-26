# Día 14 — Interfaz de movimientos

Inicio en 3b7909f. Se completó CU-06 con el [listado y los diálogos](../../../frontend/src/app/movements/movements.html) en Angular. El registro rápido abre el formulario desde la barra superior. Si falta una cuenta activa, se ofrece ir a Cuentas.

## Decisiones

- [Movements](../../../frontend/src/app/movements/movements.ts) separa los filtros en edición de los aplicados para mantener búsqueda y página al consultar o corregir. Un registro nuevo limpia los filtros. El historial muestra las revisiones y resuelve los nombres con el catálogo disponible, incluidos elementos archivados.
- [MovementApi](../../../frontend/src/app/movements/movement-api.ts) envía decimales como texto y repite el parámetro de etiquetas. El servidor pagina y devuelve el saldo al recargar las cuentas. Calcularlo en el navegador ahorraría una consulta, pero la página visible puede omitir movimientos relevantes.
- Una operación sin confirmar conserva su clave al reintentar los mismos datos en el diálogo. Una corrección incluye la versión esperada. Ante conflicto hay que recargar. Anular requiere confirmación y conserva el historial.

## Evidencia y reproducción

Desde frontend ejecutar `npm run lint`, `npm run build`, `npm run test:ci` y `npm run format:check`. Pasaron 21 pruebas, incluidas cinco de [movimientos](../../../frontend/src/app/movements/movements.spec.ts).

Con Chrome, Playwright, API local y PostgreSQL temporal se probó este recorrido con teclado y datos sintéticos.

1. Crear una cuenta de efectivo con 100 COP y una etiqueta. Desde Inicio abrir Registrar, enviar vacío y comprobar el foco en Importe.
2. Registrar Almuerzo por 20 con categoría y etiqueta. Verificar saldo 80. Buscar Alm y editar el importe a 15. Comprobar saldo 85 y búsqueda conservada.
3. Abrir Anular, cancelar con Escape y comprobar el retorno del foco. Confirmar la anulación, comprobar saldo 100 y tres versiones en Detalle.
4. Registrar un ingreso de 25,10 y verificar saldo 125,10. Consultar la [matriz de accesibilidad](../../accessibility/matrix.md).

La prueba de navegador se ejecutó localmente. Quedan pendientes las revisiones manuales con lector y zoom. El Día 15 corresponde a transferencias y primera versión.
