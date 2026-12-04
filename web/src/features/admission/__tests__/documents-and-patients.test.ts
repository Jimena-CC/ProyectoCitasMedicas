import { describe, expect, it } from 'vitest';

import {
  documentMaxLength,
  lookupFromParams,
  sanitizeDocumentNumber,
  validateDocumentNumber,
} from '@/features/admission/lib/documents';
import {
  bookingPath,
  formatAppointmentWhen,
  insuranceLabel,
  isAppointmentActionable,
  patientAge,
  patientFullName,
} from '@/features/admission/lib/patients';
import type { Appointment, Patient } from '@/lib/api/types';
import { todayIso } from '@/lib/formatters';

const SAMPLE_PATIENT: Patient = {
  id: 42,
  documentType: 'DNI',
  documentNumber: '45871236',
  firstNames: 'Lucía',
  lastNames: 'Paredes',
  birthDate: '1995-03-10',
  phone: '999888777',
  email: 'lucia@example.com',
  insurance: {
    patientInsuranceId: 1,
    insurer: 'Rímac Seguros',
    plan: 'Red Médica',
    policyNumber: 'POL-123',
    coverageStatus: 'ACTIVE',
  },
};

describe('admission documents helpers', () => {
  it('sanitizes and validates DNI, CE, and PAS numbers', () => {
    expect(documentMaxLength('DNI')).toBe(8);
    expect(documentMaxLength('CE')).toBe(12);

    expect(sanitizeDocumentNumber('DNI', '45a87-123699')).toBe('45871236');
    expect(sanitizeDocumentNumber('PAS', 'ab-123456')).toBe('AB123456');

    expect(validateDocumentNumber('DNI', '')).toBe('Ingresa el número de documento.');
    expect(validateDocumentNumber('DNI', '1234')).toBe('El DNI debe tener 8 dígitos.');
    expect(validateDocumentNumber('DNI', '45871236')).toBeNull();
    expect(validateDocumentNumber('CE', '123')).toBe('El número debe tener al menos 6 caracteres.');
    expect(validateDocumentNumber('CE', '001234567')).toBeNull();
  });

  it('parses valid lookup URLSearchParams and rejects invalid ones', () => {
    const valid = new URLSearchParams({ documentType: 'DNI', documentNumber: '45871236' });
    expect(lookupFromParams(valid)).toEqual({ documentType: 'DNI', documentNumber: '45871236' });

    const badLength = new URLSearchParams({ documentType: 'DNI', documentNumber: '123' });
    expect(lookupFromParams(badLength)).toBeNull();

    const badType = new URLSearchParams({ documentType: 'RUC', documentNumber: '12345678' });
    expect(lookupFromParams(badType)).toBeNull();
  });
});

describe('admission patient helpers', () => {
  it('formats patient full name, age, insurance label, and booking path', () => {
    expect(patientFullName(SAMPLE_PATIENT)).toBe('Lucía Paredes');
    expect(patientAge('1995-03-10')).toBeGreaterThanOrEqual(25);
    expect(patientAge('invalid-date')).toBeNull();
    expect(insuranceLabel(SAMPLE_PATIENT)).toBe('Rímac Seguros · Red Médica');
    expect(insuranceLabel({ insurance: null })).toBe('Particular');
    expect(bookingPath(SAMPLE_PATIENT)).toBe('/ventanilla/agendar?documentType=DNI&documentNumber=45871236&paciente=42');
  });

  it('determines if an appointment can be rescheduled or cancelled', () => {
    const today = todayIso();
    const base: Appointment = {
      id: 1,
      code: 'CITA-001',
      status: 'BOOKED',
      date: '2099-12-31',
      startTime: '10:00',
      endTime: '10:20',
      specialty: 'Cardiología',
      location: 'Sede San Isidro',
      room: 'C-101',
      doctor: 'Dra. Carla Benavides',
      coverage: 'Rímac Seguros · Red Médica',
      visitReason: 'Control',
      rescheduleCount: 0,
      bookedAt: '2026-01-01T10:00:00Z',
    };

    expect(isAppointmentActionable(base)).toBe(true);
    expect(isAppointmentActionable({ ...base, status: 'CANCELLED' })).toBe(false);
    expect(isAppointmentActionable({ ...base, date: '2000-01-01' })).toBe(false);

    const morningToday = { ...base, date: today, startTime: '08:00' };
    expect(isAppointmentActionable(morningToday, new Date(2026, 0, 1, 7, 30))).toBe(true);
    expect(isAppointmentActionable(morningToday, new Date(2026, 0, 1, 9, 0))).toBe(false);

    expect(formatAppointmentWhen(base)).toContain('10:00 – 10:20');
  });
});
