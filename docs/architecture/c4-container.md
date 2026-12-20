# C4 · Nivel 2 · Contenedores

```mermaid
flowchart TB
  actor["Titular"]
  subgraph system["Capital Unknown"]
    ui["Aplicación web Angular<br/>Navegador del titular"]
    api["Monolito modular Java y WebFlux<br/>Identidad, casos de uso y reglas"]
    db[("PostgreSQL<br/>Perfiles, cuentas e historial")]
    ui -->|"HTTPS mismo origen · JSON y sesión"| api
    api -->|"R2DBC · transacciones por operación"| db
    api -.->|"Flyway al iniciar · JDBC"| db
  end
  actor -->|"Teclado o puntero"| ui
```

Un contenedor C4 identifica una unidad de ejecución o almacenamiento. No prescribe imágenes Docker. El navegador es un entorno no confiable. Nunca decide el propietario ni escribe directamente en PostgreSQL. El servidor comparte origen con la web y conserva la sesión en memoria en la primera instancia. Reiniciarlo exige autenticarse de nuevo.

Las migraciones finalizan antes de admitir tráfico. Las credenciales de migración se separan de los permisos de ejecución. Sin dependencia de otros servicios para registrar movimientos.

[Componentes del monolito](c4-component.md)
