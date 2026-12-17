<script setup>
import { ref } from 'vue'
import Workbench from './views/Workbench.vue'
import Diagnostics from './views/Diagnostics.vue'

const view = ref('workbench')
</script>

<template>
  <div class="app">
    <header class="topbar">
      <div>
        <span class="brand">课堂听诊</span>
        <span class="brand-sub">课堂转写稿学情诊断与复习推荐工作台</span>
      </div>
      <nav class="nav">
        <button :class="{ active: view === 'workbench' }" @click="view = 'workbench'">课时工作台</button>
        <button :class="{ active: view === 'diagnostics' }" @click="view = 'diagnostics'">诊断与复习</button>
      </nav>
      <div class="topbar-spacer"></div>
    </header>
    <Workbench v-if="view === 'workbench'" />
    <Diagnostics v-else />
  </div>
</template>
