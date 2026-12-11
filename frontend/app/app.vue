<template>
  <main>
    <NuxtRouteAnnouncer />
    <header>
      <h1>Streakly</h1>
      <BackendStatus />
    </header>
    <NuxtPage />
  </main>
</template>

<style scoped>
main {
  max-width: 40rem;
  margin: 2rem auto;
  padding: 0 1rem;
  font-family: system-ui, sans-serif;
}
header {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 0.5rem;
}
h1 {
  margin: 0;
}
</style>
