import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';

import { AppointmentStatusBadge, SlotStatusBadge } from '@/components/appointment-status-badge';

describe('AppointmentStatusBadge and SlotStatusBadge', () => {
  it('renders Spanish labels for all appointment statuses', () => {
    render(
      <div>
        <AppointmentStatusBadge status='BOOKED' />
        <AppointmentStatusBadge status='ATTENDED' />
        <AppointmentStatusBadge status='CANCELLED' />
        <AppointmentStatusBadge status='NO_SHOW' />
      </div>,
    );

    expect(screen.getByText('Reservada')).toBeInTheDocument();
    expect(screen.getByText('Atendida')).toBeInTheDocument();
    expect(screen.getByText('Anulada')).toBeInTheDocument();
    expect(screen.getByText('No asistió')).toBeInTheDocument();
  });

  it('renders Spanish labels for all slot statuses', () => {
    render(
      <div>
        <SlotStatusBadge status='FREE' />
        <SlotStatusBadge status='BOOKED' />
        <SlotStatusBadge status='BLOCKED' />
      </div>,
    );

    expect(screen.getByText('Libre')).toBeInTheDocument();
    expect(screen.getByText('Reservado')).toBeInTheDocument();
    expect(screen.getByText('Bloqueado')).toBeInTheDocument();
  });
});
