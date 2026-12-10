<script setup lang="ts">
// Fetched during SSR on first load; a failed request (502 from the proxy, network
// error) leaves `data` empty, which reads as "down" rather than throwing.
const { data } = await useFetch('/api/health', { key: 'backend-health' })
const status = computed(() => backendStatus(data.value))
</script>

<template>
  <p
    class="backend-status"
    :class="`backend-status--${status}`"
    data-testid="backend-status"
  >
    Backend: {{ status }}
  </p>
</template>

<style scoped>
.backend-status {
  display: inline-block;
  padding: 0.25rem 0.75rem;
  border-radius: 999px;
  font-family: system-ui, sans-serif;
  font-weight: 600;
}

.backend-status--up {
  background: #e6f4ea;
  color: #1e6b34;
}

.backend-status--down {
  background: #fdecea;
  color: #9b1c1c;
}
</style>
