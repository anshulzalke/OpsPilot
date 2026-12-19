import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import '@testing-library/jest-dom/vitest';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import CreateTicketPage from './pages/tickets/CreateTicketPage';
import TicketListPage from './pages/tickets/TicketListPage';
import TicketDetailPage from './pages/tickets/TicketDetailPage';
import { ToastProvider } from './context/ToastContext';
import { AuthProvider } from './context/AuthContext';
import { authService } from './services/authService';
import { categoryService } from './services/categoryService';
import { ticketService } from './services/ticketService';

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

vi.mock('./services/categoryService', () => ({
  categoryService: {
    listActive: vi.fn(),
  },
}));

vi.mock('./services/ticketService', () => ({
  ticketService: {
    createTicket: vi.fn(),
    listTickets: vi.fn(),
    getTicket: vi.fn(),
    listComments: vi.fn(),
    listAttachments: vi.fn(),
    getStatusHistory: vi.fn(),
  },
}));

vi.mock('./services/assignmentService', () => ({
  assignmentService: {
    getHistory: vi.fn().mockResolvedValue([]),
  },
}));

vi.mock('./services/slaService', () => ({
  slaService: {
    getTicketSla: vi.fn().mockResolvedValue({
      responseTargetMinutes: 60,
      resolutionTargetMinutes: 480,
      responseDueAt: new Date(Date.now() + 3600_000).toISOString(),
      resolutionDueAt: new Date(Date.now() + 28800_000).toISOString(),
      slaStatus: 'ON_TRACK',
      responseBreached: false,
      resolutionBreached: false,
    }),
  },
}));

function renderWithAuth(ui, initialEntries = ['/']) {
  return render(
    <MemoryRouter initialEntries={initialEntries}>
      <ToastProvider>
        <AuthProvider>{ui}</AuthProvider>
      </ToastProvider>
    </MemoryRouter>
  );
}

describe('OpsPilot Phase 4 Ticket Portal UI', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    authService.refresh.mockResolvedValue({
      accessToken: 'jwt',
      user: { id: 1, fullName: 'Neha', email: 'neha@opspilot.local', role: 'EMPLOYEE' },
    });
    categoryService.listActive.mockResolvedValue([
      { id: 2, name: 'Network & VPN', slug: 'network-vpn', defaultPriority: 'HIGH', active: true },
    ]);
  });

  it('validates create ticket form fields before submitting', async () => {
    renderWithAuth(<CreateTicketPage />);
    await waitFor(() => expect(screen.getByText('Network & VPN')).toBeInTheDocument());

    fireEvent.click(screen.getByRole('button', { name: /submit ticket/i }));
    await waitFor(() => {
      expect(screen.getByText('Issue summary is required')).toBeInTheDocument();
      expect(screen.getByText('Description is required')).toBeInTheDocument();
    });
    expect(ticketService.createTicket).not.toHaveBeenCalled();
  });

  it('renders ticket list rows and handles API failure cleanly', async () => {
    ticketService.listTickets.mockResolvedValueOnce({
      content: [
        {
          id: 99,
          ticketNumber: 'OPS-2026-00001',
          title: 'VPN disconnected',
          categoryName: 'Network & VPN',
          priority: 'HIGH',
          status: 'ASSIGNED',
          requesterName: 'Neha',
          assignedAgentName: 'Priya Nair',
          createdAt: '2026-12-18T10:00:00Z',
        },
      ],
      page: 0,
      totalPages: 1,
      totalElements: 1,
    });

    renderWithAuth(
      <TicketListPage title="My Support Tickets" subtitle="Sub" detailBasePath="/employee/tickets" />
    );

    await waitFor(() => {
      expect(screen.getByText('OPS-2026-00001')).toBeInTheDocument();
      expect(screen.getByText('VPN disconnected')).toBeInTheDocument();
    });

    ticketService.listTickets.mockRejectedValueOnce({
      response: { data: { message: 'Service temporarily unavailable' } },
    });

    renderWithAuth(
      <TicketListPage title="Queue" subtitle="Sub" detailBasePath="/employee/tickets" />
    );

    await waitFor(() => {
      expect(screen.getByText('Service temporarily unavailable')).toBeInTheDocument();
    });
  });

  it('hides internal note toggle from employees on ticket details', async () => {
    ticketService.getTicket.mockResolvedValueOnce({
      id: 5,
      ticketNumber: 'OPS-2026-00005',
      title: 'Laptop battery issue',
      description: 'Battery drains rapidly',
      categoryName: 'Hardware & Laptops',
      priority: 'MEDIUM',
      status: 'ASSIGNED',
      requesterName: 'Neha',
      assignedAgentId: 2,
      assignedAgentName: 'Priya Nair',
      createdAt: '2026-12-18T10:00:00Z',
    });
    ticketService.listComments.mockResolvedValueOnce([]);
    ticketService.listAttachments.mockResolvedValueOnce([]);
    ticketService.getStatusHistory.mockResolvedValueOnce([]);

    renderWithAuth(
      <Routes>
        <Route path="/employee/tickets/:id" element={<TicketDetailPage />} />
      </Routes>,
      ['/employee/tickets/5']
    );

    await waitFor(() => {
      expect(screen.getByText('OPS-2026-00005')).toBeInTheDocument();
      expect(screen.getByText('SLA Tracking')).toBeInTheDocument();
      expect(screen.getByText('ON TRACK')).toBeInTheDocument();
    });
    expect(screen.queryByText(/Post as Private Internal Note/i)).not.toBeInTheDocument();
  });
});
