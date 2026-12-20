# C4 · Nivel 3 · Componentes del monolito

```mermaid
flowchart TB
  ui["Cliente Angular"]
  subgraph app["Backend"]
    auth["Spring Security · sesión y CSRF"]
    web["Adaptador WebFlux · DTO y errores"]
    uc["Casos de uso · identidad, cuentas, catálogo, movimientos"]
    core["Dominio · Money, Account, Movement"]
    ports["Puertos de consulta, escritura atómica y reloj"]
    infra["Adaptadores R2DBC y reloj del sistema"]
    auth --> web
    web --> uc
    uc --> core
    uc --> ports
    infra -.->|"implementa"| ports
    infra -->|"reconstruye"| core
  end
  ui --> auth
  infra --> db[("PostgreSQL")]
```

Las flechas sólidas indican dependencia o entrada. La línea discontinua representa la implementación del puerto. El dominio desconoce Spring, SQL y DTO. Las definiciones de puertos pertenecen al interior. El ensamblaje externo inyecta los adaptadores.

| Límite | Responsabilidad | Interacción permitida |
| --- | --- | --- |
| Identidad | Autenticar, resolver titular y zona | Entrega contexto verificado al caso de uso. Nunca acepta propietario del cuerpo. |
| Cuentas | Apertura, naturaleza y archivo | Provee cuentas propias y restricciones de uso al registro. |
| Catálogo | Categorías y etiquetas | Comprueba tipo, vigencia y propiedad. |
| Movimientos | Altas, versiones, traslados, saldos e historial | Coordina cuentas y catálogo por puertos en una sola unidad transaccional. |

El adaptador de entrada convierte errores de negocio a problemas HTTP. Un decorador transaccional externo envuelve el flujo reactivo completo de escritura. Las consultas devuelven proyecciones limitadas por propietario. Usar Mono para un resultado y Flux para secuencias acotadas, sin block ni suscripciones manuales. No se envía confirmación antes de completar la transacción.

## Componentes del cliente

La navegación protege rutas por experiencia de uso. El servidor siempre vuelve a autorizar. El formulario conserva el importe en texto y una clave por intención. La vista de confirmación anuncia éxito o conflicto, devuelve el foco y actualiza saldos desde el servidor. El listado conserva filtros y página al volver del detalle. Las preferencias visuales no intervienen en cálculos.
