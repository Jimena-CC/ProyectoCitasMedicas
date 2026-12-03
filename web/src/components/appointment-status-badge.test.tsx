import { render, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'

import { AppointmentStatusBadge, SlotStatusBadge } from './appointment-status-badge'

describe('AppointmentStatusBadge', () => {
  it.each([
    ['BOOKED', 'Reservada'],
    ['ATTENDED', 'Atendida'],
    ['CANCELLED', 'Anulada'],
    ['NO_SHOW', 'No asistió'],
  ] as const)('muestra %s como "%s"', (status, label) => {
    render(<AppointmentStatusBadge status={status} />)
    expect(screen.getByText(label)).toBeInTheDocument()
  })
})

describe('SlotStatusBadge', () => {
  it.each([
    ['FREE', 'Libre'],
    ['BOOKED', 'Reservado'],
    ['BLOCKED', 'Bloqueado'],
  ] as const)('muestra %s como "%s"', (status, label) => {
    render(<SlotStatusBadge status={status} />)
    expect(screen.getByText(label)).toBeInTheDocument()
  })
})
