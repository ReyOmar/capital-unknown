# Día 24 — Auditoría de accesibilidad

Se revisaron [CU-11](../backlog.md), [RNF-04 y RNF-10](../../requirements/non-functional.md) y las preferencias del [Día 23](day-23.md). La [matriz de 55 criterios](../../accessibility/matrix.md) registra la evidencia por criterio y el trabajo manual pendiente. El resultado es una auditoría de una muestra. La conformidad WCAG 2.2 AA sigue por demostrar.

## Correcciones y reproducción

| Pantalla | Problema observado | Cómo verificar la corrección |
| --- | --- | --- |
| Todas | La base de la aplicación resolvía el fragmento de salto en la raíz. Desde Informes, Acceso o CSV se terminaba en Inicio. | Entrar por URL, pulsar Tab y Enter. La ruta se conserva y el foco llega a la región principal. La prueba de componente incluye parámetros de consulta. |
| Movimientos | El ejemplo de búsqueda heredaba el texto con un 50 % de opacidad. | Comparar el texto de ejemplo de un campo vacío con su fondo en las cuatro combinaciones de tema y contraste. |
| Recurrentes | El campo marcado carecía de descripción del error. Al cerrar el diálogo aparecía el aviso fuera del formulario. | Abrir Crear recordatorio y guardar vacío. Comprobar el foco en Descripción, el mensaje junto al campo y la descripción en el árbol accesible. Pulsar Escape y verificar el retorno al botón sin alerta. Repetir con los otros campos requeridos. |
| Presupuestos e Informes | Un mes erróneo no recuperaba el foco. Informes marcaba los dos extremos del periodo. | Vaciar el mes del presupuesto o el mes final de Informes y enviar. El campo correspondiente recibe foco y su mensaje. Probar también el orden inverso y un rango superior a doce meses. |
| Metas, Presupuestos y Movimientos | Campos válidos referenciaban mensajes de otros campos. | Introducir un importe inválido. Inspeccionar `aria-invalid` y `aria-describedby` en el campo erróneo y en sus vecinos. En Movimientos cerrar los filtros antes de buscar. Se abren y enfocan el mínimo inválido. |

Se conserva el enlace de salto y se enfoca directamente la región existente para evitar una nueva navegación. El vínculo con los errores se activa por campo después de actualizar la vista. Una alerta general avisa del fallo, pero por sí sola no identifica el campo al que se regresa. Se reutilizaron los colores del tema, evitando una paleta paralela. No cambian los contratos de datos ni la [decisión de privacidad](../../adr/007-accessibility.md).

## Pruebas locales

Con las dependencias de [frontend](../../../frontend/README.md) instaladas, ejecutar desde esa carpeta `npm run test:ci`, `npm run lint`, `npm run build` y `npm run format:check`. Pasaron 50 pruebas en 12 archivos y los tres controles restantes. Cinco pruebas nuevas cubren salto, dos casos de Recurrentes y meses en Presupuestos e Informes. Véanse [navegación](../../../frontend/src/app/app.spec.ts), [recurrentes](../../../frontend/src/app/recurring/recurring.spec.ts), [presupuestos](../../../frontend/src/app/budgets/budgets.spec.ts) e [informes](../../../frontend/src/app/reports/reports.spec.ts).

Para repetir el recorrido, iniciar la [base local y el servicio](../../../infrastructure/README.md) y la interfaz con HTTPS. Usar un perfil de pruebas con una cuenta en efectivo de 8.765.432,19 COP, un gasto de 123.456,78 COP, un presupuesto, una meta y un recordatorio. Se usó PostgreSQL aislado y se detuvo al terminar. Chrome 159.0.8154.113 en Windows, Playwright y axe-core 4.14.1 externos al repositorio. La revisión combinó automatización, inspección de código, árbol de accesibilidad y revisión visual de capturas.

Rutas de la muestra — Acceso, Inicio, Cuentas, Movimientos, Clasificaciones, Presupuestos, Metas, Recurrentes, Informes, Intercambio CSV y Configuración.

- A 320 × 625 px se verificó el salto en las once rutas. Axe no detectó infracciones en esos estados, en los errores de mes y descripción comprobados ni en las ocho vistas privadas. El fallo original del salto también pasaba axe.
- En el menú con colores forzados emulados, Mayús + Tab desde Cerrar menú llegó a Configuración y Escape devolvió el foco a Abrir menú. Se inspeccionó también el registro de movimientos con texto al 150 % y alto contraste oscuro.
- Zoom nativo configurado en perfiles temporales de Chrome, sin cambiar el navegador personal. Se verificaron factores 2 y 4 con áreas de 640 × 442 y 320 × 221 píxeles CSS. En las once rutas el ancho del documento coincidió con el disponible. En Informes, la tabla mensual conserva desplazamiento interno. La flecha derecha desplazó su región 40 px en la prueba a 320 px. En Recurrentes el campo y su error quedaron dentro del área visible en ambos niveles de zoom.
- En las once rutas a 320 px se impusieron interlineado de 1,5, margen inferior de párrafo de 2 em, espacio entre letras de 0,12 em y entre palabras de 0,16 em. Sin desbordamiento horizontal de página. Falta revisar visualmente cada combinación.
- En Configuración, activar privacidad con espacio y esperar el guardado. Abrir Inicio, Cuentas, Movimientos con registro rápido, Presupuestos, Metas, Recurrentes, Informes y CSV. Las cifras sintéticas no aparecieron en el HTML principal ni en los nombres, descripciones o valores del árbol accesible. Tampoco aparecieron barras ni campos decimales. Al desactivar la preferencia reapareció el saldo de 8.641.975,41 COP.

### Contraste medido en el buscador

Se compuso el color calculado del ejemplo sobre el fondo y se compararon luminancias relativas. Razones redondeadas frente a 1, con referencia de 4,5 para texto normal según [WCAG 2.2, criterio 1.4.3](https://www.w3.org/TR/WCAG22/#contrast-minimum).

| Variante | Antes | Después |
| --- | --- | --- |
| Claro | 3,15 | 6,25 |
| Claro con contraste alto | 3,95 | 18,26 |
| Oscuro | 4,77 | 9,34 |
| Oscuro con contraste alto | 5,24 | 21,00 |

### Evidencia visual

[Error de descripción y foco al 400 %](../../accessibility/day-24/zoom.png) · [Menú con foco en Configuración y colores forzados](../../accessibility/day-24/menu.png).

### Límites y continuidad

La sesión de navegador sin interfaz interactiva permitió verificar el árbol accesible. Sigue pendiente escuchar el recorrido con NVDA o Narrador, comprobar la ampliación manual en otros entornos, probar dispositivos físicos y revisar la caducidad de sesión. Seguir el protocolo de la matriz. El Día 25 queda pendiente de solicitud para automatizar recorridos completos en CI.
