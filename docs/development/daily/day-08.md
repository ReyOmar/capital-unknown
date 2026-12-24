# Día 08 — Usuarios y autenticación

Acceso con sesión de servidor, perfil propio, rutas privadas y cierre de sesión.

## Evidencia local y límites

Gradle validateStructure build jacocoTestReport y Angular lint, build y seis pruebas correctos. SessionIntegrationTest verificó dos titulares en PostgreSQL temporal, rotación de cookie y CSRF, rechazo sin token, perfil y cierre con reutilización fallida. Al emitir el token nuevo Spring puede renovar también la cookie. El cliente debe conservar la última recibida. Chrome con Playwright verificó redirección, teclado y credenciales erróneas por HTTPS. El proxy necesitó conservar el origen completo. axe no detectó infracciones en acceso a 360 y 1280 px. Sin revisión manual de lector de pantalla.

Se sigue ADR-002. BCrypt se ejecuta fuera del bucle reactivo. Las sesiones residen en memoria y se pierden en reinicios. Alta administrativa local mediante la consola del JAR, sin registro público. Ver [inicio local](../../../frontend/README.md).

Siguiente sesión prevista para modelar las cuentas.
