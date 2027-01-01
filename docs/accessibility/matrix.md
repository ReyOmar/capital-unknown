# Accesibilidad · Auditoría del Día 24

**Objetivo de evaluación** — [WCAG 2.2 del W3C](https://www.w3.org/TR/WCAG22/), niveles A y AA. Se registran 55 criterios vigentes, sin contar el retirado 4.1.1. El [diario de la auditoría](../development/daily/day-24.md) identifica las rutas, versiones, mediciones, capturas y pasos de reproducción. Alcance de [RNF-04 y RNF-10](../requirements/non-functional.md) y [CU-11](../development/backlog.md).

**Cómo leer los resultados** — «Corregido» indica una barrera concreta resuelta y verificada. «Muestra» delimita una observación de la interfaz o su código. «Parcial» identifica cobertura incompleta. «Pendiente» requiere evaluación y «N/A» indica ausencia de la condición en el alcance revisado. Ningún estado acredita conformidad global. La evidencia histórica conserva los pendientes de cada sesión. Para zoom y salto al contenido prevalecen los resultados de este día.

| Criterio | Nivel | Estado | Evidencia y alcance | Comprobación restante |
| --- | --- | --- | --- | --- |
| 1.1.1 Alternativas al contenido visual | A | Muestra | Informes presenta datos en tablas y excluye las barras decorativas del árbol. Los botones de icono del menú tienen nombre. | Recorrer imágenes e iconos con lector. |
| 1.2.1 Audio o vídeo grabado | A | N/A | Sin grabaciones de solo audio o solo vídeo. | Revisar si se añaden. |
| 1.2.2 Subtítulos de grabaciones | A | N/A | Sin vídeo grabado con audio. | Revisar si se añade. |
| 1.2.3 Alternativa o descripción | A | N/A | Sin contenido multimedia sincronizado. | Revisar si se añade. |
| 1.2.4 Subtítulos en directo | AA | N/A | Sin emisiones en directo. | Revisar si se añaden. |
| 1.2.5 Audiodescripción | AA | N/A | Sin vídeo grabado. | Revisar si se añade. |
| 1.3.1 Estructura y relaciones | A | Corregido | Un h1 por ruta. Encabezados de fila y columna en Informes. Cada error probado describe el campo correspondiente. | Escuchar encabezados, agrupaciones y campos. |
| 1.3.2 Secuencia de lectura | A | Muestra | En Recurrentes la corrección sigue al campo y precede al siguiente control. | Recorrer tarjetas y tablas con cursor virtual. |
| 1.3.3 Instrucciones sensoriales | A | Muestra | Los filtros y mensajes probados identifican controles por su nombre. | Revisar todas las instrucciones de importación. |
| 1.3.4 Orientación | AA | Muestra | Ventanas verticales y apaisadas, sin bloqueo en la aplicación. | Girar un dispositivo físico con un diálogo abierto. |
| 1.3.5 Propósito de los datos | AA | Muestra | Correo y clave declaran autocomplete de usuario y contraseña actual. | Comprobar autocompletado con gestor. |
| 1.4.1 Uso del color | A | Muestra | Campos inválidos con mensaje escrito. Informes conserva etiquetas y cifras en tablas. | Revisar alertas de presupuesto en escala de grises. |
| 1.4.2 Control del sonido | A | N/A | Sin audio automático. | Revisar si se añade. |
| 1.4.3 Contraste del texto | AA | Corregido | El ejemplo del buscador pasó de 3,15 a 6,25 en claro. Mediciones en cuatro variantes en el diario. | Revisar degradados, enlaces visitados y estados de interacción. |
| 1.4.4 Ampliación | AA | Muestra | Chrome con zoom nativo del 200 % en las once rutas. Foco y error de descripción visibles juntos. | Revisar manualmente el resto de diálogos y otros motores. |
| 1.4.5 Texto en imágenes | AA | Muestra | Títulos, controles e importes son texto. Ilustración de fondo decorativa. | Repetir al cambiar recursos. |
| 1.4.10 Redistribución | AA | Muestra | A 320 px de ancho y zoom del 400 % cada página cabe horizontalmente. La tabla mensual se desplaza dentro de su región con flechas. | Revisar datos largos, idiomas del navegador y combinaciones de preferencias. |
| 1.4.11 Contraste de controles | AA | Muestra | En claro, borde de búsqueda 6,25 y color del foco 7,27 frente al fondo del campo. Menú con colores forzados. | Comparar cada contorno con las superficies adyacentes. |
| 1.4.12 Espaciado | AA | Muestra | Once rutas sin desbordamiento horizontal de página al aplicar los cuatro ajustes de espaciado. | Inspeccionar recortes, solapamientos y controles nativos. |
| 1.4.13 Contenido al pasar o enfocar | AA | N/A | Sin paneles adicionales activados solo por puntero o foco en las vistas revisadas. | Repetir si se agregan ayudas emergentes. |
| 2.1.1 Acceso por teclado | A | Corregido | Salto, menú, filtros, selector de mes, formulario de recordatorio y tabla probados con teclado. | Completar cada operación sin ratón en otros navegadores. |
| 2.1.2 Salida con teclado | A | Muestra | Escape cierra menú y recordatorio. Mayús + Tab desde el primer botón lleva al último enlace del menú. | Repetir al fallar una petición mientras un diálogo está ocupado. |
| 2.1.4 Atajos de caracteres | A | N/A | Sin atajos propios de tecla imprimible única. | Revisar si se agregan. |
| 2.2.1 Límites de tiempo | A | Pendiente | Sesión de servidor configurada a 30 minutos. | Evaluar aviso, ampliación y conservación de un formulario antes de caducar. |
| 2.2.2 Pausa y detención | A | Muestra | Sin carruseles o desplazamiento automático en la muestra. | Revisar actualizaciones durante esperas largas. |
| 2.3.1 Destellos | A | Muestra | Sin destellos observados en las vistas inspeccionadas. | Repetir con nuevos efectos. |
| 2.4.1 Evitar bloques repetidos | A | Corregido | Tab y Enter conservan las once rutas y enfocan el contenido. Prueba Angular con parámetros. | Confirmar anuncio del destino con lector. |
| 2.4.2 Título | A | Muestra | Títulos de ruta en Angular y prueba del título de cada sección. | Confirmar anuncio tras navegación. |
| 2.4.3 Orden del foco | A | Corregido | Los meses inválidos reciben foco. Al cancelar se vuelve a Crear recordatorio y al salir del menú a Abrir menú. | Repetir después de cambios asíncronos y de sesión. |
| 2.4.4 Propósito de enlaces | A | Muestra | Enlaces de menú con destino visible. Los enlaces de Inicio se agrupan por sección. | Verificar «Gestionar» y «Ver todos» en contexto con lector. |
| 2.4.5 Vías de navegación | AA | Parcial | Menú y enlaces desde Inicio a cuentas, movimientos, metas y presupuestos. | Inventariar segundas vías a las demás vistas y distinguir pasos de procesos. |
| 2.4.6 Encabezados y etiquetas | AA | Muestra | Títulos por sección y etiquetas de campo en acceso y formularios probados. | Revisar nombres repetidos con listas largas. |
| 2.4.7 Foco visible | AA | Muestra | Contorno en Descripción, menú en colores forzados y registro rápido con contraste alto. | Inspeccionar pestañas y controles de fecha del sistema. |
| 2.4.11 Foco sin ocultación completa | AA | Muestra | Campo y mensaje dentro del área visible a 320 × 221. Último enlace del menú visible al retroceder. | Probar teclado virtual y diálogos al final de página. |
| 2.5.1 Gestos | A | Muestra | Navegación y formularios con activación simple. | Probar con pantalla táctil. |
| 2.5.2 Cancelación del puntero | A | Muestra | Botones y enlaces nativos con activación por clic en la muestra. | Presionar, salir del botón y soltar sin ejecutar la acción. |
| 2.5.3 Etiqueta en el nombre | A | Muestra | El árbol expone «Descripción» y el acceso «Registrar movimiento» incluye el texto visible. | Probar comandos de voz. |
| 2.5.4 Movimiento del dispositivo | A | N/A | Sin funciones que dependan de sensores de movimiento. | Revisar si se incorporan. |
| 2.5.7 Arrastre | AA | N/A | Ninguna operación propia exige arrastrar. | Revisar futuros controles. |
| 2.5.8 Tamaño de objetivos | AA | Parcial | Botones del menú con mínimo de 2,75 rem. Axe sin infracciones detectadas en la muestra. | Medir separación de objetivos pequeños y probar etiquetas táctiles. |
| 3.1.1 Idioma principal | A | Muestra | El documento declara es-CO. | Escuchar pronunciación de cifras y fechas. |
| 3.1.2 Cambios de idioma | AA | Muestra | Interfaz en español con nombres propios, siglas e identificadores técnicos. | Revisar instrucciones futuras en otros idiomas. |
| 3.2.1 Al enfocar | A | Muestra | Tab recorre salto y menú sin activar el destino. | Repetir con lector y en formularios extensos. |
| 3.2.2 Al cambiar datos | A | Muestra | Preferencias del Día 23 cambian la presentación en la misma vista. Filtros tienen botón explícito. | Revisar foco al ocultar controles. |
| 3.2.3 Navegación coherente | AA | Muestra | Menú móvil y lateral usan la misma lista ordenada de secciones. | Verificar cambios de ancho con foco dentro. |
| 3.2.4 Identificación coherente | AA | Muestra | Cabecera compartida y acciones de cancelar rotuladas en diálogos. | Revisar acciones equivalentes en todos los módulos. |
| 3.2.6 Ayuda coherente | A | Parcial | Guía inicial y ayudas de campo en sus contextos. | Inventariar mecanismos repetidos de ayuda y su orden. |
| 3.3.1 Identificación de errores | A | Corregido | El campo erróneo se marca y recibe su explicación. Al cerrar Recurrentes desaparece la alerta residual. | Probar respuestas de servidor con lector. |
| 3.3.2 Etiquetas e instrucciones | A | Muestra | Entrada de cuenta con explicación del saldo inicial. Recordatorio con etiquetas nativas y moneda. | Comprobar instrucciones antes de enviar en cada formulario. |
| 3.3.3 Propuesta de corrección | AA | Corregido | Informes distingue mes inicial, final, orden y límite de doce meses. Recurrentes indica qué dato falta. | Validar comprensión de errores simultáneos. |
| 3.3.4 Prevención en datos y operaciones | AA | Parcial | Diarios de transferencias, anulación e importación documentan revisión o corrección. | Verificar por operación persistente que se pueda revisar, validar o revertir, incluido archivar. |
| 3.3.7 Datos repetidos | A | Parcial | Tras un error de descripción o importe se mantienen los otros datos del recordatorio. | Repetir importación y procesos de varios pasos. |
| 3.3.8 Autenticación accesible | AA | Muestra | Acceso con campos nativos, autocompletado y sin reto cognitivo adicional. | Probar pegado, gestor y reautenticación. |
| 4.1.2 Nombre, función y valor | A | Corregido | Chrome expone Descripción, función de cuadro de texto y «Escribe una descripción.» como descripción accesible. | Verificar nombres y estados con lector real. |
| 4.1.3 Mensajes de estado | AA | Muestra | Alertas de validación y estado de guardado en Configuración. El árbol de Chrome omite los importes sintéticos en privacidad. | Escuchar anuncios, evitar repeticiones y comprobar privacidad al navegar. |

## Día 25 — Seguimiento automático

La [suite de navegador](../development/daily/day-25.md) registró 18 resultados de axe en dos tamaños. En la ejecución local hubo cero infracciones detectadas y cuatro estados con comprobaciones incompletas, todos a 360 px. En cada adjunto se incluyen los selectores de los elementos para revisar.

| Criterio | Adjunto y estado | Revisión manual pendiente |
| --- | --- | --- |
| 1.4.3 | `axe-expense-error.json`, regla `color-contrast` | Provocar el error de gasto cero. Inspeccionar el título del diálogo y la etiqueta Tipo al desplazarlo. El estilo usa texto y fondo del tema. Comprobar el contraste efectivo en ambos temas. |
| 2.5.3 | `axe-ledger.json`, `axe-dashboard.json` y `axe-reversal.json`, regla `label-content-name-mismatch` | Revisar el enlace `#quick-entry`. En móvil se muestra el signo + y el nombre accesible es «Registrar movimiento». Verificar la activación por voz y el anuncio con lector. |

## Recorrido pendiente con lector de pantalla

En Windows, usar NVDA o Narrador con una ventana interactiva de Chrome y un perfil sintético. Registrar las versiones, ruta, foco, anuncio esperado, anuncio recibido y resultado en cada paso. Repetir en otro motor. Evitar registrar información financiera personal.

1. Acceso e Inicio. Comprobar el título, el salto a la región principal, el aviso de credenciales incorrectas y el regreso al menú.
2. Cuentas, Clasificaciones y Movimientos. Comprobar nombres de acciones por fila, editar y cancelar, localizar el error con filtros inicialmente cerrados y revisar el diálogo de registro.
3. Presupuestos, Metas y Recurrentes. Provocar errores y recorrer los campos válidos. El mensaje debe corresponder al campo marcado y desaparecer al cancelar. Verificar que el lector lo anuncie sin duplicarlo.
4. Informes. Recorrer cabeceras y cifras por fila y columna. Comprobar que la representación gráfica no duplique los datos.
5. Configuración y las ocho vistas financieras del diario. Activar privacidad, esperar el guardado y recargar. Verificar «Importe oculto», ausencia de cantidades y bloqueo de CSV. Desactivar y comprobar que se recupera la presentación.

## Historial · Día 05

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
