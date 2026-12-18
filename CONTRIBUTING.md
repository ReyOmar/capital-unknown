# Cómo contribuir

Lee AGENTS.md y el registro de progreso. Identifica el día y la historia o tarea. Trabaja en cambios pequeños con un propósito verificable. Para colaborar mediante PR usa una rama corta como `docs/product-vision` y vincula la historia local. La publicación requiere autorización explícita.

## Convenciones

- Documentación, interfaz y explicaciones en español. Código, identificadores y mensajes de commit en inglés.
- Sigue .editorconfig. Usa UTF-8 y espacios. Mantén la lógica financiera fuera de controladores y componentes visuales.
- Usa Conventional Commits con el formato `tipo(ámbito): verbo en imperativo y objeto`. El ámbito es opcional. Ejemplo en inglés, `docs(product): define MVP boundaries`.
- Tipos admitidos: feat, fix, docs, refactor, test, chore, ci, perf, build, style, revert.

## Antes de cerrar

1. Revisa `git status -sb` y `git diff`. Comprueba también los archivos nuevos.
2. Prueba los casos normales, errores y límites afectados. En documentación revisa enlaces, coherencia con el estado real y ejemplos. Registra los resultados y lo que no se pudo ejecutar.
3. Revisa accesibilidad, privacidad y aislamiento por propietario cuando corresponda. Usa solo datos sintéticos. Si detectas una filtración, evita reproducir el dato en issues o registros y avisa al responsable por un canal privado.
4. Actualiza documentación, progreso y cambios relevantes. Selecciona rutas explícitas con `git add -- <rutas>`.
5. Inspecciona `git diff --cached` y `git diff --cached --check`. Confirma que no haya secretos, archivos personales ni cambios ajenos antes del commit local.
