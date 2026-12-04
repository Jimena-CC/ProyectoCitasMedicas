import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

import { ApiError, getErrorMessage, http, NETWORK_ERROR_MESSAGE, UNEXPECTED_ERROR_MESSAGE } from '@/lib/api/client';
import { sessionStore } from '@/lib/session';

describe('API client', () => {
  const originalFetch = globalThis.fetch;

  beforeEach(() => {
    sessionStorage.clear();
    sessionStore.clear('manual');
    sessionStore.consumeLogoutReason();
  });

  afterEach(() => {
    globalThis.fetch = originalFetch;
    vi.restoreAllMocks();
  });

  it('attaches Bearer token and parses JSON responses', async () => {
    sessionStore.set({
      token: 'token-abc',
      expiresAt: new Date(Date.now() + 60_000).toISOString(),
      user: { id: 1, username: 'admin', fullName: 'Admin', role: 'ADMIN', doctorId: null },
    });

    const fetchMock = vi.fn().mockResolvedValue(
      new Response(JSON.stringify({ ok: true }), {
        status: 200,
        headers: { 'Content-Type': 'application/json' },
      }),
    );
    globalThis.fetch = fetchMock;

    const result = await http.get<{ ok: boolean }>('/admin/users', { active: true, empty: '' });
    expect(result).toEqual({ ok: true });

    const [url, init] = fetchMock.mock.calls[0] as [string, RequestInit];
    expect(url).toContain('/admin/users?active=true');
    expect(url).not.toContain('empty=');
    const headers = init.headers as Headers;
    expect(headers.get('Authorization')).toBe('Bearer token-abc');
  });

  it('clears session as expired on 401 when token was present', async () => {
    sessionStore.set({
      token: 'token-abc',
      expiresAt: new Date(Date.now() + 60_000).toISOString(),
      user: { id: 1, username: 'admin', fullName: 'Admin', role: 'ADMIN', doctorId: null },
    });

    globalThis.fetch = vi.fn().mockResolvedValue(
      new Response(JSON.stringify({ code: 'UNAUTHORIZED', message: 'Token inválido' }), {
        status: 401,
        headers: { 'Content-Type': 'application/json' },
      }),
    );

    await expect(http.get('/admin/users')).rejects.toMatchObject({ status: 401, code: 'UNAUTHORIZED' });
    expect(sessionStore.get()).toBeNull();
    expect(sessionStore.consumeLogoutReason()).toBe('expired');
  });

  it('clears session as inactive on 403 USER_INACTIVE', async () => {
    sessionStore.set({
      token: 'token-abc',
      expiresAt: new Date(Date.now() + 60_000).toISOString(),
      user: { id: 2, username: 'admision', fullName: 'Admisión', role: 'FRONT_DESK', doctorId: null },
    });

    globalThis.fetch = vi.fn().mockResolvedValue(
      new Response(JSON.stringify({ code: 'USER_INACTIVE', message: 'Usuario desactivado' }), {
        status: 403,
        headers: { 'Content-Type': 'application/json' },
      }),
    );

    await expect(http.get('/front-desk/patients')).rejects.toBeInstanceOf(ApiError);
    expect(sessionStore.consumeLogoutReason()).toBe('inactive');
  });

  it('translates network failures into ApiError with status 0', async () => {
    globalThis.fetch = vi.fn().mockRejectedValue(new TypeError('Failed to fetch'));

    await expect(http.post('/auth/login', { username: 'a', password: 'b' }, { auth: false })).rejects.toMatchObject({
      status: 0,
      code: 'NETWORK_ERROR',
      message: NETWORK_ERROR_MESSAGE,
    });
  });

  it('extracts field errors and user-friendly messages', () => {
    const err = new ApiError(400, 'INVALID_DATA', 'Datos inválidos', [
      { field: 'username', message: 'El usuario es obligatorio' },
    ]);

    expect(err.isValidation).toBe(true);
    expect(err.isNetwork).toBe(false);
    expect(err.fieldMessage('username')).toBe('El usuario es obligatorio');
    expect(err.fieldErrors()).toEqual({ username: 'El usuario es obligatorio' });
    expect(getErrorMessage(err)).toBe('Datos inválidos');
    expect(getErrorMessage(new Error('raw'))).toBe(UNEXPECTED_ERROR_MESSAGE);
  });
});
