<template>
  <div class="toast-host" aria-live="polite">
    <div v-for="t in ui.toasts" :key="t.id" class="toast" :class="t.type" @click="ui.removeToast(t.id)">
      <CircleCheck v-if="t.type === 'success'" :size="16" style="margin-top: 2px; flex: 0 0 16px" />
      <CircleAlert v-else-if="t.type === 'error'" :size="16" style="margin-top: 2px; flex: 0 0 16px" />
      <Info v-else :size="16" style="margin-top: 2px; flex: 0 0 16px" />
      <span>{{ t.message }}</span>
    </div>
  </div>
</template>

<script setup lang="ts">
import { CircleAlert, CircleCheck, Info } from 'lucide-vue-next'
import { useUiStore } from '@/stores/ui'
const ui = useUiStore()
</script>