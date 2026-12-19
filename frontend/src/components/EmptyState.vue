<template>
  <div class="empty">
    <div class="empty-icon">
      <component :is="icon || Inbox" :size="22" />
    </div>
    <h3>{{ title }}</h3>
    <p v-if="description">{{ description }}</p>
    <slot />
  </div>
</template>

<script setup lang="ts">
import { Inbox } from 'lucide-vue-next'
defineProps<{ title: string; description?: string; icon?: any }>()
</script>