# Arquitectura del MVP

Diseño del Día 03 para v0.1.0. No hay servicios ejecutables ni decisiones sobre versiones del generador. Los límites son lógicos. La estructura física se ajustará al scaffold oficial cuando se verifique y ejecute en el Día 04.

## Cómo leer el diseño

1. [Contexto](c4-context.md), [contenedores](c4-container.md) y [componentes](c4-component.md) muestran quién puede acceder, dónde se procesa la información y qué dependencias admite el dominio.
2. [Modelo de dominio](domain-model.md) y [modelo relacional](entity-relationship.md) explican el origen de cada saldo.
3. [Secuencias](sequence-diagrams.md) y [consistencia financiera](consistency.md) describen confirmación, conflictos y recuperación.
4. [Decisiones](../adr/README.md) y [contrato HTTP](../api/README.md) permiten contrastar el diseño con los [requisitos](../requirements/functional.md).

## Frontera de la primera entrega

| Historias | Responsabilidad | Evidencia que exigirá el MVP |
| --- | --- | --- |
| HU-001 y HU-002 | Identidad y perfil ya habilitado | Sesión cerrada sin acceso. Dos propietarios aislados incluso al referenciar un destino. |
| HU-003 | Cuentas y apertura | Activos y tarjetas con signo correcto. Archivo conserva patrimonio. |
| HU-004 | Categorías y etiquetas por titular | Catálogo inicial propio. Las referencias archivadas siguen en el historial. |
| HU-005 a HU-009 | Registro manual, filtros, versiones y anulación | Reconstrucción del saldo y del periodo corregido sin sumar versiones antiguas. |
| HU-010 y HU-011 | Traslado y pago de tarjeta | Una referencia para ambos efectos, reintento seguro y reversión íntegra. |
| HU-012 | Interfaz en español con teclado | Salto al contenido, foco, errores asociados y anuncio del resultado sin ratón. |

Se excluyen altas públicas, conversión entre monedas, ajustes independientes, cuotas, límites, importaciones, informes agregados, metas, presupuestos y recurrencias. HU-019 es opcional y queda fuera del contrato base. Privacidad avanzada se difiere, pero el aislamiento y la accesibilidad son obligatorios desde el inicio. No se conectarán bancos. Un futuro origen externo necesitaría referencias y deduplicación propias. La clave de reintento de una petición no identifica una operación bancaria.

## Recorrido de control

Con efectivo 100 000, gasto 20 000 y traslado 30 000, los activos quedan en 50 000 y 30 000. Comprar 10 000 a crédito deja patrimonio 70 000. Abonar 6 000 desde ahorro deja 24 000 en ahorro y saldo de tarjeta −4 000. Anular ese pago recupera 30 000 y −10 000 respectivamente. En ambos estados el gasto acumulado es 30 000. Comparar con el [ejemplo completo](../requirements/use-cases.md).
