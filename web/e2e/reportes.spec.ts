import { readFileSync } from 'node:fs'

import { expect, test } from '@playwright/test'

import { USUARIOS, iniciarSesion } from './helpers'

test.describe('Administración: reportes y exportación', () => {
  test.beforeEach(async ({ page }) => {
    await iniciarSesion(page, USUARIOS.admin)
    await page.goto('/administracion/reportes')
    await expect(page.getByRole('heading', { name: 'Reportes', level: 1 })).toBeVisible()
  })

  test('muestra los tres reportes', async ({ page }) => {
    await expect(page.getByRole('tab', { name: /Citas por estado/ })).toBeVisible()
    await expect(page.getByRole('tab', { name: /inasistencia/i })).toBeVisible()
    await expect(page.getByRole('tab', { name: /Ocupación/ })).toBeVisible()
  })

  test('exporta el reporte de citas a Excel (.xlsx generado con Apache POI)', async ({ page }) => {
  // Espera a que finalice la carga inicial del reporte antes de buscar los botones de acción
  await expect(page.getByRole('status', { name: 'Cargando el reporte de citas…' })).toBeHidden({
    timeout: 25_000,
  })

  const botonExcel = page.getByRole('button', { name: 'Exportar Excel' })
  await expect(botonExcel).toBeEnabled()

  const descargaPromise = page.waitForEvent('download')
  await botonExcel.click()
  const archivo = await descargaPromise

  expect(archivo.suggestedFilename()).toMatch(/^reporte-citas_\d{4}-\d{2}-\d{2}_\d{4}-\d{2}-\d{2}\.xlsx$/)
  const ruta = await archivo.path()
  expect(readFileSync(ruta!).subarray(0, 2).toString('latin1')).toBe('PK')
})

  test('exporta el reporte de citas a CSV', async ({ page }) => {
    const botonCsv = page.getByRole('button', { name: 'Exportar CSV' })
    await expect(botonCsv).toBeEnabled()

    const descarga = page.waitForEvent('download')
    await botonCsv.click()
    const archivo = await descarga

    expect(archivo.suggestedFilename()).toMatch(/^reporte-citas_.*\.csv$/)
  })
})
