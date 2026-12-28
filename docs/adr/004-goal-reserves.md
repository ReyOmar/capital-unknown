# ADR-004 — Reservas de metas

## Estado

Aceptada en el Día 20 para HU-015 y RN-11.

## Contexto

Una reserva reduce el dinero que puede volver a asignarse y conserva el patrimonio. Dos aportes concurrentes a metas diferentes pueden competir por los mismos fondos.

## Alternativas

Representar el aporte como un gasto distorsionaría el balance. Mantener un saldo mutable de reserva por meta exigiría reconciliarlo con cada entrada y sus reintentos.

## Decisión

Guardar cada aporte como un importe positivo y cada retiro como uno negativo, con una clave única por titular, meta e intención. Sumar las entradas para calcular reservas. Restar la reserva total una sola vez a los activos líquidos activos. Conservar las cuentas intactas. Aplicar la [exclusión por titular](003-consistency.md) antes de validar y escribir.

## Consecuencias

Las reservas son globales. Un gasto posterior puede dejar el disponible negativo. Se permite retirar una reserva incluso en ese caso. Se comprueban la competencia por fondos y la repetición de solicitudes. Revisar el coste de la agregación si aumenta el historial o si se exige reservar por cuenta.
