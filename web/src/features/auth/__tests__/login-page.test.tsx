import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router';
import { beforeEach, describe, expect, it, vi } from 'vitest';

import { AuthProvider } from '@/features/auth/auth-provider';
import { LoginPage } from '@/features/auth/login-page';
import { ApiError } from '@/lib/api/client';
import { authApi } from '@/lib/api/auth';
import { sessionStore } from '@/lib/session';

vi.mock('@/lib/api/auth', () => ({
  authApi: {
    login: vi.fn(),
  },
}));

function renderLogin(initialEntry = '/login') {
  return render(
    <AuthProvider>
      <MemoryRouter initialEntries={[initialEntry]}>
        <Routes>
          <Route path='/login' element={<LoginPage />} />
          <Route path='/ventanilla' element={<div>Panel de Ventanilla</div>} />
          <Route path='/administracion/usuarios' element={<div>Panel de Administración</div>} />
        </Routes>
      </MemoryRouter>
    </AuthProvider>,
  );
}

describe('LoginPage', () => {
  beforeEach(() => {
    sessionStorage.clear();
    sessionStore.clear('manual');
    sessionStore.consumeLogoutReason();
    vi.clearAllMocks();
  });

  it('shows validation errors when submitting empty credentials', async () => {
    const user = userEvent.setup();
    renderLogin();

    await user.click(screen.getByRole('button', { name: 'Iniciar sesión' }));

    expect(screen.getByText('Ingresa tu usuario.')).toBeInTheDocument();
    expect(screen.getByText('Ingresa tu contraseña.')).toBeInTheDocument();
    expect(authApi.login).not.toHaveBeenCalled();
  });

  it('toggles password visibility', async () => {
    const user = userEvent.setup();
    renderLogin();

    const passwordInput = screen.getByLabelText(/Contraseña/);
    expect(passwordInput).toHaveAttribute('type', 'password');

    await user.click(screen.getByRole('button', { name: 'Mostrar contraseña' }));
    expect(passwordInput).toHaveAttribute('type', 'text');

    await user.click(screen.getByRole('button', { name: 'Ocultar contraseña' }));
    expect(passwordInput).toHaveAttribute('type', 'password');
  });

  it('logs in FRONT_DESK user and redirects to /ventanilla', async () => {
    const user = userEvent.setup();
    vi.mocked(authApi.login).mockResolvedValue({
      token: 'jwt-front-desk',
      expiresAt: new Date(Date.now() + 3600_000).toISOString(),
      user: { id: 2, username: 'admision', fullName: 'María Admisión', role: 'FRONT_DESK', doctorId: null },
    });

    renderLogin();

    await user.type(screen.getByLabelText(/Usuario/), ' admision ');
    await user.type(screen.getByLabelText(/Contraseña/), 'admision123');
    await user.click(screen.getByRole('button', { name: 'Iniciar sesión' }));

    await waitFor(() => {
      expect(screen.getByText('Panel de Ventanilla')).toBeInTheDocument();
    });
    expect(authApi.login).toHaveBeenCalledWith({ username: 'admision', password: 'admision123' });
  });

  it('displays server error message on failed login', async () => {
    const user = userEvent.setup();
    vi.mocked(authApi.login).mockRejectedValue(
      new ApiError(401, 'INVALID_CREDENTIALS', 'Usuario o contraseña incorrectos.'),
    );

    renderLogin();

    await user.type(screen.getByLabelText(/Usuario/), 'admin');
    await user.type(screen.getByLabelText(/Contraseña/), 'wrong');
    await user.click(screen.getByRole('button', { name: 'Iniciar sesión' }));

    expect(await screen.findByText('Usuario o contraseña incorrectos.')).toBeInTheDocument();
  });
});
