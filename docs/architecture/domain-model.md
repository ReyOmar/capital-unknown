# Modelo de dominio

```mermaid
classDiagram
  Owner "1" --> "0..*" Account : owns
  Owner "1" --> "0..*" Movement : records
  Movement "1" *-- "1..*" Revision : preserves
  Movement "*" --> "1" Account : primary
  Movement "*" --> "0..1" Account : destination
  Revision "*" --> "0..1" Category : classifies
  Revision "*" --> "*" Tag : labels
  Revision "1" *-- "1" Money : amount
  Account "1" *-- "1" Money : opening
  class Money {
    BigDecimal value
    String currency
  }
  class Movement {
    UUID id
    String kind
    long version
    correct()
    voidMovement()
  }
  class Revision {
    LocalDate effectiveDate
    Instant recordedAt
    String status
  }
```

## Límites e invariantes

- **Owner** aporta identidad, zona y moneda. Las claves de acceso nunca viajan en las consultas de negocio.
- **Account** conserva la apertura firmada. Una deuda inicial de 40 se captura como magnitud positiva y se transforma una sola vez en −40. Solo se permite renombrar o archivar. Un activo negativo genera aviso, nunca se transforma automáticamente en tarjeta.
- **Money** conserva COP y escala dos. Validar la cadena antes de convertir. No redondear entradas. Los importes de operación son positivos y los efectos admiten signo. Evitar coma flotante en todas las capas.
- **Movement** mantiene identidad, titular, naturaleza y cuentas inmutables. La revisión inicial es POSTED. Corregir agrega otra POSTED. Anular añade VOIDED copiando los datos de la última revisión para consulta. VOIDED es terminal. Para cambiar una cuenta o corregir una transferencia se anula y se crea otra intención.
- **Category** determina la compatibilidad de ingreso o gasto. **Tag** permite dimensiones adicionales. Al editar una revisión conservar referencias archivadas sin cambios, pero prohibir asignaciones nuevas a elementos archivados.

## Efecto de la revisión vigente

| Tipo | Cuenta principal | Destino | Informe ordinario |
| --- | ---: | ---: | --- |
| INCOME | +m en activo | Ninguno | Ingreso m |
| EXPENSE | −m en activo o tarjeta | Ninguno | Gasto m |
| TRANSFER | −m en activo | +m en otro activo o tarjeta | Excluido |
| Cualquier tipo anulado | 0 | 0 | Excluido |

La apertura actúa como base anterior a las operaciones registradas. Elegir primero la revisión actual de cada movimiento y después filtrar por fecha efectiva y estado. Si un gasto cambia de enero a febrero, enero debe perderlo. Para reconstruir qué se sabía en un instante pasado, elegir la última versión registrada hasta entonces y aplicar la misma regla. Distinguir fecha efectiva local de instante de registro.

Ver [RN-01 a RN-09](../requirements/business-rules.md) y [consistencia](consistency.md).
