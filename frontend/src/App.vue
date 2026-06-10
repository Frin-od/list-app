<template>
  <div id="app-root">
    <!-- Main Content -->
    <router-view v-slot="{ Component }">
      <transition name="fade" mode="out-in">
        <component :is="Component" />
      </transition>
    </router-view>
  </div>
</template>

<script setup>
</script>

<style>
/* Global styles are in assets/lab-variables.css */

#app-root {
  min-height: 100vh;
  position: relative;
  background-color: var(--scandi-bg);
}

/* Page transition */
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.25s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
</style>
