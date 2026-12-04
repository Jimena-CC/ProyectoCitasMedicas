import { expect, test } from '@playwright/test';

import { installMockApi } from './fixtures/mock-api';

test.describe('Autenticación y control de acceso por rol', () => {
  test.beforeEach(async ({ page }) => {
    await installMockApi(page);
  });

  test('redirige a /login cuando no hay sesión activa', async ({ page }) => {
    await page.goto('/ventanilla/pacientes');
    await expect(page).toHaveURL(/\/login$/);
    await expect(page.getByRole('heading', { name: 'MediCitas Anglo' })).toBeVisible();
  });

  test('muestra error al ingresar credenciales inválidas', async ({ page }) => {
    await page.goto('/login');
    await page.getByLabel(/Usuario/).fill('admision');
    await page.getByLabel(/Contraseña/).fill('clave-incorrecta');
    await page.getByRole('button', { name: 'Iniciar sesión' }).click();

    await expect(page.getByText('Usuario o contraseña incorrectos.')).toBeVisible();
  });

  test('permite iniciar sesión como Admisión, bloquea /administracion y permite cerrar sesión', async ({ page }) => {
    await page.goto('/login');
    await page.getByLabel(/Usuario/).fill('admision');
    await page.getByLabel(/Contraseña/).fill('admision123');
    await page.getByRole('button', { name: 'Iniciar sesión' }).click();

    await expect(page).toHaveURL(/\/ventanilla\/pacientes$/);
    await expect(page.getByRole('heading', { name: 'Buscar paciente' })).toBeVisible();

    // Rol FRONT_DESK no puede entrar a Administración
    await page.goto('/administracion/usuarios');
    await expect(page.getByText('No tienes acceso a esta sección')).toBeVisible();

    // Cerrar sesión desde el menú de usuario
    await page.getByRole('button', { name: 'Menú de usuario' }).click();
    await page.getByRole('menuitem', { name: 'Cerrar sesión' }).click();
    await expect(page).toHaveURL(/\/login$/);
  });
});
