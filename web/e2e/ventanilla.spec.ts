import { expect, test } from '@playwright/test'

import { USUARIOS, iniciarSesion } from './helpers'

test.describe('Ventanilla: búsqueda de pacientes', () => {
  test.beforeEach(async ({ page }) => {
    await iniciarSesion(page, USUARIOS.admision)
    await page.goto('/ventanilla/pacientes')
  })

  test('encuentra al paciente de demostración por su DNI', async ({ page }) => {
    await page.locator('#document-number').fill('45871236')
    await page.getByRole('button', { name: 'Buscar', exact: true }).click()

    await expect(page.getByText('Paredes').first()).toBeVisible()
  })

  test('valida el DNI antes de consultar a la API', async ({ page }) => {
    await page.locator('#document-number').fill('123')
    await page.getByRole('button', { name: 'Buscar', exact: true }).click()

    await expect(page.getByText('El DNI debe tener 8 dígitos.')).toBeVisible()
  })

  test('el campo del DNI solo admite dígitos', async ({ page }) => {
    const campo = page.locator('#document-number')
    await campo.fill('45a87-1236')

    await expect(campo).toHaveValue('45871236')
  })
})
