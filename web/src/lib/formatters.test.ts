import { describe, expect, it } from 'vitest'

import {
  formatCurrency,
  formatDocument,
  formatInteger,
  formatNumericDate,
  formatRate,
  formatRole,
  formatTime,
  initialsOf,
} from './formatters'

/** Intl usa espacios especiales (no separables) según la versión de ICU; se comparan como espacios normales. */
const plain = (text: string) => text.replace(/\s/g, ' ')

describe('formateadores de presentación (RNF-16)', () => {
  it('muestra un guion cuando no hay valor', () => {
    expect(formatTime(null)).toBe('—')
    expect(formatNumericDate(undefined)).toBe('—')
    expect(formatCurrency(null)).toBe('—')
    expect(formatRate(undefined)).toBe('—')
    expect(formatInteger(null)).toBe('—')
  })

  it('formatTime recorta los segundos', () => {
    expect(formatTime('09:05:30')).toBe('09:05')
    expect(formatTime('09:05')).toBe('09:05')
  })

  it('formatNumericDate interpreta "yyyy-MM-dd" como fecha local, sin desfase de zona horaria', () => {
    expect(formatNumericDate('2026-10-20')).toBe('20/10/2026')
    expect(formatNumericDate('2026-01-01')).toBe('01/01/2026')
  })

  it('formatNumericDate devuelve un guion si la fecha no es válida', () => {
    expect(formatNumericDate('no-es-fecha')).toBe('—')
  })

  it('formatDocument une el tipo y el número', () => {
    expect(formatDocument('DNI', '45871236')).toBe('DNI 45871236')
  })

  it('formatCurrency usa soles con dos decimales', () => {
    const text = plain(formatCurrency(45))
    expect(text).toContain('S/')
    expect(text).toContain('45.00')
  })

  it('formatRate convierte la tasa (0 a 1) en porcentaje con un decimal', () => {
    expect(plain(formatRate(0.1234))).toMatch(/^12\.3 ?%$/)
    expect(plain(formatRate(0))).toMatch(/^0\.0 ?%$/)
  })

  it('formatRate trata un valor no finito como 0', () => {
    expect(plain(formatRate(Number.NaN))).toMatch(/^0\.0 ?%$/)
  })

  it('formatInteger separa los miles', () => {
    expect(plain(formatInteger(1297))).toMatch(/^1[ ,]?297$/)
  })

  it('formatRole traduce los roles', () => {
    expect(formatRole('ADMIN')).toBe('Administrador')
    expect(formatRole('FRONT_DESK')).toBe('Admisión')
    expect(formatRole('DOCTOR')).toBe('Médico')
  })

  describe('initialsOf', () => {
    it('toma la inicial del nombre y del primer apellido', () => {
      expect(initialsOf('Carla Benavides Ortiz')).toBe('CB')
    })

    it('con una sola palabra toma las dos primeras letras', () => {
      expect(initialsOf('admin')).toBe('AD')
    })

    it('un nombre vacío da un signo de pregunta', () => {
      expect(initialsOf('   ')).toBe('?')
    })
  })
})
