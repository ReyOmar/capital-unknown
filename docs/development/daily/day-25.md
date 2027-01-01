# Día 25 — Pruebas de extremo a extremo

[CU-11](../backlog.md) incorpora un trabajo de navegador en [CI](../../../.github/workflows/ci.yml). El [ADR-008](../../adr/008-browser-tests.md) explica el aislamiento de los datos. La [guía de ejecución](../../testing/quality.md) incluye requisitos, comandos y consulta del informe.

## Cobertura

Cada fila se ejecuta tanto en escritorio (1280 × 800) como en móvil táctil emulado (360 × 780). Las cifras de ejemplo están en COP.

| Recorrido | Fallo provocado | Resultado que se comprueba |
| --- | --- | --- |
| Acceso, cuenta y privacidad | Clave incorrecta y cuenta sin nombre | La clave se vacía, el nombre recibe foco con su error y Escape vuelve al botón. Se conserva la ruta al saltar al contenido. Al guardar privacidad y recargar, el saldo de 8.765.432,19 desaparece del HTML principal y de su representación accesible. Salir impide regresar a Cuentas. |
| Ingreso, gasto y corrección | Gasto de cero | Desde 100, un ingreso de 25,10 deja 125,10. Gastar 20,05 deja 105,05. Corregir el gasto a 15,05 deja 110,05. Al anular se recuperan 125,10 y se verifica el resumen. |
| Transferencia a tarjeta | Pago de 40,01 frente a deuda de 40 | La API rechaza el exceso. Se corrige a 30 y se revisa antes de confirmar. El efectivo baja de 100 a 70 y la deuda de 40 a 10. La anulación restituye ambos importes. Se comprueba un patrimonio de 60 tras el pago y tras anularlo. |

## Evidencia local

- Compilación del JAR con Java 21, validación del flujo con actionlint, ESLint, Prettier, compilación de Angular y 50 pruebas de componentes superadas. El comando de navegador incluye la comprobación de tipos de TypeScript.
- Playwright 1.66.1 y Chromium en Windows. Seis casos aprobados. Cada caso adjunta tres resultados de axe-core 4.14.1 al informe HTML. Se inspeccionaron los 18 adjuntos, sin infracciones detectadas ni desbordamiento horizontal de página en esos estados.
- La primera ejecución encontró un selector ambiguo entre el estado del saldo y el contador de resultados. Se precisó el mensaje esperado. La revisión del informe permitió retirar la clave efímera de los títulos de pasos. Se repitió la suite y se verificó el contenido del informe.
- Axe marcó cuatro estados móviles para [revisión manual](../../accessibility/matrix.md). La emulación no sustituye un teléfono físico ni la revisión con lector de pantalla. Se mantiene pendiente la validación manual descrita el Día 24.

## Archivos de estudio

- [Escenarios financieros](../../../frontend/e2e/finance.spec.ts) y [operaciones compartidas](../../../frontend/e2e/support.ts). Revisar los selectores por función y nombre, los mensajes de saldo y las aserciones de foco.
- [Configuración de Playwright](../../../frontend/playwright.config.ts) y [entorno temporal](../../../scripts/e2e.ps1). Revisar el ciclo de vida del servicio y la base, así como la separación de perfiles.

El Día 26 queda pendiente de solicitud.
