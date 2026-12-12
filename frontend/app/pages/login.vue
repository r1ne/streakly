<script setup lang="ts">
const { logIn } = useAuth()
useHead({ title: 'Log in · Streakly' })
</script>

<template>
  <section aria-labelledby="login-heading">
    <h2 id="login-heading">
      Log in
    </h2>
    <AuthForm
      submit-label="Log in"
      password-autocomplete="current-password"
      :submit="logIn"
    />
    <p class="switch">
      No account yet? <NuxtLink to="/signup">
        Sign up
      </NuxtLink>
    </p>
  </section>
</template>

<style scoped>
h2 {
  font-size: 1.15rem;
  margin: 1.5rem 0 0.5rem;
}
.switch {
  margin-top: 1.5rem;
}
</style>
