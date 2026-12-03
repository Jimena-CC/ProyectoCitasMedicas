import { defineConfig, mergeConfig } from 'vitest/config'

import viteConfig from './vite.config.ts'

/**
 * Pruebas unitarias y de componentes (Vitest + Testing Library). Reutiliza la configuración de Vite
 * (alias `@`, plugins) y solo agrega lo propio de las pruebas. Las pruebas E2E de Playwright viven en
 * `e2e/` y se ejecutan con `npm run test:e2e`, por eso aquí se limita `include` a `src/`.
 */
export default mergeConfig(
  viteConfig,
  defineConfig({
    test: {
      environment: 'jsdom',
      include: ['src/**/*.test.{ts,tsx}'],
      setupFiles: ['./src/test/setup.ts'],
      css: false,
      restoreMocks: true,
      coverage: {
        provider: 'v8',
        reporter: ['text-summary', 'html', 'lcov'],
        include: ['src/**/*.{ts,tsx}'],
        exclude: ['src/**/*.test.{ts,tsx}', 'src/test/**', 'src/components/ui/**', 'src/main.tsx', 'src/env.d.ts'],
      },
    },
  }),
)
