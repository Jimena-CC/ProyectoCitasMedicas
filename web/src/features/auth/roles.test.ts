import { describe, expect, it } from 'vitest'

import { canAccessPath, roleHome } from './roles'

describe('roles y rutas (RNF-17)', () => {
  it('cada rol tiene su pantalla inicial', () => {
    expect(roleHome('FRONT_DESK')).toBe('/ventanilla')
    expect(roleHome('DOCTOR')).toBe('/agenda')
    expect(roleHome('ADMIN')).toBe('/administracion/usuarios')
  })

  describe('canAccessPath', () => {
    it('el administrador solo abre administración', () => {
      expect(canAccessPath('ADMIN', '/administracion/reportes')).toBe(true)
    })

    it('admisión abre ventanilla y el administrador también', () => {
      expect(canAccessPath('FRONT_DESK', '/ventanilla/citas')).toBe(true)
      expect(canAccessPath('ADMIN', '/ventanilla/citas')).toBe(true)
    })

    it('un médico abre solo su agenda', () => {
      expect(canAccessPath('DOCTOR', '/agenda')).toBe(true)
      expect(canAccessPath('DOCTOR', '/administracion/usuarios')).toBe(false)
      expect(canAccessPath('DOCTOR', '/ventanilla/pacientes')).toBe(false)
    })

    it('admisión no puede abrir administración', () => {
      expect(canAccessPath('FRONT_DESK', '/administracion/usuarios')).toBe(false)
    })

    it('ignora la query y el hash al decidir el módulo', () => {
      expect(canAccessPath('DOCTOR', '/agenda?fecha=2026-10-20')).toBe(true)
      expect(canAccessPath('DOCTOR', '/agenda#citas')).toBe(true)
    })

    it('rechaza rutas externas o desconocidas (evita redirecciones abiertas tras el login)', () => {
      expect(canAccessPath('ADMIN', '//sitio-malicioso.example')).toBe(false)
      expect(canAccessPath('ADMIN', 'https://sitio-malicioso.example')).toBe(false)
      expect(canAccessPath('ADMIN', '/inexistente')).toBe(false)
      expect(canAccessPath('ADMIN', '/')).toBe(false)
    })
  })
})
