import { expect, type Page } from '@playwright/test'

/** Usuarios de demostración que carga la API al arrancar (DemoDataLoader). */
export const USUARIOS = {
  admin: { usuario: 'admin', clave: 'admin123', inicio: /\/administracion\/usuarios/ },
  admision: { usuario: 'admision', clave: 'admision123', inicio: /\/ventanilla/ },
  medico: { usuario: 'dr.benavides', clave: 'doctor123', inicio: /\/agenda/ },
} as const

export type Usuario = (typeof USUARIOS)[keyof typeof USUARIOS]

/** Abre /login, entra con el usuario indicado y espera a llegar a la pantalla inicial de su rol. */
export async function iniciarSesion(page: Page, usuario: Usuario): Promise<void> {
  await page.goto('/login')
  await page.locator('#username').fill(usuario.usuario)
  await page.locator('#password').fill(usuario.clave)
  await page.getByRole('button', { name: 'Iniciar sesión' }).click()
  await expect(page).toHaveURL(usuario.inicio)
}
