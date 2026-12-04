import type { Page } from '@playwright/test';

import type {
  AgendaResponse,
  Appointment,
  DoctorDetail,
  LoginResponse,
  Patient,
  UserInfo,
  UserSummary,
} from '../src/lib/api/types';

const DEMO_USERS: Record<string, { password: string; user: UserInfo }> = {
  admision: {
    password: 'admision123',
    user: { id: 2, username: 'admision', role: 'FRONT_DESK', fullName: 'María Torres', doctorId: null },
  },
  'dr.benavides': {
    password: 'doctor123',
    user: { id: 3, username: 'dr.benavides', role: 'DOCTOR', fullName: 'Dra. Carla Benavides', doctorId: 10 },
  },
  admin: {
    password: 'admin123',
    user: { id: 1, username: 'admin', role: 'ADMIN', fullName: 'Administrador General', doctorId: null },
  },
};

const DEMO_PATIENT_LUCIA: Patient = {
  id: 101,
  documentType: 'DNI',
  documentNumber: '45871236',
  firstNames: 'Lucía',
  lastNames: 'Paredes Mendoza',
  birthDate: '1992-06-14',
  phone: '987654321',
  email: 'lucia.paredes@example.com',
  insurance: {
    patientInsuranceId: 11,
    insurer: 'Rímac Seguros',
    plan: 'Red Médica',
    policyNumber: 'POL-4587',
    coverageStatus: 'ACTIVE',
  },
};

const DEMO_APPOINTMENTS: Appointment[] = [
  {
    id: 501,
    code: 'CIT-2026-0501',
    status: 'BOOKED',
    date: '2099-11-20',
    startTime: '09:00',
    endTime: '09:20',
    specialty: 'Cardiología',
    location: 'Sede San Isidro',
    room: 'Consultorio 204',
    doctor: 'Dra. Carla Benavides',
    coverage: 'Rímac Seguros · Red Médica',
    visitReason: 'Control cardiológico anual',
    rescheduleCount: 0,
    bookedAt: '2026-10-15T10:00:00-05:00',
  },
];

const DEMO_AGENDA: AgendaResponse = {
  date: new Date().toISOString().slice(0, 10),
  doctor: { id: 10, fullName: 'Dra. Carla Benavides', specialty: 'Cardiología' },
  summary: { total: 1, booked: 1, attended: 0, noShow: 0, cancelled: 0 },
  items: [
    {
      appointmentId: 501,
      code: 'CIT-2026-0501',
      startTime: '09:00',
      endTime: '09:20',
      room: 'Consultorio 204',
      location: 'Sede San Isidro',
      patient: {
        id: 101,
        fullName: 'Lucía Paredes Mendoza',
        documentType: 'DNI',
        documentNumber: '45871236',
        phone: '987654321',
      },
      visitReason: 'Control cardiológico anual',
      insurance: 'Rímac Seguros · Red Médica',
      status: 'BOOKED',
      bookingChannel: 'KIOSK',
      attendanceRegisteredAt: null,
    },
  ],
};

const DEMO_USER_SUMMARIES: UserSummary[] = [
  {
    id: 1,
    username: 'admin',
    role: 'ADMIN',
    fullName: 'Administrador General',
    doctorId: null,
    active: true,
    lastAccess: '2026-10-20T08:00:00-05:00',
  },
  {
    id: 2,
    username: 'admision',
    role: 'FRONT_DESK',
    fullName: 'María Torres',
    doctorId: null,
    active: true,
    lastAccess: '2026-10-20T08:30:00-05:00',
  },
  {
    id: 3,
    username: 'dr.benavides',
    role: 'DOCTOR',
    fullName: 'Dra. Carla Benavides',
    doctorId: 10,
    active: true,
    lastAccess: '2026-10-20T08:45:00-05:00',
  },
];

const DEMO_DOCTORS: DoctorDetail[] = [
  {
    id: 10,
    license: 'CMP-45210',
    specialistRegistry: 'RNE-11220',
    firstNames: 'Carla',
    lastNames: 'Benavides',
    fullName: 'Dra. Carla Benavides',
    specialty: { id: 1, name: 'Cardiología' },
    active: true,
  },
];

export async function installMockApi(page: Page) {
  if (process.env.PLAYWRIGHT_LIVE_API === '1') return;

  await page.route('**/api/v1/**', async (route) => {
    const request = route.request();
    const url = new URL(request.url());
    const path = url.pathname.replace(/^.*\/api\/v1/, '');

    if (request.method() === 'POST' && path === '/auth/login') {
      const body = request.postDataJSON() as { username?: string; password?: string };
      const entry = body.username ? DEMO_USERS[body.username] : undefined;
      if (!entry || entry.password !== body.password) {
        await route.fulfill({
          status: 401,
          contentType: 'application/json',
          body: JSON.stringify({
            code: 'INVALID_CREDENTIALS',
            message: 'Usuario o contraseña incorrectos.',
            fields: null,
            timestamp: new Date().toISOString(),
          }),
        });
        return;
      }
      const payload: LoginResponse = {
        token: `mock-jwt-${entry.user.username}`,
        expiresAt: new Date(Date.now() + 8 * 60 * 60 * 1000).toISOString(),
        user: entry.user,
      };
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify(payload),
      });
      return;
    }

    if (request.method() === 'GET' && path === '/front-desk/patients') {
      const docType = url.searchParams.get('documentType');
      const docNumber = url.searchParams.get('documentNumber');
      if (docType === 'DNI' && docNumber === '45871236') {
        await route.fulfill({
          status: 200,
          contentType: 'application/json',
          body: JSON.stringify(DEMO_PATIENT_LUCIA),
        });
        return;
      }
      await route.fulfill({
        status: 404,
        contentType: 'application/json',
        body: JSON.stringify({
          code: 'PATIENT_NOT_FOUND',
          message: 'No existe un paciente con ese documento.',
          fields: null,
          timestamp: new Date().toISOString(),
        }),
      });
      return;
    }

    if (request.method() === 'GET' && path === `/front-desk/patients/${DEMO_PATIENT_LUCIA.id}/appointments`) {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify(DEMO_APPOINTMENTS),
      });
      return;
    }

    if (request.method() === 'GET' && path === '/doctor/agenda') {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify(DEMO_AGENDA),
      });
      return;
    }

    if (request.method() === 'GET' && path === '/admin/users') {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify(DEMO_USER_SUMMARIES),
      });
      return;
    }

    if (request.method() === 'GET' && path === '/admin/doctors') {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify(DEMO_DOCTORS),
      });
      return;
    }

    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify([]),
    });
  });
}
