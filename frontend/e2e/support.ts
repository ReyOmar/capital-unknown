import { execFileSync } from 'node:child_process';
import { randomUUID } from 'node:crypto';
import { expect, test, type Page } from '@playwright/test';
import type axe from 'axe-core';

declare global {
  interface Window {
    axe: typeof axe;
  }
}

export async function audit(page: Page, state: string) {
  await page.addScriptTag({ path: require.resolve('axe-core/axe.min.js') });
  const report = await page.evaluate(async () => {
    const result = await window.axe.run();
    const summarize = ({ id, impact, nodes }: axe.Result) => ({
      id,
      impact,
      targets: nodes.map((node) => node.target),
    });
    return {
      version: result.testEngine.version,
      passed: result.passes.length,
      incomplete: result.incomplete.map(summarize),
      violations: result.violations.map(summarize),
      width: window.innerWidth,
      contentWidth: document.documentElement.scrollWidth,
    };
  });
  await test.info().attach('axe-' + state + '.json', {
    body: JSON.stringify(report, null, 2),
    contentType: 'application/json',
  });
  expect.soft(report.violations, state).toEqual([]);
  expect.soft(report.contentWidth, state).toBeLessThanOrEqual(report.width);
}

export async function signIn(page: Page, checkError = false) {
  const db = process.env['CU_E2E_DB'];
  if (!db || !/^cu-e2e-[a-f0-9]{32}$/.test(db)) throw new Error('Use npm run test:e2e');
  const email = randomUUID() + '@example.test';
  const password = randomUUID();
  // Only seed the synthetic identity. Every financial change goes through the UI.
  execFileSync(
    'docker',
    [
      'exec',
      '-i',
      db,
      'psql',
      '-X',
      '-v',
      'ON_ERROR_STOP=1',
      '-U',
      'postgres',
      '-d',
      'capital_unknown',
    ],
    {
      windowsHide: true,
      input: `INSERT INTO finance.owner (id,email,display_name,password_hash)
    VALUES (gen_random_uuid(), '${email}', 'Ejemplo', crypt('${password}', gen_salt('bf', 4)));`,
    },
  );
  await page.goto('/inicio');
  await expect(page).toHaveURL(/\/acceso$/);
  await page.getByLabel('Correo electrónico').fill(email);
  const secret = page.getByLabel('Contraseña');
  if (checkError) {
    await secret.fill('incorrecta');
    await secret.press('Enter');
    await expect(page.getByRole('alert')).toContainText('Correo o contraseña incorrectos');
    await expect(secret).toHaveValue('');
    await audit(page, 'login-error');
  }
  // Playwright includes fill arguments in the HTML report. Keep the one-use password out of it.
  await secret.evaluate((field: HTMLInputElement, value) => {
    field.value = value;
    field.dispatchEvent(new Event('input', { bubbles: true }));
  }, password);
  await secret.press('Enter');
  await expect(page).toHaveURL(/\/inicio$/);
  await expect(page.getByText('Crear cuenta', { exact: true })).toBeVisible();
}

export async function navigate(page: Page, name: string) {
  if (test.info().project.use.isMobile) {
    await page.getByRole('button', { name: 'Abrir menú' }).tap();
  }
  await page.getByRole('navigation').getByRole('link', { name, exact: true }).click();
  await expect(page.getByRole('heading', { name, level: 1 })).toBeVisible();
}

export async function createAccount(page: Page, name: string, amount: string, card = false) {
  await page.getByRole('button', { name: 'Nueva cuenta' }).click();
  const dialog = page.getByRole('dialog');
  await dialog.getByLabel('Nombre de la cuenta').fill(name);
  if (card) await dialog.getByLabel('Tipo de cuenta').selectOption({ label: 'Tarjeta de crédito' });
  await dialog.getByLabel(card ? /Deuda inicial/ : /Saldo inicial/).fill(amount);
  await dialog.getByRole('button', { name: 'Crear cuenta' }).click();
  await expect(page.getByRole('status')).toContainText('Cuenta creada');
  await expect(page.getByRole('heading', { name, exact: true })).toBeVisible();
}
