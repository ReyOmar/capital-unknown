# Accesibilidad · Evidencia inicial

Objetivo WCAG 2.2 AA. Muestra parcial de la interfaz del Día 05 en Chrome para Windows. No implica conformidad. Las comprobaciones de navegador se ejecutaron localmente con Playwright y axe-core externos al proyecto. Los [tests de componentes](../../frontend/src/app/app.spec.ts) quedan versionados.

| Criterio | Evidencia del Día 05 | Pendiente |
| --- | --- | --- |
| 1.4.3 Contraste | Razones calculadas para texto sobre fondos planos. Activo 4,85 a 1 y texto secundario 5,87 a 1 en claro. Botón principal 6,88 a 1. En oscuro, activo 8,02 a 1 y secundario 9,34 a 1. | Revisar estados interactivos y todos los puntos del paisaje con ampliación. |
| 1.4.4 y 1.4.10 Ampliación y reflujo | Inicio sin desplazamiento horizontal a 320, 375, 768, 960, 1024 y 1280 px. También a 320 px con raíz tipográfica al 200 %. | Probar zoom nativo, otros navegadores y dispositivos físicos. |
| 2.1.1 y 2.1.2 Teclado | Tab y Enter activan salto, guía y enlaces. Escape cierra el menú y devuelve el foco. Shift+Tab desde cerrar guía retorna al último control habilitado. | Evaluar con lector de pantalla. |
| 2.4.1, 2.4.2 y 2.4.3 Navegación | Salto al contenido, un h1 y un título por destino. El foco llega a main tras navegar. | Revisar anuncio de página y orden con NVDA. |
| 2.4.7 Foco visible | Revisados contornos de guía y menú. | Verificar en colores forzados y en estados de error futuros. |
| 4.1.2 Nombre, función y valor | Enlace activo con aria-current, botones con nombre y controles de opción nativos. | Revisar anuncios de pasos y cambios de tema con tecnología de asistencia. |

## Cuentas · Día 11

En Chrome con Playwright, abrir /cuentas con un perfil de prueba vacío. Llegar a Nueva cuenta con Tab y pulsar Enter. Enviar sin nombre y verificar que recibe el foco. Escribir un nombre, elegir tarjeta y probar −40 con el signo menos del teclado. Corregir a 40,25 y enviar. Verificar el saldo −$40,25 COP. Editar con teclado, abrir Archivar, cancelar con Escape, volver a abrir y confirmar. Comprobar que la tarjeta conserva su saldo en Archivadas.

El recorrido pasó. Axe no detectó infracciones en lista vacía ni en errores a 360 px, cuenta activa en tema oscuro a 320 y 1280 px, confirmación y lista archivada a 1280 px. No se observó desplazamiento horizontal de la página. Falta comprobar anuncios con lector de pantalla y zoom real.

## Categorías y etiquetas · Día 12

Chrome con Playwright y PostgreSQL temporal. Recorrer Gastos, Ingresos y Etiquetas con Tab y Enter. Intentar crear sin nombre y comprobar el foco. Crear una categoría de ingreso y una etiqueta, cambiar el icono, renombrar la etiqueta, cancelar el archivo con Escape y confirmar al segundo intento. Activar Ver archivadas con espacio y comprobar que no hay botones de edición. El recorrido pasó. Axe no detectó infracciones en gastos y error de nombre a 360 px, etiquetas en tema oscuro a 320 y 1280 px, confirmación y consulta de archivadas a 1280 px. Faltan lector de pantalla y zoom real.

## Cómo repetir el recorrido

1. Arrancar la [interfaz](../../frontend/README.md). Pulsar Tab y Enter para saltar al contenido. Con Tab abrir la guía. Retroceder con Shift+Tab y avanzar hasta Finalizar. Comprobar que el foco vuelve al botón de apertura.
2. Reducir a 375 px. Abrir el menú y cerrarlo con Escape. Abrirlo otra vez, ir a Movimientos y comprobar el foco en el contenido. En escritorio abrir el resto de enlaces con Enter.
3. Cambiar el tema, recargar y comprobar la persistencia. Volver a la opción del sistema y alternar la preferencia del dispositivo.
4. Con axe se analizaron Inicio claro y oscuro, guía, menú, Movimientos, Configuración e Inicio a 320 y 768 px. No se observaron infracciones de las reglas seleccionadas (wcag2a, wcag2aa, wcag21aa, wcag22aa). Registrar por separado las revisiones manuales de los días 23 a 25.

## Día 14 · Movimientos

Playwright en Chrome verificó el [recorrido por teclado](../development/daily/day-14.md) con foco en el importe, Escape y retorno al botón de anulación. Axe no detectó infracciones en la validación, el listado tras guardar, el historial, el listado oscuro a 320 y 1280 px ni los filtros desplegados a 320 px. No hubo desbordamiento horizontal del documento en esas comprobaciones. Queda pendiente comprobar zoom y anuncios con lector de pantalla real.

