<script setup lang="ts">
const { habits, error, create, rename, remove, toggleDay } = await useHabits()
</script>

<template>
  <section aria-labelledby="habits-heading">
    <h2 id="habits-heading">
      Your habits
    </h2>

    <AddHabitForm :submit="create" />

    <p
      v-if="error"
      class="load-error"
      role="alert"
    >
      Couldn't load your habits: {{ problemMessage(error) }}
    </p>
    <p
      v-else-if="habits.length === 0"
      class="empty"
      data-testid="empty-state"
    >
      No habits yet. Add your first one above.
    </p>
    <ul
      v-else
      class="habits"
    >
      <HabitRow
        v-for="habit in habits"
        :key="habit.id"
        :habit="habit"
        :rename="rename"
        :remove="remove"
        :toggle-day="toggleDay"
      />
    </ul>
  </section>
</template>

<style scoped>
h2 {
  font-size: 1.15rem;
  margin: 1.5rem 0 1rem;
}
.habits {
  list-style: none;
  margin: 0;
  padding: 0;
}
.empty {
  color: #6b6b76;
}
.load-error {
  color: #b42318;
}
</style>
