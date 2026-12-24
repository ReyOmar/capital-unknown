import { Component, inject } from '@angular/core';
import { Session } from './session';

@Component({
  template: ` <section aria-labelledby="welcome">
    <div class="cover"></div>
    <form
      (submit)="
        $event.preventDefault(); session.login(email.value, password.value); password.value = ''
      "
    >
      <div class="flex items-center gap-2 font-semibold">
        <img src="mark.svg" width="32" height="32" alt="" />Capital Unknown
      </div>
      <h1 id="welcome">Inicia sesión</h1>
      <p>Accede a tu espacio personal.</p>
      <label for="email">Correo electrónico</label>
      <input id="email" #email type="email" autocomplete="username" required maxlength="254" />
      <label for="password">Contraseña</label>
      <input id="password" #password type="password" autocomplete="current-password" required />
      <p role="alert">{{ session.error() }}</p>
      <button class="primary" [disabled]="session.busy()">
        {{ session.busy() ? 'Verificando…' : 'Entrar' }}
      </button>
    </form>
  </section>`,
  styles: `
    section {
      max-width: 55rem;
      margin: 6vh auto;
      display: grid;
      grid-template-columns: 1fr 1.2fr;
      background: var(--surface);
      border: 1px solid var(--line);
      border-radius: 1.5rem;
      overflow: hidden;
    }
    .cover {
      background: url('/valley.svg') center / cover;
    }
    form {
      padding: clamp(1.25rem, 5vw, 3.5rem);
      min-width: 0;
    }
    h1 {
      font-size: 2rem;
      margin-top: 2rem;
    }
    p {
      color: var(--muted);
    }
    label {
      display: block;
      margin: 1.25rem 0 0.4rem;
      font-weight: 600;
    }
    input {
      border: 1px solid var(--muted);
      border-radius: 0.65rem;
      padding: 0.75rem;
      width: 100%;
      background: var(--surface);
      color: var(--ink);
    }
    button {
      width: 100%;
      margin-top: 1.5rem;
    }
    [role='alert']:not(:empty) {
      margin-top: 1rem;
      color: var(--ink);
    }
    @media (max-width: 42rem) {
      section {
        grid-template-columns: 1fr;
        margin: 0 auto;
      }
      .cover {
        height: 7rem;
      }
    }
  `,
})
export class Login {
  readonly session = inject(Session);
}
