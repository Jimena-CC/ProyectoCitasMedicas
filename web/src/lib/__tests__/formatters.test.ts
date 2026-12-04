import { describe, expect, it } from 'vitest';

import {
  APPOINTMENT_STATUS_LABELS,
  formatCurrency,
  formatDateTime,
  formatDocument,
  formatInteger,
  formatLongDate,
  formatNumericDate,
  formatRate,
  formatRole,
  formatShortDate,
  formatTime,
  initialsOf,
  SLOT_STATUS_LABELS,
} from '@/lib/formatters';

describe('formatters', () => {
  it('formats dates and times in Spanish without timezone shift', () => {
    expect(formatLongDate('2026-10-20')).toBe('martes, 20 de octubre de 2026');
    expect(formatShortDate('2026-10-20')).toContain('20');
    expect(formatNumericDate('2026-10-20')).toBe('20/10/2026');
    expect(formatTime('09:05:00')).toBe('09:05');
    expect(formatTime('14:30')).toBe('14:30');
    expect(formatDateTime('2026-10-20T09:25:00')).toContain('09:25');
  });

  it('returns fallback dash for null, undefined, or invalid dates', () => {
    expect(formatLongDate(null)).toBe('—');
    expect(formatShortDate(undefined)).toBe('—');
    expect(formatNumericDate('no-es-fecha')).toBe('—');
    expect(formatTime('')).toBe('—');
    expect(formatDateTime('invalido')).toBe('—');
  });

  it('formats documents, currency, rates, and integers', () => {
    expect(formatDocument('DNI', '45871236')).toBe('DNI 45871236');
    expect(formatCurrency(45)).toMatch(/45\.00/);
    expect(formatCurrency(null)).toBe('—');
    expect(formatRate(0.1234)).toContain('12.3');
    expect(formatRate(undefined)).toBe('—');
    expect(formatInteger(1297)).toBeTruthy();
    expect(formatInteger(null)).toBe('—');
  });

  it('formats roles, initials, and status labels', () => {
    expect(formatRole('ADMIN')).toBe('Administrador');
    expect(formatRole('FRONT_DESK')).toBe('Admisión');
    expect(formatRole('DOCTOR')).toBe('Médico');

    expect(initialsOf('Carla Benavides Ortiz')).toBe('CB');
    expect(initialsOf('Admin')).toBe('AD');
    expect(initialsOf('   ')).toBe('?');

    expect(APPOINTMENT_STATUS_LABELS.BOOKED).toBe('Reservada');
    expect(SLOT_STATUS_LABELS.FREE).toBe('Libre');
  });
});
