// https://nuxt.com/docs/api/configuration/nuxt-config
export default defineNuxtConfig({
  modules: ['@nuxt/eslint', '@nuxt/test-utils/module'],
  compatibilityDate: '2025-07-15',
  devtools: { enabled: true },
  typescript: {
    // Type-check the tests too; they use the app's aliases and auto-imports.
    tsConfig: { include: ['../tests/**/*.ts'] },
  },
  runtimeConfig: {
    // Server-only. Overridden at runtime by NUXT_API_BASE (e.g. the Cloud Run API URL).
    apiBase: 'http://localhost:8080',
  },
})
