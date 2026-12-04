import { beforeEach, describe, expect, it, vi } from 'vitest';

import type { UserInfo } from '@/lib/api/types';
import { LOGOUT_MESSAGES, sessionStore } from '@/lib/session';

const SAMPLE_USER: UserInfo = {
  id: 1,
  username: 'admision',
  fullName: 'María López',
  role: 'FRONT_DESK',
  doctorId: null,
};

describe('sessionStore', () => {
  beforeEach(() => {
    sessionStorage.clear();
    sessionStore.clear('manual');
    sessionStore.consumeLogoutReason();
  });

  it('stores and retrieves session in memory and sessionStorage', () => {
    const expiresAt = new Date(Date.now() + 60 * 60 * 1000).toISOString();
    sessionStore.set({ token: 'jwt-123', expiresAt, user: SAMPLE_USER });

    expect(sessionStore.getToken()).toBe('jwt-123');
    expect(sessionStore.get()?.user.username).toBe('admision');
    expect(sessionStorage.getItem('medicitas.backoffice.session')).toContain('jwt-123');
  });

  it('notifies subscribers and tracks one-time logout reason', () => {
    const listener = vi.fn();
    const unsubscribe = sessionStore.subscribe(listener);

    sessionStore.set({
      token: 'jwt-123',
      expiresAt: new Date(Date.now() + 60_000).toISOString(),
      user: SAMPLE_USER,
    });
    sessionStore.clear('expired');

    expect(listener).toHaveBeenCalledTimes(2);
    expect(sessionStore.get()).toBeNull();
    expect(sessionStore.consumeLogoutReason()).toBe('expired');
    expect(sessionStore.consumeLogoutReason()).toBeNull();
    expect(LOGOUT_MESSAGES.expired).toContain('expiró');

    unsubscribe();
  });
});
