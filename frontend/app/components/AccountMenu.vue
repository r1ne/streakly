<script setup lang="ts">
const { user, logOut } = useAuth()
const pending = ref(false)

async function onLogOut() {
  pending.value = true
  try {
    await logOut()
  }
  finally {
    pending.value = false
  }
}
</script>

<template>
  <div
    v-if="user"
    class="account-menu"
  >
    <span
      class="account-menu__email"
      data-testid="account-email"
    >{{ user.email }}</span>
    <button
      type="button"
      :disabled="pending"
      @click="onLogOut"
    >
      Log out
    </button>
  </div>
</template>

<style scoped>
.account-menu {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  min-width: 0;
}
.account-menu__email {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: #44444f;
}
button {
  flex-shrink: 0;
  white-space: nowrap;
  padding: 0.3rem 0.7rem;
  font: inherit;
  border: 1px solid #b8b8c0;
  border-radius: 6px;
  background: #fff;
  cursor: pointer;
}
button:disabled {
  opacity: 0.6;
  cursor: default;
}
</style>
