# Modelo relacional propuesto

```mermaid
erDiagram
  OWNER ||--o{ ACCOUNT : owns
  OWNER ||--o{ CATEGORY : defines
  OWNER ||--o{ TAG : defines
  OWNER ||--o{ MOVEMENT : records
  OWNER ||--o{ REQUEST_RESULT : retries
  ACCOUNT ||--o{ MOVEMENT : primary_account
  ACCOUNT o|--o{ MOVEMENT : destination
  MOVEMENT ||--|{ REVISION : preserves
  CATEGORY o|--o{ REVISION : classifies
  REVISION ||--o{ REVISION_TAG : includes
  TAG ||--o{ REVISION_TAG : labels
  OWNER {
    uuid id PK
    string email UK
    string password_hash
    string display_name
    string zone
    string currency
  }
  ACCOUNT {
    uuid owner_id PK, FK
    uuid id PK
    string name
    string kind
    decimal signed_opening
    string currency
    boolean archived
    instant created_at
    int version
  }
  CATEGORY {
    uuid owner_id PK, FK
    uuid id PK
    string kind
    string name
    string color
    string icon
    boolean archived
    int version
  }
  TAG {
    uuid owner_id PK, FK
    uuid id PK
    string name
    string color
    string icon
    boolean archived
    int version
  }
  MOVEMENT {
    uuid owner_id PK, FK
    uuid id PK
    uuid account_id FK
    uuid destination_id FK
    string kind
    string origin
    int current_version
  }
  REVISION {
    uuid owner_id PK, FK
    uuid movement_id PK, FK
    int version PK
    decimal amount
    string currency
    date effective_date
    instant recorded_at
    string description
    string notes
    string status
    uuid category_id FK
  }
  REVISION_TAG {
    uuid owner_id PK, FK
    uuid movement_id PK, FK
    int version PK, FK
    uuid tag_id PK, FK
  }
  REQUEST_RESULT {
    uuid owner_id PK, FK
    string operation PK
    uuid request_key PK
    string fingerprint
    int http_status
    json response
  }
```

## Restricciones a trasladar a migraciones futuras

- Cada referencia incluye owner_id, incluso destino, categoría y las dos relaciones de REVISION_TAG. La clave de la revisión es (owner_id, movement_id, version). El catálogo inicial se copia por titular. Nunca relacionar recursos solo por id.
- La referencia de MOVEMENT a (owner_id, id, current_version) en REVISION se verifica al confirmar con una FK diferible. La primera revisión y su cabecera nacen juntas. El instante inicial y el último se leen de las revisiones primera y vigente. Origen inicial MANUAL.
- Importes NUMERIC(19,2), fechas DATE e instantes TIMESTAMPTZ. Exigir COP, amount positivo, versión positiva y destino distinto presente exclusivamente en TRANSFER. Categoría obligatoria para operaciones ordinarias. Las validaciones entre filas y la escala de entrada se aplican antes de escribir.
- No hay columna de saldo mutable. Cuentas y clasificaciones se archivan. Prohibir borrados en cascada sobre historia y cambios en revisiones confirmadas desde el rol de aplicación.
- Índices candidatos sobre movimientos por titular y cada lado de cuenta, revisiones por titular, fecha e identificador y etiquetas por titular y tag_id. Verificar con planes reales antes de añadir índices redundantes.
- REQUEST_RESULT contiene solo la respuesta de negocio necesaria para repetir el resultado. Protegerla igual que el historial. No almacenar sesiones, contraseñas ni cabeceras de autenticación allí. Versiones de cuenta y catálogo controlan metadatos, no el saldo derivado.
