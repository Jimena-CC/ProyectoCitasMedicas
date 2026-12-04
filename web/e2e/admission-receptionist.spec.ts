import { expect, test } from '@playwright/test';

import { installMockApi } from './fixtures/mock-api';

test.describe('Módulo de Ventanilla (Recepcionista)', () => {
  test.beforeEach(async ({ page }) => {
    await installMockApi(page);
    await page.goto('/login');
    await page.getByLabel(/Usuario/).fill('admision');
    await page.getByLabel(/Contraseña/).fill('admision123');
    await page.getByRole('button', { name: 'Iniciar sesión' }).click();
    await expect(page).toHaveURL(/\/ventanilla\/pacientes$/);
  });

  test('busca paciente registrado por DNI y muestra su ficha resumen y acciones', async ({ page }) => {
    await page.getByLabel(/Documento del paciente/).fill('45871236');
    await page.getByRole('button', { name: 'Buscar' }).click();

    await expect(page).toHaveURL(/documentType=DNI&documentNumber=45871236/);
    await expect(page.getByText('Lucía Paredes Mendoza')).toBeVisible();
    await expect(page.getByText('Rímac Seguros · Red Médica', { exact: true })).toBeVisible();
    await expect(page.getByRole('main').getByRole('link', { name: 'Agendar cita' })).toBeVisible();
  });

  test('muestra opción para registrar cuando el documento no existe', async ({ page }) => {
    await page.getByLabel(/Documento del paciente/).fill('99998888');
    await page.getByRole('button', { name: 'Buscar' }).click();

    await expect(page.getByText('No encontramos un paciente con ese documento')).toBeVisible();
    const registerLink = page.getByRole('link', { name: 'Registrar paciente' }).last();
    await expect(registerLink).toHaveAttribute('href', /documentNumber=99998888/);
  });
});
