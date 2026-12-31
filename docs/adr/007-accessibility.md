# ADR-007 — Preferencias por perfil y privacidad de presentación

## Estado

Aceptada en el Día 23 para [HU-018](../requirements/user-stories.md#hu-018).

## Contexto

Una misma persona puede acceder desde navegadores distintos y varias personas pueden compartir un equipo. Una cifra puede aparecer en un texto, en el valor de un campo, en una tabla o en la geometría de un gráfico.

## Alternativas

Guardar el tema en el navegador simplifica la configuración inicial, pero mezcla preferencias de perfiles distintos y obliga a repetir los cambios en otros dispositivos. Difuminar importes con CSS mantiene el texto accesible y permite deducir valores por el ancho de las barras. Filtrar las respuestas financieras en el servidor exigiría cambiar los contratos y el manejo de los cálculos.

## Decisión

El perfil autenticado aporta las preferencias antes de mostrar una ruta privada. Cada perfil arranca en versión 1 con tema del sistema. No se importa automáticamente la antigua preferencia del navegador porque carece de titular. Una escritura agrega una revisión con su clave de intención bajo el bloqueo del titular. La interfaz aplica los cambios de inmediato y agrupa los pendientes mientras espera la nueva versión. Un reintento conserva su clave. Un conflicto mantiene los importes ocultos y solicita recargar.

Angular sustituye las cantidades por texto y omite porcentajes, gráficos, controles de importes y la revisión de CSV en privacidad. La reducción de movimiento del dispositivo prevalece. Se conservan el foco visible y las etiquetas de los controles.

## Consecuencias

El estado confirmado se recupera al recargar o volver a iniciar sesión. Un fallo de red deja los cambios sin confirmar en memoria y permite reintentar. Las pestañas ya abiertas consultan de nuevo el perfil en la navegación protegida. El modo protege la lectura de la interfaz, incluidos los lectores de pantalla. El navegador autorizado sigue recibiendo los datos de negocio. Los nombres elegidos para cuentas, metas y clasificaciones siguen visibles. Revisar si se requiere privacidad de transporte o sincronización inmediata entre dispositivos.
