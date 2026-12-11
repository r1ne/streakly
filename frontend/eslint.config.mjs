// @ts-check
import withNuxt from './.nuxt/eslint.config.mjs'

export default withNuxt(
  // Playwright's generated output (HTML report, traces) is not source code.
  { ignores: ['playwright-report/**', 'test-results/**'] },
)
