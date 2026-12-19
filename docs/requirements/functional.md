# Requisitos funcionales

Catálogo derivado del [alcance](../product/scope.md) y las [directrices](../product/brief.md). Estado de todos los requisitos e historias asociadas, pendientes de implementación. Los identificadores son estables. La prioridad se refiere al primer lanzamiento.

## MoSCoW para v0.1.0

- **Must Have** — bloquea el MVP. Incluye aislamiento, acceso por teclado y consistencia de todos los recorridos.
- **Should Have** — comprometido en el plan posterior al MVP, en las sesiones 16 a 23.
- **Could Have** — mejora opcional si no desplaza trabajo esencial.
- **Won't Have for Now** — excluido del MVP y sin fecha comprometida. También se excluyen crédito a cuotas, conversión de divisas y conexiones bancarias.

Los [requisitos no funcionales](non-functional.md) se aplican transversalmente. La prioridad de las preferencias avanzadas no aplaza la accesibilidad básica.

| Requisito | Comportamiento esperado | Prioridad | Historia |
| --- | --- | --- | --- |
| RF-001 | Autenticar al titular, consultar nombre, correo, moneda y zona, y cerrar sesión. | Must Have | [HU-001](user-stories.md#hu-001) |
| RF-002 | Restringir listados, búsquedas, detalles y cambios al propietario autenticado. | Must Have | [HU-002](user-stories.md#hu-002) |
| RF-003 | Crear, listar, consultar, renombrar y archivar efectivo, ahorro, corriente, billetera, tarjeta y otros activos. | Must Have | [HU-003](user-stories.md#hu-003) |
| RF-004 | Ofrecer el catálogo del apartado 6.4 de las directrices y crear, editar y archivar clasificaciones propias con nombre, color e icono. | Must Have | [HU-004](user-stories.md#hu-004) |
| RF-005 | Registrar un ingreso manual con cuenta, importe, categoría, fecha y descripción. | Must Have | [HU-005](user-stories.md#hu-005) |
| RF-006 | Ofrecer registro rápido desde la navegación y admitir notas y etiquetas opcionales. | Must Have | [HU-006](user-stories.md#hu-006) |
| RF-007 | Combinar texto de descripción, cuenta, categoría, etiquetas, fechas y montos con orden y paginación. | Must Have | [HU-007](user-stories.md#hu-007) |
| RF-008 | Modificar importe, fecha y clasificación conservando versiones y notas. | Must Have | [HU-008](user-stories.md#hu-008) |
| RF-009 | Solicitar confirmación y mantener visible la operación anulada con su estado. | Must Have | [HU-009](user-stories.md#hu-009) |
| RF-010 | Mostrar origen, destino e importe antes de confirmar y enlazar ambos efectos para consulta y anulación. | Must Have | [HU-010](user-stories.md#hu-010) |
| RF-011 | Registrar el pago como transferencia y mostrar la deuda restante. | Must Have | [HU-011](user-stories.md#hu-011) |
| RF-012 | Ofrecer salto al contenido, foco visible, controles etiquetados y errores asociados. | Must Have | [HU-012](user-stories.md#hu-012) |
| RF-013 | Mostrar patrimonio, cuentas, disponible, últimos movimientos, pagos, metas y presupuestos cuando existan, con gráficos y tablas equivalentes. | Should Have | [HU-013](user-stories.md#hu-013) |
| RF-014 | Crear y editar límites por categoría o etiqueta y comparar periodos con alertas configurables. | Should Have | [HU-014](user-stories.md#hu-014) |
| RF-015 | Definir nombre, descripción, objetivo, estado, fecha opcional y registrar aportes y retiros. | Should Have | [HU-015](user-stories.md#hu-015) |
| RF-016 | Configurar frecuencia semanal, quincenal, mensual o anual, consultar próxima fecha, pausar, reanudar y confirmar. | Should Have | [HU-016](user-stories.md#hu-016) |
| RF-017 | Entregar plantilla, vista previa, errores por fila, posibles duplicados y exportación propia protegida frente a fórmulas. | Should Have | [HU-017](user-stories.md#hu-017) |
| RF-018 | Persistir tema claro, oscuro, contraste, tamaño, movimiento reducido y privacidad por perfil. | Should Have | [HU-018](user-stories.md#hu-018) |
| RF-019 | Permitir cambiar color e icono manteniendo el nombre visible. | Could Have | [HU-019](user-stories.md#hu-019) |
| RF-020 | Registrar motivo y dirección explícita para un ajuste fuera de los informes ordinarios. | Won't Have for Now | [HU-020](user-stories.md#hu-020) |

## Entregas

- CU-04 incluye RF-001 y RF-002. CU-05 incluye RF-003 y la mejora RF-019.
- CU-06 incluye RF-004 a RF-009. CU-07 incluye RF-010 y RF-011. RF-012 aplica desde el primer componente y se comprueba de extremo a extremo al registrar un gasto.
- CU-08 a CU-11 abarcan RF-013 a RF-018 según el [backlog](../development/backlog.md). RF-020 queda sin asignar.

Consultar [casos de uso](use-cases.md) para precondiciones, recorridos y alternativas.
