import { defineConfig, devices } from '@playwright/test'

const enIntegracionContinua = Boolean(process.env.CI)

/**
 * Pruebas de extremo a extremo (E2E) del backoffice con Playwright.
 *
 * Necesitan el sistema levantado; no lo arrancan ellas:
 *  - En GitHub Actions lo levanta `.github/workflows/e2e.yml` con Docker Compose (web en :3000) y define E2E_BASE_URL.
 *  - En local: API en :8080 (`scripts/run-api`) y web en :5173 (`npm run dev`), que es la URL por defecto.
 *
 * Usuarios de demostración que carga la API: admin / admin123, admision / admision123 y dr.benavides / doctor123.
 */
export default defineConfig({
  testDir: './e2e',
  timeout: 30_000,
  expect: { timeout: 20_000 },
  // Las pruebas comparten la misma base de datos de demostración: se ejecutan una tras otra.
  fullyParallel: false,
  workers: 1,
  forbidOnly: enIntegracionContinua,
  // En CI se reintenta para que un parpadeo del navegador no tumbe el PR.
  retries: enIntegracionContinua ? 2 : 0,
  reporter: [['list'], ['html', { open: 'never' }]],
  use: {
    baseURL: process.env.E2E_BASE_URL ?? 'http://localhost:5173',
    locale: 'es-PE',
    timezoneId: 'America/Lima',
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure',
  },
  projects: [{ name: 'chromium', use: { ...devices['Desktop Chrome'] } }],
})
