# Secuencias de referencia

## Acceso y cierre · HU-001

```mermaid
sequenceDiagram
  actor U as Titular
  participant UI as Angular
  participant S as Seguridad
  participant API as Perfil
  U->>UI: Solicitar acceso
  UI->>S: GET /auth/csrf
  S-->>UI: Token temporal y cookie de sesión
  UI->>S: POST /auth/login con CSRF
  alt Credenciales válidas
    S-->>UI: 204 con sesión renovada
    UI->>S: GET /auth/csrf
    S-->>UI: Token actualizado
    UI->>API: GET /users/me con sesión
    API-->>UI: Perfil del titular autenticado
    UI->>S: POST /auth/logout con CSRF
    S-->>UI: 204 e invalidación
  else Acceso rechazado
    S-->>UI: 401 genérico
  end
```

## Transferencia o pago · HU-010 y HU-011

```mermaid
sequenceDiagram
  participant UI as Angular
  participant API as Adaptador HTTP
  participant UC as Caso de uso
  participant DB as PostgreSQL
  UI->>API: POST /transfers con sesión, CSRF y clave
  API->>UC: Titular verificado y comando decimal
  UC->>DB: Iniciar y bloquear titular mediante adaptador
  UC->>DB: Buscar resultado por intención
  alt Clave ya confirmada
    DB-->>UC: Huella y respuesta anterior
    UC->>DB: Cerrar transacción sin cambios
    UC-->>API: Repetir resultado o conflicto 409
  else Nueva intención
    UC->>DB: Consultar cuentas propias y deuda
    alt Referencia ausente o regla incumplida
      UC->>DB: Revertir
      UC-->>API: 404 o 422
    else Operación válida
      UC->>DB: Guardar movimiento, revisión y resultado
      alt Persistencia correcta
        UC->>DB: Confirmar
        DB-->>UC: Confirmación
        UC-->>API: 201 y referencia única
      else Fallo antes de confirmar
        UC->>DB: Revertir
        UC-->>API: Error temporal 503
      end
    end
  end
  API-->>UI: Resultado o problema HTTP
```

Un corte después del commit se resuelve repitiendo la misma intención. Las flechas hacia PostgreSQL resumen llamadas a puertos y al decorador transaccional.

## Corrección o anulación · HU-008 y HU-009

```mermaid
sequenceDiagram
  participant UI as Angular
  participant API as API
  participant W as Escritura transaccional
  UI->>API: GET /transactions/{id}
  API-->>UI: Movimiento con versión 1
  UI->>API: PATCH o POST de anulación con versión 1 y clave
  API->>W: Bloquear titular y resolver reintento
  alt Nueva clave y versión vigente
    W->>W: Validar y añadir revisión 2
    W->>W: Cambiar puntero y confirmar con resultado
    W-->>API: Versión 2
    API-->>UI: 200 y estado actualizado
  else Nueva clave y versión obsoleta
    W-->>API: Revertir sin cambios
    API-->>UI: 409 y opción de recargar
  else Reintento idéntico
    W-->>API: Resultado ya confirmado
    API-->>UI: 200 original
  end
```

Anular un traslado usa la misma ruta de anulación que el resto de movimientos. Cambiar su estado elimina ambos efectos del cálculo simultáneamente.
