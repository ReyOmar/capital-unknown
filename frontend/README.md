# Capital Unknown · Interfaz web

Aplicación Angular con sesión de servidor y perfil en Configuración. Ofrece nueve secciones privadas, una guía de tres pasos, preguntas frecuentes y opciones de apariencia. Los ejemplos son educativos. El registro rápido abre Movimientos desde la barra superior. No introducir datos personales.

## Inicio

Sin cuentas se muestra la guía inicial. Tras crear la primera cuenta, Inicio muestra el patrimonio neto y el dinero disponible. El patrimonio incluye todos los saldos firmados, incluso los archivados. El disponible suma efectivo, ahorros, cuentas corrientes y billeteras activas y resta las reservas de metas. Las tarjetas y otros activos se muestran por separado.

El resumen usa el mes actual de la zona del perfil. El balance resta los gastos a los ingresos. La tasa de ahorro divide ese balance por los ingresos y se omite cuando son cero. Las transferencias y los pagos de tarjetas aparecen una sola vez en los últimos movimientos y se excluyen de los ingresos y gastos.

## Presupuestos

Selecciona un mes y pulsa Consultar mes. Elige una categoría de gasto o una etiqueta activa, introduce un límite positivo en COP sin separadores de miles y pulsa Guardar límite. Puedes usar coma o punto decimal.

Cada clasificación tiene un límite independiente por mes. Para modificarlo usa Editar en la lista. Si alguien guardó otra versión, actualiza la lista antes de reintentar. Archivar la clasificación conserva los límites anteriores en modo de consulta. Los presupuestos no mueven dinero.

Configura la alerta entre 1 y 100 % del límite. El valor inicial es 80 %. La lista muestra el consumo, el porcentaje, el restante y el cambio respecto al gasto del mes anterior. Un restante negativo indica un exceso. Un gasto puede pertenecer a varios presupuestos, por lo que sumar todos sus consumos puede duplicarlo.

## Metas

Crea una meta con nombre y objetivo en COP. Puedes añadir una descripción y una fecha. Usa Aportar para reservar dinero disponible o Retirar para liberar parte de la reserva. Inicio refleja la reserva total. Si un gasto posterior deja el disponible negativo, puedes liberar fondos.

El progreso divide la reserva entre el objetivo. La estimación mensual reparte lo pendiente entre el mes actual y el de vencimiento, ambos incluidos. Se omite si falta la fecha o ya pasó. Al alcanzar el objetivo la estimación vigente es cero.

## Informes

Elige Desde y Hasta y pulsa Aplicar periodo. El informe abre con los últimos seis meses, incluido el actual. Hay accesos para uno, tres, seis y doce meses. Se compara con el mismo número de meses inmediatamente anteriores. El mes en curso contiene solo datos registrados hasta hoy.

Consulta los importes exactos junto a las barras. En pantallas estrechas puedes enfocar la tabla mensual y desplazarte horizontalmente con las flechas. Las categorías distribuyen el gasto total. Las etiquetas se pueden superponer y Sin etiqueta recoge los gastos sin clasificar por etiqueta.

## Movimientos

Con una cuenta activa, pulsa Registrar (+) y elige gasto o ingreso. Introduce el importe sin separadores de miles, selecciona cuenta y categoría y escribe la descripción. Puedes cambiar la fecha y añadir etiquetas o notas. Al guardar verás el saldo actualizado.

Busca por descripción o abre Filtros y orden para combinar cuenta, categoría, fechas, importes, estado y etiquetas. Detalle muestra el historial. Editar conserva cuenta y tipo. Anular pide confirmación y conserva las versiones anteriores.

## Transferencias y pagos

En Registrar elige Transferencia o pago de tarjeta. Usa un activo de origen, otra cuenta activa como destino y un importe en COP. Revisa el resumen antes de confirmar. Volver permite ajustar los datos. Si el destino es una tarjeta, el pago no puede superar la deuda pendiente.

La confirmación muestra ambos saldos o la deuda restante. Busca la misma referencia desde cualquiera de las cuentas. Para corregir, anula la operación completa y registra una nueva. Si pierdes la respuesta, reintenta sin modificar los datos ni cerrar el diálogo.

## Acceso local

Con Docker y JDK 21 disponibles, construir el JAR según la [guía del backend](../backend/README.md). Desde la raíz ejecutar en PowerShell:

```powershell
.\scripts\database.ps1 Verify
.\scripts\database.ps1 CreateUser
.\scripts\database.ps1 Run
```

