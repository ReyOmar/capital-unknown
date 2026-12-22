# Día 05 — Interfaz Angular

Inicio en main limpio en `5918014`. Se revisaron las instrucciones, progreso, requisitos, planificación y backlog. El commit `c3df014` incorpora el frontend. Para localizar el cierre usar `git log -1 --oneline -- docs/development/daily/day-05.md`.

## Alcance y decisiones

- [Guía de ejecución y versiones](../../../frontend/README.md). Angular CLI 22.3.2 con Node 24.24.0, npm 11.21.3, TypeScript estricto, componentes standalone, rutas y Tailwind mediante PostCSS.
- Ocho destinos con navegación compartida, barra lateral y menú modal. Guía y preguntas frecuentes de uso inicial. Seis secciones ofrecen explicaciones y ejemplos sintéticos. Configuración permite cambiar la apariencia local. El backend no recibe peticiones.
- Se eligió CDK por el manejo de foco y teclado. Los SVG son propios. La dependencia de iconos evaluada requería Angular 21 como máximo y se descartó sin forzar compatibilidad. La importación inicial de Inter se corrigió usando el archivo index.css disponible.
- La clave local cu-theme permite recordar el tema sin crear perfiles. Las preferencias por usuario, el registro rápido y los informes quedan pendientes según el roadmap.

## Evidencia

Instalación con npm ci, compilación de producción y cuatro pruebas Vitest correctas. Se verificaron rutas y títulos, redirección y salto, cambio de tema y avance por la guía. Prettier pasó sobre src. npm audit --omit=dev no informó vulnerabilidades de producción. npm advirtió de una dependencia transitiva obsoleta y cuatro paquetes con scripts de instalación sin aprobación explícita. No se forzaron scripts.

El servidor local de desarrollo respondió 200 en /inicio y /configuracion y se detuvo. Se probó el artefacto de producción en Chrome sin servidor financiero. Consultar [evidencias y límites](../../accessibility/matrix.md). La automatización de navegador fue temporal. La suite E2E mantenida pertenece a la sesión 25.

CU-03 sigue en curso. No hay bloqueos para el Día 06 de infraestructura local. No se modificó el backend ni se publicó en GitHub.
