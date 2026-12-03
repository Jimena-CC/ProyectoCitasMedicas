import { describe, expect, it } from 'vitest'

import {
  MAX_RANGE_DAYS,
  isIsoDate,
  noShowColor,
  occupancyColor,
  toPercent,
  validateRange,
} from './report-range'

describe('rango de los reportes', () => {
  describe('isIsoDate', () => {
    it('acepta solo fechas que existen en el calendario', () => {
      expect(isIsoDate('2026-10-20')).toBe(true)
      expect(isIsoDate('2026-02-30')).toBe(false)
      expect(isIsoDate('2026-13-45')).toBe(false)
      expect(isIsoDate('20/10/2026')).toBe(false)
      expect(isIsoDate('')).toBe(false)
      expect(isIsoDate(null)).toBe(false)
      expect(isIsoDate(undefined)).toBe(false)
    })
  })

  describe('validateRange', () => {
    it('acepta un rango válido, incluso de un solo día', () => {
      expect(validateRange({ from: '2026-10-01', to: '2026-10-31' })).toBeNull()
      expect(validateRange({ from: '2026-10-20', to: '2026-10-20' })).toBeNull()
    })

    it('pide las dos fechas', () => {
      expect(validateRange({ from: '', to: '2026-10-31' })).toBe('Ingresa las dos fechas del periodo.')
      expect(validateRange({ from: '2026-10-01', to: '2026-31-10' })).toBe('Ingresa las dos fechas del periodo.')
    })

    it('la fecha final no puede ser anterior a la inicial', () => {
      expect(validateRange({ from: '2026-10-31', to: '2026-10-01' })).toBe(
        'La fecha final debe ser igual o posterior a la fecha inicial.',
      )
    })

    it(`no pasa de ${MAX_RANGE_DAYS} días, igual que la API`, () => {
      // 2026 no es bisiesto: 365 días caben, y del 1 de enero de 2026 al 1 de enero de 2027 son 366.
      expect(validateRange({ from: '2026-01-01', to: '2026-12-31' })).toBeNull()
      expect(validateRange({ from: '2026-01-01', to: '2027-01-01' })).toBeNull()
      expect(validateRange({ from: '2026-01-01', to: '2027-01-02' })).toBe(
        `El reporte puede abarcar como máximo ${MAX_RANGE_DAYS} días.`,
      )
    })
  })

  describe('toPercent', () => {
    it('convierte la tasa a porcentaje entero y la mantiene entre 0 y 100', () => {
      expect(toPercent(0.1234)).toBe(12)
      expect(toPercent(0.5)).toBe(50)
      expect(toPercent(-0.2)).toBe(0)
      expect(toPercent(1.7)).toBe(100)
    })
  })

  describe('colores de las barras', () => {
    it('inasistencia: menos de 10 % verde, menos de 20 % naranja, el resto rojo', () => {
      expect(noShowColor(0.05)).toBe('green')
      expect(noShowColor(0.1)).toBe('orange')
      expect(noShowColor(0.19)).toBe('orange')
      expect(noShowColor(0.2)).toBe('red')
    })

    it('ocupación: 70 % o más verde, 40 % o más naranja, el resto rojo', () => {
      expect(occupancyColor(0.7)).toBe('green')
      expect(occupancyColor(0.4)).toBe('orange')
      expect(occupancyColor(0.39)).toBe('red')
    })
  })
})
