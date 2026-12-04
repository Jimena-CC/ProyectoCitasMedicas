import { expect, test } from '@playwright/test';

import { installMockApi } from './fixtures/mock-api';

test.describe('Módulos Médico y Administrador', () => {
  test.beforeEach(async ({ page }) => {
    await installMockApi(page);
  });

  test('Médico accede a /agenda y visualiza sus citas del día', async ({ page }) => {
    await page.goto('/login');
    await page.getByLabel(/Usuario/).fill('dr.benavides');
    await page.getByLabel(/Contraseña/).fill('doctor123');
    await page.getByRole('button', { name: 'Iniciar sesión' }).click();

    await expect(page).toHaveURL(/\/agenda$/);
    await expect(page.getByText('Lucía Paredes Mendoza')).toBeVisible();
    await expect(page.getByText('Control cardiológico anual')).toBeVisible();
  });

  test('Administrador accede a /administracion/usuarios y visualiza el personal', async ({ page }) => {
    await page.goto('/login');
    await page.getByLabel(/Usuario/).fill('admin');
    await page.getByLabel(/Contraseña/).fill('admin123');
    await page.getByRole('button', { name: 'Iniciar sesión' }).click();

    await expect(page).toHaveURL(/\/administracion\/usuarios$/);
    await expect(page.getByText('María Torres')).toBeVisible();
    await expect(page.getByText('dr.benavides')).toBeVisible();
    await expect(page.getByRole('link', { name: 'Reportes' })).toBeVisible();
  });
});
