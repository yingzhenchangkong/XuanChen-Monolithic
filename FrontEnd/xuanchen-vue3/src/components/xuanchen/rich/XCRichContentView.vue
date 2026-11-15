<template>
  <div class="xc-rich-view" v-html="rendered" />
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { nodesToHtml, type RichNode } from './richContent'

/** 阅读态统一组件：优先用服务端派生的 nodes（与 APP 完全一致），否则用净化 HTML */
const props = defineProps<{
  html?: string
  nodes?: RichNode[]
}>()
const rendered = computed(() => props.nodes?.length ? nodesToHtml(props.nodes) : (props.html ?? ''))
</script>
