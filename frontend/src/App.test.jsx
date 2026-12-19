import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import '@testing-library/jest-dom/vitest';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import LoginPage from './pages/auth/LoginPage';
import ProtectedRoute from './routes/ProtectedRoute';
import RoleRoute from './routes/RoleRoute';
import { AuthProvider } from './context/AuthContext';
import { ToastProvider } from './context/ToastContext';
import { authService } from './services/authService';

vi.mock('./services/authService', () => ({
  authService: {
    ensureCsrf: vi.fn(),
    refresh: vi.fn(),
    login: vi.fn(),
    register: vi.fn(),
    logout: vi.fn(),
    me: vi.fn(),
  },
}));

function renderWithProviders(ui, initialEntries = ['/login']) {
  return render(
    <MemoryRouter initialEntries={initialEntries}>
      <ToastProvider>
        <AuthProvider>{ui}</AuthProvider>
      </ToastProvider>
    </MemoryRouter>
  );
}

describe('OpsPilot Phase 3 Auth & Routing UI', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    authService.refresh.mockRejectedValue(new Error('No active cookie'));
  });

  it('validates required login fields and renders API error on invalid login', async () => {
    authService.login.mockRejectedValueOnce({
      response: { data: { message: 'Invalid email or password' } },
    });

    renderWithProviders(
      <Routes>
        <Route path="/login" element={<LoginPage />} />
      </Routes>
    );

    await waitFor(() => expect(screen.getByText('Sign in to OpsPilot')).toBeInTheDocument());

    fireEvent.click(screen.getByRole('button', { name: /sign in/i }));
    await waitFor(() => {
      expect(screen.getByText('Email address is required')).toBeInTheDocument();
      expect(screen.getByText('Password is required')).toBeInTheDocument();
    });

    fireEvent.change(screen.getByLabelText(/work email/i), { target: { value: 'user@company.com' } });
    fireEvent.change(screen.getByLabelText(/^password$/i), { target: { value: 'wrongpass' } });
    fireEvent.click(screen.getByRole('button', { name: /sign in/i }));

    await waitFor(() => {
      expect(screen.getByRole('alert')).toHaveTextContent('Invalid email or password');
    });
  });

  it('redirects unauthenticated users away from protected routes to login', async () => {
    renderWithProviders(
      <Routes>
        <Route path="/login" element={<div>Login Screen</div>} />
        <Route element={<ProtectedRoute />}>
          <Route path="/employee/dashboard" element={<div>Employee Secret</div>} />
        </Route>
      </Routes>,
      ['/employee/dashboard']
    );

    await waitFor(() => {
      expect(screen.getByText('Login Screen')).toBeInTheDocument();
    });
    expect(screen.queryByText('Employee Secret')).not.toBeInTheDocument();
  });

  it('blocks employee role from accessing admin route', async () => {
    authService.refresh.mockResolvedValueOnce({
      accessToken: 'jwt-token',
      user: { id: 10, fullName: 'Neha', email: 'neha@opspilot.local', role: 'EMPLOYEE' },
    });

    renderWithProviders(
      <Routes>
        <Route path="/employee/dashboard" element={<div>Employee Home</div>} />
        <Route element={<ProtectedRoute />}>
          <Route element={<RoleRoute allowedRoles={['ADMIN']} />}>
            <Route path="/admin/overview" element={<div>Admin Secret</div>} />
          </Route>
        </Route>
      </Routes>,
      ['/admin/overview']
    );

    await waitFor(() => {
      expect(screen.getByText('Employee Home')).toBeInTheDocument();
    });
    expect(screen.queryByText('Admin Secret')).not.toBeInTheDocument();
  });
});
