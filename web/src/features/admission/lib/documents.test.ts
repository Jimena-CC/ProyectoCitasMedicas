import { describe, expect, it } from 'vitest'

import {
  documentMaxLength,
  isDocumentType,
  lookupFromParams,
  lookupToParams,
  sanitizeDocumentNumber,
  validateDocumentNumber,
} from './documents'

describe('documentos de identidad', () => {
  describe('isDocumentType', () => {
    it('acepta solo los tipos que conoce la API', () => {
      expect(isDocumentType('DNI')).toBe(true)
      expect(isDocumentType('CE')).toBe(true)
      expect(isDocumentType('PAS')).toBe(true)
      expect(isDocumentType('RUC')).toBe(false)
      expect(isDocumentType('')).toBe(false)
      expect(isDocumentType(null)).toBe(false)
      expect(isDocumentType(undefined)).toBe(false)
    })
  })

  describe('documentMaxLength', () => {
    it('el DNI tiene 8 dígitos y los demás hasta 12 caracteres', () => {
      expect(documentMaxLength('DNI')).toBe(8)
      expect(documentMaxLength('CE')).toBe(12)
      expect(documentMaxLength('PAS')).toBe(12)
    })
  })

  describe('sanitizeDocumentNumber', () => {
    it('el DNI conserva solo dígitos y se corta a 8', () => {
      expect(sanitizeDocumentNumber('DNI', '45a87-1236999')).toBe('45871236')
    })

    it('CE y pasaporte conservan letras y números en mayúscula', () => {
      expect(sanitizeDocumentNumber('PAS', 'ab-123 456')).toBe('AB123456')
      expect(sanitizeDocumentNumber('CE', '00 12*34')).toBe('001234')
    })

    it('se corta a 12 caracteres en CE y pasaporte', () => {
      expect(sanitizeDocumentNumber('PAS', 'abcdefghijklmnop')).toBe('ABCDEFGHIJKL')
    })
  })

  describe('validateDocumentNumber', () => {
    it('exige el número', () => {
      expect(validateDocumentNumber('DNI', '   ')).toBe('Ingresa el número de documento.')
    })

    it('el DNI debe tener exactamente 8 dígitos', () => {
      expect(validateDocumentNumber('DNI', '1234567')).toBe('El DNI debe tener 8 dígitos.')
      expect(validateDocumentNumber('DNI', '45871236')).toBeNull()
    })

    it('CE y pasaporte piden al menos 6 caracteres', () => {
      expect(validateDocumentNumber('CE', '12345')).toBe('El número debe tener al menos 6 caracteres.')
      expect(validateDocumentNumber('PAS', 'AB123456')).toBeNull()
    })
  })

  describe('lookupFromParams / lookupToParams', () => {
    it('convierte parámetros válidos de la URL en una búsqueda', () => {
      const params = new URLSearchParams({ documentType: 'DNI', documentNumber: '45871236' })
      expect(lookupFromParams(params)).toEqual({ documentType: 'DNI', documentNumber: '45871236' })
    })

    it('rechaza una URL editada a mano con datos inválidos', () => {
      expect(lookupFromParams(new URLSearchParams({ documentType: 'DNI', documentNumber: '123' }))).toBeNull()
      expect(lookupFromParams(new URLSearchParams({ documentType: 'DNI', documentNumber: '4587<script>' }))).toBeNull()
      expect(lookupFromParams(new URLSearchParams({ documentType: 'XYZ', documentNumber: '45871236' }))).toBeNull()
      expect(lookupFromParams(new URLSearchParams({ documentType: 'DNI' }))).toBeNull()
    })

    it('ida y vuelta conserva la búsqueda', () => {
      const lookup = { documentType: 'PAS' as const, documentNumber: 'AB123456' }
      expect(lookupFromParams(new URLSearchParams(lookupToParams(lookup)))).toEqual(lookup)
    })
  })
})
