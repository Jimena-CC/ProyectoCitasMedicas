import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import type { AgendaItem } from '@/lib/api/types'

import { canRegisterAttendance, findNextPending, resolveAgendaDate, shiftIsoDate } from './agenda-date'

/** Hora local fija para que las pruebas no dependan del día en que se ejecutan: 20 de octubre de 2026, 10:00. */
const NOW = new Date(2026, 9, 20, 10, 0, 0)

function item(id: number, status: AgendaItem['status'], endTime: string): AgendaItem {
  return { appointmentId: id, status, endTime } as AgendaItem
}

describe('agenda del médico', () => {
  beforeEach(() => {
    vi.useFakeTimers()
    vi.setSystemTime(NOW)
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  describe('resolveAgendaDate', () => {
    it('usa la fecha del parámetro cuando es válida', () => {
      expect(resolveAgendaDate('2026-11-05')).toBe('2026-11-05')
    })

    it('usa hoy si falta, está mal escrita o no existe en el calendario', () => {
      expect(resolveAgendaDate(null)).toBe('2026-10-20')
      expect(resolveAgendaDate('mañana')).toBe('2026-10-20')
      expect(resolveAgendaDate('2026-02-30')).toBe('2026-10-20')
    })
  })

  describe('shiftIsoDate', () => {
    it('avanza y retrocede días cruzando el fin de mes', () => {
      expect(shiftIsoDate('2026-10-31', 1)).toBe('2026-11-01')
      expect(shiftIsoDate('2026-11-01', -1)).toBe('2026-10-31')
    })
  })

  describe('canRegisterAttendance', () => {
    it('solo se registra la asistencia de hoy o de días anteriores', () => {
      expect(canRegisterAttendance('2026-10-19')).toBe(true)
      expect(canRegisterAttendance('2026-10-20')).toBe(true)
      expect(canRegisterAttendance('2026-10-21')).toBe(false)
    })
  })

  describe('findNextPending', () => {
    it('resalta la primera cita reservada que aún no termina', () => {
      const items = [item(1, 'ATTENDED', '09:20'), item(2, 'BOOKED', '09:40'), item(3, 'BOOKED', '10:20')]
      expect(findNextPending(items, '2026-10-20')).toBe(3)
    })

    it('si todas pasaron, resalta la primera reservada del día', () => {
      const items = [item(1, 'BOOKED', '08:20'), item(2, 'BOOKED', '09:20')]
      expect(findNextPending(items, '2026-10-20')).toBe(1)
    })

    it('no resalta nada en otras fechas ni sin citas reservadas', () => {
      expect(findNextPending([item(1, 'BOOKED', '11:00')], '2026-10-21')).toBeNull()
      expect(findNextPending([item(1, 'ATTENDED', '09:00')], '2026-10-20')).toBeNull()
    })
  })
})
