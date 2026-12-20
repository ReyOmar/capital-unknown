# ADR-002 — Sesión de servidor para la web

**Estado** — Aceptada para el diseño del Día 03. Aplica a HU-001, HU-002 y RNF-01.

## Contexto

La única aplicación cliente del MVP es un navegador del mismo origen. Cerrar sesión debe invalidar el acceso anterior. No se requiere delegación a terceros.

## Alternativas

| Criterio | Sesión opaca en servidor | JWT de acceso firmado con renovación |
| --- | --- | --- |
| Cierre inmediato | Invalidar el registro asociado | Para invalidación inmediata antes de expirar se necesita control adicional en el servidor |
| Estado y escalado | Una instancia puede guardar sesiones en memoria | La validación local facilita distribuir lecturas, pero hay que gestionar claves y renovación |
| Navegador | Cookie automática exige defensa CSRF | En cookie también requiere CSRF. Como bearer accesible desde JavaScript exige proteger el token frente a scripts inyectados |
| Coste inicial | Ciclo de sesión e inactividad | Emisión, validación, expiración, revocación y rotación |

## Decisión

Usar Spring Security reactivo y sesión en memoria para una sola instancia. En HTTPS, cookie opaca `__Host-CUSESSION` con Secure, HttpOnly, SameSite=Lax, Path=/ y sin Domain. Renovar el identificador al autenticar, expirar por inactividad e invalidar en servidor al salir. Proponer 30 minutos de inactividad con aviso previo accesible. No guardar credenciales ni identificadores de sesión en almacenamiento web.

El navegador obtiene el token CSRF en GET /auth/csrf y lo mantiene en memoria. Enviar X-CSRF-TOKEN en todas las escrituras, incluido acceso y cierre. Solicitar otro tras autenticar y antes de volver a entrar. Respuestas privadas y de token con Cache-Control: no-store. No permitir CORS de otros orígenes. Denegar por defecto, salvo el inicio de sesión y la obtención del token. Las cookies viajan solo por HTTPS, también en el entorno de prueba de esta política.

## Consecuencias

Reiniciar el servicio cierra las sesiones. Una segunda instancia obligaría a revisar el almacenamiento. Un error CSRF exige refrescar el token sin repetir a ciegas una escritura. Verificar rechazo sin token, rotación, sesión vencida, acceso cruzado y reutilización de la cookie tras salir. HttpOnly no elimina el riesgo de acciones realizadas por un script inyectado.

Referencias de diseño en [Spring Security WebFlux](https://docs.spring.io/spring-security/reference/reactive/exploits/csrf.html), [OWASP para sesiones](https://cheatsheetseries.owasp.org/cheatsheets/Session_Management_Cheat_Sheet.html) y [RFC 7519](https://www.rfc-editor.org/rfc/rfc7519.html).
