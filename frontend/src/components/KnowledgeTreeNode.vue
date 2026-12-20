<template>
  <div class="kt-node">
    <div class="kt-row" :class="{ clickable: hasChildren }" @click="hasChildren && (open = !open)">
      <button v-if="hasChildren" type="button" class="kt-toggle" :aria-label="open ? '收起子节点' : '展开子节点'" @click.stop="open = !open">
        <ChevronDown :size="14" :class="{ collapsed: !open }" />
      </button>
      <span v-else class="kt-leaf-dot"></span>
      <div class="kt-card">
        <div class="row between" style="gap: 10px">
          <strong>{{ data.name }}</strong>
          <span class="kt-mastery" :class="levelClass">{{ data.mastery || 0 }}%</span>
        </div>
        <p v-if="data.description" class="kt-desc">{{ data.description }}</p>
        <div class="kt-bar"><span :class="levelClass" :style="{ width: `${Math.min(100, data.mastery || 0)}%` }"></span></div>
      </div>
    </div>
    <div v-if="hasChildren && open" class="kt-children">
      <KnowledgeTreeNode v-for="child in node.children" :key="childKey(child)" :node="child" :depth="depth + 1" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { ChevronDown } from 'lucide-vue-next'

defineOptions({ name: 'KnowledgeTreeNode' })

const props = defineProps<{ node: any; depth: number }>()
const open = ref(true)
// 兼容两种入参：{ node, children } 包装结构，或直接传入知识点对象
const data = computed<any>(() => props.node?.node || props.node || {})
const hasChildren = computed(() => Array.isArray(props.node?.children) && props.node.children.length > 0)
const levelClass = computed(() => {
  const m = data.value.mastery || 0
  return m >= 70 ? 'high' : m >= 40 ? 'mid' : 'low'
})
function childKey(child: any) {
  return child?.node?.id ?? child?.id
}
</script>

<style scoped>
.kt-row { display: flex; align-items: flex-start; gap: 8px; position: relative; }
.kt-row.clickable { cursor: pointer; }
.kt-toggle {
  width: 22px; height: 22px; flex: 0 0 22px; border: 1px solid #d9d1c2; background: #fffefb;
  border-radius: 5px; display: grid; place-items: center; color: #6f8076; margin-top: 8px; padding: 0;
}
.kt-toggle:hover { border-color: var(--pine); color: var(--pine); }
.kt-toggle svg { transition: transform .18s; }
.kt-toggle svg.collapsed { transform: rotate(-90deg); }
.kt-leaf-dot { width: 7px; height: 7px; border-radius: 50%; background: #b9b09f; flex: 0 0 7px; margin: 16px 7px 0; }
.kt-card { flex: 1; min-width: 0; border: 1px solid #e9e3d7; background: #fffefb; border-radius: 9px; padding: 9px 11px; transition: border-color .15s; }
.kt-row.clickable:hover .kt-card { border-color: #b9d0c1; }
.kt-card strong { font-size: 13px; color: #233129; line-height: 1.5; }
.kt-mastery { font-size: 11px; font-weight: 700; padding: 2px 6px; border-radius: 4px; flex: 0 0 auto; }
.kt-mastery.high, .kt-bar span.high { background: var(--pine); color: #fff; }
.kt-mastery.mid, .kt-bar span.mid { background: #c79a58; color: #fff; }
.kt-mastery.low, .kt-bar span.low { background: #ded7c8; color: #6f6b60; }
.kt-desc { font-size: 12px; color: var(--muted); line-height: 1.65; margin-top: 4px; }
.kt-bar { height: 4px; border-radius: 99px; background: #f0ebe1; margin-top: 8px; overflow: hidden; }
.kt-bar span { display: block; height: 100%; border-radius: 99px; }
.kt-children { margin-left: 11px; padding-left: 16px; border-left: 1px dashed #dcd5c7; margin-top: 8px; display: flex; flex-direction: column; gap: 8px; }
</style>