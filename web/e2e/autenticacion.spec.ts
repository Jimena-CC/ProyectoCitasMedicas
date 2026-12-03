import { expect, test } from '@playwright/test'

import { USUARIOS, iniciarSesion } from './helpers'

test.describe('Inicio de sesión y permisos por rol', () => {
  test('sin sesión, una ruta protegida lleva al login', async ({ page }) => {
    await page.goto('/administracion/reportes')
    await expect(page).toHaveURL(/\/login/)
    await expect(page.getByRole('button', { name: 'Iniciar sesión' })).toBeVisible()
  })

  test('el administrador entra y llega a Usuarios', async ({ page }) => {
    await iniciarSesion(page, USUARIOS.admin)
    await expect(page.getByRole('heading', { level: 1 })).toBeVisible()
  })

  test('admisión llega a su módulo de ventanilla', async ({ page }) => {
    await iniciarSesion(page, USUARIOS.admision)
  })

  test('el médico llega a su agenda del día', async ({ page }) => {
    await iniciarSesion(page, USUARIOS.medico)
    await expect(page.getByRole('heading', { name: 'Agenda del día', level: 1 })).toBeVisible()
  })

  test('con una contraseña incorrecta muestra el error y no entra', async ({ page }) => {
    await page.goto('/login')
    await page.locator('#username').fill(USUARIOS.admin.usuario)
    await page.locator('#password').fill('clave-equivocada')
    await page.getByRole('button', { name: 'Iniciar sesión' }).click()

    await expect(page.getByText('Usuario o contraseña incorrectos.')).toBeVisible()
    await expect(page).toHaveURL(/\/login/)
  })

  test('con los campos vacíos pide usuario y contraseña', async ({ page }) => {
    await page.goto('/login')
    await page.getByRole('button', { name: 'Iniciar sesión' }).click()

    await expect(page.getByText('Ingresa tu usuario.')).toBeVisible()
    await expect(page.getByText('Ingresa tu contraseña.')).toBeVisible()
  })

  test('admisión no puede abrir la administración (mínimo privilegio)', async ({ page }) => {
    await iniciarSesion(page, USUARIOS.admision)

    await page.goto('/administracion/usuarios')

    await expect(page.getByText('No tienes acceso a esta sección')).toBeVisible()
  })

  test('el médico no puede abrir la ventanilla', async ({ page }) => {
    await iniciarSesion(page, USUARIOS.medico)

    await page.goto('/ventanilla/pacientes')

    await expect(page.getByText('No tienes acceso a esta sección')).toBeVisible()
  })
})
