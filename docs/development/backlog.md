# Backlog

Inventario local de trabajo. Cada fila es una iniciativa que puede agrupar varias historias. Los identificadores permanecen estables al trasladarlas a GitHub. El [catálogo](../requirements/functional.md) enlaza las historias y su prioridad para v0.1.0. Consultar el estado por iniciativa.

| ID | Resultado buscado | Dependencias | Días | Estado |
| --- | --- | --- | --- | --- |
| CU-01 | Preparar el repositorio y la continuidad entre sesiones | Ninguna | 01 | Completado |
| CU-02 | Acordar historias, reglas y diseño del MVP | CU-01 | 02–03 | Completado · [diseño del MVP](../architecture/overview.md) |
| CU-03 | Poder compilar, ejecutar y validar localmente ambos componentes | CU-02 | 04–07 | Completado · CI base en ada0e60 |
| CU-04 | Acceder al perfil y aislar los datos de cada propietario | CU-03 | 08 | Completado localmente · [pruebas de acceso](daily/day-08.md) |
| CU-05 | Gestionar cuentas, activos y obligaciones | CU-04 | 09–11 | [Interfaz, dominio y API probados](daily/day-11.md) · [historial y gastos verificados por API](daily/day-13.md) |
| CU-06 | Clasificar, buscar y corregir ingresos y gastos | CU-05 | 12–14 | [Catálogo y clasificación](daily/day-12.md) y [API de ingresos y gastos](daily/day-13.md) probados · [interfaz de movimientos verificada](daily/day-14.md) |
| CU-07 | Transferir sin duplicar gastos y verificar el MVP | CU-06 | 15 | [Transferencias y revisión del MVP](daily/day-15.md) |
| CU-08 | Entender el balance y las tendencias | CU-07 | 16–17 | [Panel financiero](daily/day-16.md) y [análisis financiero](daily/day-17.md) completados |
| CU-09 | Controlar límites, metas y próximas operaciones | CU-08 | 18–21 | [Límites](daily/day-18.md), [seguimiento](daily/day-19.md), [metas](daily/day-20.md) y [recurrencias](daily/day-21.md) completados |
| CU-10 | Revisar e intercambiar movimientos por CSV | CU-07, CU-09 | 22 | [Intercambio CSV completado](daily/day-22.md) |
| CU-11 | Personalizar la experiencia y auditar flujos críticos | CU-10 | 23–25 | [Preferencias completadas](daily/day-23.md) · [Auditoría y pendientes manuales](daily/day-24.md) · [Flujos críticos automatizados en CI](daily/day-25.md) |
| CU-12 | Comprobar seguridad, rendimiento y recuperación | CU-11 | 26–28 | [Seguridad y privacidad revisadas](daily/day-26.md) · pendientes rendimiento y recuperación |
| CU-13 | Reproducir la instalación y decidir sobre v1.0.0 | CU-12 | 29–30 | Pendiente |

## Distribución de historias

| Iniciativa | Historias previstas |
| --- | --- |
| CU-04 | HU-001 y HU-002 |
| CU-05 | HU-003 y opcionalmente HU-019 |
| CU-06 | HU-004 a HU-009 y HU-012, transversal desde la primera interfaz |
| CU-07 | HU-010 y HU-011 |
| CU-08 | HU-013 |
| CU-09 | HU-014 a HU-016 |
| CU-10 | HU-017 |
| CU-11 | HU-018 y auditoría de las anteriores |

HU-020 queda fuera del MVP y sin sesión asignada. CU-03, CU-12 y CU-13 incluyen trabajo técnico evaluado con los [requisitos de calidad](../requirements/non-functional.md).

Accesibilidad, seguridad y pruebas acompañan cada iniciativa. Las auditorías finales consolidan las evidencias. Consultar el [roadmap](roadmap.md) para los criterios por sesión.