## Día 15 · Transferencias

En Chrome con Playwright se completó por teclado un pago a tarjeta, incluida la vuelta al formulario desde la revisión, el foco en el resumen, la confirmación, la búsqueda, la anulación y la consulta de las dos versiones. Axe no detectó infracciones en el resumen, el pago ni su historial a 320 px con tema oscuro. Sin desbordamiento horizontal del documento. Pendientes zoom y lector reales.

## Día 16 · Inicio

Chrome con Playwright y datos sintéticos. Se verificó el panel sin cuentas, con gasto sin ingresos y con ambos tipos de movimiento. Se simuló un error 503, se reintentó con teclado y se siguió Ver todos hasta Movimientos. Axe no detectó infracciones en las vistas evaluadas, incluido el resumen en temas claro y oscuro a 320 y 1280 px. Sin desbordamiento horizontal del documento. Faltan las revisiones manuales con lector de pantalla y zoom.

## Día 17 · Informes

En Chrome con Playwright se comprobó el estado sin actividad, el aviso de intervalo invertido, la aplicación de filtros y el acceso a doce meses mediante teclado. Se compararon las barras del mes y de etiquetas con el libro de prueba. Axe no detectó infracciones en los estados evaluados, incluidos los temas claro y oscuro a 320 y 1280 px. No hubo desbordamiento horizontal del documento. La tabla mensual tiene desplazamiento propio. Pendientes lector real y zoom manual.

## Día 18 · Presupuestos

Con Chrome y Playwright se comprobó el foco tras un importe cero, la selección completa del importe al editar con teclado y el guardado de límites por categoría y etiqueta. Axe no detectó infracciones en la vista vacía, el error de importe ni la lista en temas claro y oscuro a 320 y 1280 px. Sin desbordamiento horizontal del documento. Pendientes las revisiones manuales de zoom y lector de pantalla.

## Días 19 y 20 · Presupuestos y metas

En Chrome con Playwright se recorrieron con teclado los cuatro estados de consumo y las operaciones de metas. Se verificó el foco al corregir un retiro excesivo. Axe no detectó infracciones en el presupuesto superado, el diálogo de creación, el error de retiro, Inicio y las metas en temas claro y oscuro a 320 y 1280 px. Sin desbordamiento horizontal del documento. Falta comprobación manual con zoom y lector real.

## Día 21 · Recurrentes

En Chrome con Playwright se verificaron el foco en la descripción vacía, la selección de cuenta y categoría con teclado, la pausa, la reanudación y el regreso del foco a Revisar con Escape. La fecha se introdujo mediante el control nativo automatizado. Axe no detectó infracciones en la vista vacía, el error de creación, la pausa ni el diálogo de revisión. Tras confirmar, se comprobó la lista en ambos temas a 320 y 1280 px sin infracciones detectadas ni desbordamiento horizontal. Pendientes el zoom manual y el lector de pantalla real.

## Día 22 · Intercambio CSV

En Chrome con Playwright se descargó la plantilla y se cargó un archivo sintético mediante el control de archivo. Se comprobó con teclado la selección de una fila, la cancelación de la revisión, Escape en el diálogo de confirmación, la importación y la advertencia de privacidad antes de exportar. La fila inválida quedó deshabilitada. Axe no detectó infracciones en la vista inicial, ambos diálogos ni en la vista previa con errores y duplicados en temas claro y oscuro a 320 y 1280 px. Sin desbordamiento horizontal. Queda comprobar el selector nativo, el zoom y el lector de pantalla manualmente.

## Día 23 · Preferencias y privacidad

En Chrome con Playwright se cambiaron los ajustes mediante flechas, tabulador y espacio. Se recargó Configuración y se comprobó el texto al 150 %, los tres interruptores y el alto contraste en claro y oscuro a 320 y 1280 px. También se simuló el texto al 200 % en Configuración a 320 px. Se inspeccionaron las capturas y el foco y se verificó la reducción de movimiento por perfil y por preferencia del dispositivo.

Con datos sintéticos se comprobaron Inicio, Cuentas, Movimientos con registro rápido, Presupuestos, Metas, Recurrentes, Informes y la ruta CSV en privacidad. No se detectaron los importes de prueba en el HTML ni en el árbol de accesibilidad de Chrome. Se comprobó la ausencia de barras y campos de importe. Al desactivar la privacidad reapareció el saldo esperado. Axe no detectó infracciones en los estados revisados. Sin desplazamiento horizontal de página. La tabla mensual de Informes conserva desplazamiento interno.

Pendientes la revisión con lector de pantalla real y el zoom manual del navegador. La simulación de tamaño y el árbol accesible no acreditan por sí solos la conformidad WCAG.
