<template>
  <div class="xc-rich-view" v-html="rendered" />
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { nodesToHtml, sanitizeHtml, type RichNode } from './richContent'

/** 阅读态统一组件：优先用服务端派生的 nodes（与 APP 完全一致），否则对 html 做白名单净化后再注入 */
const props = defineProps<{
  html?: string
  nodes?: RichNode[]
}>()
const rendered = computed(() => props.nodes?.length ? nodesToHtml(props.nodes) : sanitizeHtml(props.html))
</script>
