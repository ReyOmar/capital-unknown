# C4 · Nivel 1 · Contexto

```mermaid
flowchart LR
  person["Persona titular<br/>Registra y consulta sus propias finanzas"]
  system["Capital Unknown<br/>Sistema de gestión financiera personal"]
  person -->|"Acceso, movimientos y consultas"| system
  system -->|"Saldos, historial y resultados accesibles"| person
```

La persona registra manualmente información en COP. Puede usar teclado y tecnologías de asistencia. Un segundo titular interactúa con el mismo sistema bajo otra identidad y jamás debe observar datos del primero. No hay proveedores financieros ni identidad de terceros en este límite.

[Siguiente nivel](c4-container.md)
