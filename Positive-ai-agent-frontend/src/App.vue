<script setup>
import BasicLayout from './layouts/BasicLayout.vue'
</script>

<template>
  <a-config-provider>
    <BasicLayout />
  </a-config-provider>
</template>

<style>
* {
  box-sizing: border-box;
  margin: 0;
  padding: 0;
}

html, body {
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif;
  font-size: 14px;
  color: rgba(0, 0, 0, 0.85);
  background-color: #f0f2f5;
  width: 100%;
  height: 100%;
}

#app {
  width: 100%;
  height: 100%;
}
</style>
