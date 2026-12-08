<template>
  <a-layout class="layout">
    <a-layout-header class="header">
      <div class="logo">
        <icon-apps :size="24"/>
        <span class="title">DataGarden</span>
      </div>
      <a-menu mode="horizontal" :selected-keys="selectedKeys" @menu-item-click="handleMenuClick">
        <a-menu-item key="source">
          <icon-storage/>
          数据源管理
        </a-menu-item>
        <a-menu-item key="doris">
          <icon-cloud-download/>
          Doris管理
        </a-menu-item>
        <a-menu-item key="ods">
          <icon-layers/>
          ODS管理
        </a-menu-item>
      </a-menu>
    </a-layout-header>
    <a-layout-content class="content">
      <router-view/>
    </a-layout-content>
  </a-layout>
</template>

<script setup lang="ts">
import {ref, watch} from 'vue'
import {useRoute, useRouter} from 'vue-router'
import {IconApps, IconCloudDownload, IconLayers, IconStorage} from '@arco-design/web-vue/es/icon'

const router = useRouter()
const route = useRoute()

const selectedKeys = ref<string[]>(['source'])

watch(
    () => route.path,
    (path) => {
      if (path.startsWith('/source')) {
        selectedKeys.value = ['source']
      } else if (path.startsWith('/doris')) {
        selectedKeys.value = ['doris']
      } else if (path.startsWith('/ods')) {
        selectedKeys.value = ['ods']
      }
    },
    {immediate: true}
)

function handleMenuClick(key: string) {
  router.push(`/${key}`)
}
</script>

<style scoped>
.layout {
  min-height: 100vh;
}

.header {
  display: flex;
  align-items: center;
  padding: 0 20px;
  background: var(--color-bg-2);
  border-bottom: 1px solid var(--color-border);
}

.logo {
  display: flex;
  align-items: center;
  margin-right: 40px;
}

.logo .title {
  margin-left: 8px;
  font-size: 18px;
  font-weight: 600;
  color: var(--color-text-1);
}

.header :deep(.arco-menu) {
  flex: 1;
  background: transparent;
}

.header :deep(.arco-menu-horizontal) {
  border-bottom: none;
}

.content {
  padding: 16px;
  background: var(--color-bg-1);
}
</style>