Verify aplica las migraciones. CreateUser se usa una vez por perfil sintético desde una consola interactiva. Elegir una clave exclusiva de prueba de 15 caracteres como mínimo y hasta 72 bytes UTF-8. No usar credenciales reales. El servidor escucha en el puerto 8080 de loopback. Confiar en las cabeceras de reenvío solo detrás de un proxy controlado. El servidor de desarrollo usa HTTPS local con certificado autofirmado y proxy para localhost:4200. La cookie caduca tras 30 minutos de inactividad. Para salir usar el botón Salir.

## Inicio local en otra terminal

Usar Node 24.24.0 con npm 11.21.3 para reproducir el entorno probado. En el equipo de desarrollo se verificó el ZIP oficial de Node con SHASUMS256.txt y se extrajo fuera del repositorio. Desde la raíz en PowerShell:

```powershell
$env:Path = "$env:LOCALAPPDATA\CapitalUnknown\tools\node-v24.24.0-win-x64;$env:Path"
Set-Location frontend
npm.cmd ci
npm.cmd start
```

Si Node ya está disponible en PATH, omitir la primera línea. Abrir [la aplicación local](https://localhost:4200). Detener con Ctrl+C. En Linux o macOS usar npm en lugar de npm.cmd y ejecutar desde frontend.

## Verificación

```powershell
npm.cmd run build
npm.cmd test -- --watch=false
.\node_modules\.bin\prettier.cmd --check src
```

Servir la compilación de dist/capital-unknown/browser con redirección de rutas a index.html al recargar. No abrir directamente el HTML con file://.

## Cuentas

Entra con un perfil sintético y abre Cuentas. Elige Nueva cuenta, escribe el nombre, selecciona el tipo e indica el saldo inicial en COP sin separadores de miles. Para tarjetas introduce la deuda sin signo. Por ejemplo, 40,25 se mostrará como −$40,25 COP. Una vez creada, solo podrás cambiar el nombre o archivarla de forma definitiva. Usa Archivadas para consultar su saldo. Si no recibes confirmación, reintenta sin cerrar el formulario ni cambiar sus datos.

## Categorías y etiquetas

Abre /clasificaciones. Selecciona Gastos o Ingresos antes de crear una categoría. Para una etiqueta elige Etiquetas. Introduce el nombre, elige un icono o escribe el tuyo y selecciona un color. Editar permite cambiar esos tres campos. Archivar requiere confirmación y conserva las versiones anteriores. Marca Ver archivadas para consultarlas.

## Decisiones

- [Matriz de Angular](https://angular.dev/reference/versions). Angular 22 admite Node 24 desde 24.15 y TypeScript desde 6.0 hasta antes de 6.1. Se fijaron las resoluciones mediante package-lock.json. Angular y CDK 22.3.4, CLI 22.3.2, TypeScript 6.0.3 y RxJS 7.8.2.
- Se generó con Angular CLI en modo standalone con routing, CSS y sin SSR. tsconfig.json explicita strict y strictTemplates. La interfaz personal no requiere indexación pública.
- [Tailwind en Angular](https://angular.dev/guide/tailwind) mediante PostCSS y Tailwind 4.3.5. src/styles.css combina utilidades con variables semánticas, color esmeralda y temas. La familia Inter se sirve localmente. El símbolo, paisaje e iconos son SVG propios.
- src/app/sections.ts mantiene nombres, rutas y ejemplos en un único catálogo. app.routes.ts genera rutas con títulos. page.ts presenta el contenido de cada destino. La ruta de cuentas carga su componente desde src/app/accounts.
- El CDK gestiona diálogos y foco en la guía y el menú móvil. A partir de 60 rem se muestra la barra lateral. [theme.ts](src/app/theme.ts) aplica las preferencias del perfil antes de abrir las vistas privadas. En Configuración se elige tema del sistema, claro u oscuro, tamaño de texto, alto contraste, movimiento reducido y privacidad. La barra superior cambia el mismo tema. Espera el aviso de guardado antes de cerrar la sesión. La clave local antigua cu-theme deja de determinar el tema. Se respeta la reducción de movimiento del dispositivo incluso con el interruptor apagado.
- En privacidad se sustituyen importes y se omiten gráficos, descripciones de movimientos, edición de importes y vista CSV. Los nombres de cuentas, clasificaciones y metas siguen visibles. Evita incluir importes en esos nombres. El [contrato de preferencias](../docs/api/README.md) describe los reintentos y conflictos.

Las pruebas de componentes usan Vitest. Para probar los flujos completos, consulta la [preparación de Playwright y axe](../docs/testing/quality.md) y ejecuta `npm run test:e2e` con el puerto 4200 libre. Ver la [visión](../docs/product/vision.md) y el [contrato de la API](../docs/api/README.md).
