import { describe, expect, it } from 'vitest';

import {
  canRegisterAttendance,
  findNextPending,
  resolveAgendaDate,
  shiftIsoDate,
} from '@/features/doctor/agenda-date';
import type { AgendaItem } from '@/lib/api/types';
import { todayIso } from '@/lib/formatters';

describe('doctor agenda date helpers', () => {
  it('resolves valid ?fecha param or falls back to today', () => {
    expect(resolveAgendaDate('2026-10-20')).toBe('2026-10-20');
    expect(resolveAgendaDate('invalid')).toBe(todayIso());
    expect(resolveAgendaDate(null)).toBe(todayIso());
  });

  it('shifts ISO dates forwards and backwards', () => {
    expect(shiftIsoDate('2026-10-20', 1)).toBe('2026-10-21');
    expect(shiftIsoDate('2026-10-20', -1)).toBe('2026-10-19');
  });

  it('allows registering attendance up to today', () => {
    expect(canRegisterAttendance('2000-01-01')).toBe(true);
    expect(canRegisterAttendance(todayIso())).toBe(true);
    expect(canRegisterAttendance('2099-12-31')).toBe(false);
  });

  it('highlights next pending booked appointment only for today', () => {
    const today = todayIso();
    const items: AgendaItem[] = [
      {
        appointmentId: 1,
        code: 'CITA-001',
        startTime: '08:00',
        endTime: '08:20',
        room: 'C-101',
        location: 'Sede San Isidro',
        patient: {
          id: 10,
          fullName: 'Paciente Uno',
          documentType: 'DNI',
          documentNumber: '11111111',
          phone: '999111222',
        },
        visitReason: 'Control',
        insurance: 'Particular',
        status: 'ATTENDED',
        bookingChannel: 'KIOSK',
        attendanceRegisteredAt: '2026-10-20T08:15:00-05:00',
      },
      {
        appointmentId: 2,
        code: 'CITA-002',
        startTime: '23:30',
        endTime: '23:59',
        room: 'C-101',
        location: 'Sede San Isidro',
        patient: {
          id: 11,
          fullName: 'Paciente Dos',
          documentType: 'DNI',
          documentNumber: '22222222',
          phone: '999333444',
        },
        visitReason: 'Consulta',
        insurance: 'Rímac Seguros · Red Médica',
        status: 'BOOKED',
        bookingChannel: 'FRONT_DESK',
        attendanceRegisteredAt: null,
      },
    ];

    expect(findNextPending(items, '2026-01-01')).toBeNull();
    expect(findNextPending(items, today)).toBe(2);
    expect(findNextPending([{ ...items[0] }], today)).toBeNull();
  });
});
