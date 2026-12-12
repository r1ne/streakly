<script setup lang="ts">
const { signUp } = useAuth()
useHead({ title: 'Sign up · Streakly' })
</script>

<template>
  <section aria-labelledby="signup-heading">
    <h2 id="signup-heading">
      Create your account
    </h2>
    <AuthForm
      submit-label="Sign up"
      password-autocomplete="new-password"
      password-hint="At least 8 characters."
      :submit="signUp"
    />
    <p class="switch">
      Already have an account? <NuxtLink to="/login">
        Log in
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
