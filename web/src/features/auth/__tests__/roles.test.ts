import { describe, expect, it } from 'vitest';

import { canAccessPath, roleHome } from '@/features/auth/roles';

describe('auth roles', () => {
  it('resolves home path per role', () => {
    expect(roleHome('FRONT_DESK')).toBe('/ventanilla');
    expect(roleHome('DOCTOR')).toBe('/agenda');
    expect(roleHome('ADMIN')).toBe('/administracion/usuarios');
  });

  it('enforces role-based section access', () => {
    expect(canAccessPath('FRONT_DESK', '/ventanilla/pacientes?documentType=DNI')).toBe(true);
    expect(canAccessPath('FRONT_DESK', '/agenda')).toBe(false);
    expect(canAccessPath('FRONT_DESK', '/administracion/usuarios')).toBe(false);

    expect(canAccessPath('DOCTOR', '/agenda?fecha=2026-10-20')).toBe(true);
    expect(canAccessPath('DOCTOR', '/ventanilla')).toBe(false);

    expect(canAccessPath('ADMIN', '/administracion/reportes')).toBe(true);
    expect(canAccessPath('ADMIN', '/ventanilla/agendar')).toBe(true);
    expect(canAccessPath('ADMIN', '/agenda')).toBe(false);
  });

  it('rejects external or protocol-relative paths', () => {
    expect(canAccessPath('ADMIN', '//evil.com/administracion')).toBe(false);
    expect(canAccessPath('ADMIN', 'https://evil.com')).toBe(false);
    expect(canAccessPath('ADMIN', '/desconocido')).toBe(false);
  });
});
