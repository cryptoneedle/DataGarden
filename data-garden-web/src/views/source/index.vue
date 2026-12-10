<template>
  <div class="source-page">
    <!-- 左侧树形导航 -->
    <div class="left-panel">
      <div class="panel-header">
        <div class="panel-header-left">
          <span class="panel-title">数据源目录</span>
          <a-tooltip content="同步 DolphinScheduler 关联数据">
            <a-button class="ds-sync-btn" type="text" size="small" :loading="dsSyncLoading" @click="handleSyncDs">
              <icon-sync/>
              同步DS
            </a-button>
          </a-tooltip>
        </div>
        <a-space :size="4">
          <a-tooltip content="刷新">
            <a-button size="small" type="secondary" @click="refreshTree">
              <icon-refresh/>
            </a-button>
          </a-tooltip>
          <a-button type="primary" size="small" @click="handleCreate">
            <icon-plus/>
            新增
          </a-button>
        </a-space>
      </div>
      <DataSourceTree
          :tree-data="sourceStore.treeNodes"
          :loading="sourceStore.treeLoading"
          v-model:selected-keys="selectedKeys"
          v-model:expanded-keys="expandedKeys"
          @select="handleSelect"
          @sync="handleSync"
          @toggle-enabled="handleToggleEnabled"
          @edit="handleEdit"
          @configure="handleConfigure"
      />
    </div>

    <!-- 右侧详情面板 -->
    <div class="right-panel">
      <a-spin :loading="sourceStore.listLoading" style="width: 100%; height: 100%">
        <!-- 未选中节点 -->
        <div v-if="!selectedNode" class="empty-panel">
          <a-empty description="请选择左侧数据源节点查看详情"/>
        </div>

        <!-- Catalog详情 -->
        <CatalogDetail
            v-else-if="selectedNode.nodeType === 'CATALOG' || selectedNode.nodeType === 'DS_CATALOG'"
            ref="catalogDetailRef"
            :catalog-name="selectedNode.name"
            :node-type="selectedNode.nodeType"
            @sync="handleSyncCatalog"
        />

        <!-- Database详情 -->
        <DatabaseDetail
            v-else-if="selectedNode.nodeType === 'DATABASE'"
            :catalog-name="getCatalogName()"
            :database-name="selectedNode.name"
            @sync="handleSyncDatabase"
        />

        <!-- Table详情 -->
        <TableDetail
            v-else-if="selectedNode.nodeType === 'TABLE'"
            :catalog-name="getCatalogName()"
            :database-name="getDatabaseName()"
            :table-name="selectedNode.name"
            @sync="handleSyncTable"
        />

        <!-- Column详情 -->
        <ColumnDetail
            v-else-if="selectedNode.nodeType === 'COLUMN'"
            :catalog-name="getCatalogName()"
            :database-name="getDatabaseName()"
            :table-name="getTableName()"
            :column-name="selectedNode.name"
        />
      </a-spin>
    </div>
  </div>
</template>

<script setup lang="ts">
import {onMounted, ref} from 'vue'
import {useRouter} from 'vue-router'
import {Message} from '@arco-design/web-vue'
import {IconPlus, IconRefresh, IconSync} from '@arco-design/web-vue/es/icon'
import {syncDolphinScheduler} from '@/api/source'
import {useSourceStore} from '@/stores/source'
import type {SourceTreeDto} from '@/types/source'
import DataSourceTree from '@/components/DataSourceTree/index.vue'
import CatalogDetail from './CatalogDetail.vue'
import DatabaseDetail from './DatabaseDetail.vue'
import TableDetail from './TableDetail.vue'
import ColumnDetail from './ColumnDetail.vue'

const router = useRouter()
const sourceStore = useSourceStore()

const selectedKeys = ref<string[]>([])
const expandedKeys = ref<string[]>([])
const selectedNode = ref<SourceTreeDto | null>(null)
const catalogDetailRef = ref<InstanceType<typeof CatalogDetail> | null>(null)
const dsSyncLoading = ref(false)

onMounted(() => {
  refreshTree()
})

// 刷新树
async function refreshTree() {
  await sourceStore.fetchTreeData()
}

// 同步DS数据
async function handleSyncDs() {
  dsSyncLoading.value = true
  try {
    await syncDolphinScheduler()
    await refreshTree()
    await catalogDetailRef.value?.refresh()
    Message.success('DS同步完成')
  } catch (error) {
    console.error('DS同步失败:', error)
  } finally {
    dsSyncLoading.value = false
  }
}

// 选择节点
function handleSelect(node: SourceTreeDto | null) {
  selectedNode.value = node
  sourceStore.selectNode(node)
}

// 新增数据源
function handleCreate() {
  router.push('/source/catalog/create')
}

// 编辑数据源
function handleEdit(node: SourceTreeDto) {
  if (node.nodeType === 'CATALOG') {
    router.push(`/source/catalog/${node.name}/edit`)
  }
}

// 配置DS数据源
function handleConfigure(node: SourceTreeDto) {
  if (node.nodeType === 'DS_CATALOG') {
    router.push(`/source/catalog/${node.name}/edit`)
  }
}

// 同步节点
async function handleSync(node: SourceTreeDto) {
  try {
    const path = sourceStore.getNodePath(node)
    if (node.nodeType === 'CATALOG') {
      await sourceStore.syncCatalog(node.name)
      Message.success('同步成功')
    } else if (node.nodeType === 'DATABASE' && path.catalogName) {
      await sourceStore.syncDatabase(path.catalogName, node.name)
      Message.success('同步成功')
    } else if (node.nodeType === 'TABLE' && path.catalogName && path.databaseName) {
      await sourceStore.syncTable(path.catalogName, path.databaseName, node.name)
      Message.success('同步成功')
    }
  } catch (error) {
    console.error('同步失败:', error)
  }
}

// 切换启用状态
async function handleToggleEnabled(node: SourceTreeDto, enabled: boolean) {
  try {
    const path = sourceStore.getNodePath(node)
    if (node.nodeType === 'DATABASE' && path.catalogName) {
      await sourceStore.toggleDatabaseEnabled(path.catalogName, node.name, enabled)
      await refreshTree()
      Message.success(enabled ? '已启用' : '已禁用')
    } else if (node.nodeType === 'TABLE' && path.catalogName && path.databaseName) {
      await sourceStore.toggleTableEnabled(path.catalogName, path.databaseName, node.name, enabled)
      await refreshTree()
      Message.success(enabled ? '已启用' : '已禁用')
    }
  } catch (error) {
    console.error('操作失败:', error)
  }
}

// 同步Catalog
async function handleSyncCatalog() {
  if (selectedNode.value) {
    await handleSync(selectedNode.value)
  }
}

// 同步Database
async function handleSyncDatabase() {
  if (selectedNode.value) {
    await handleSync(selectedNode.value)
  }
}

// 同步Table
async function handleSyncTable() {
  if (selectedNode.value) {
    await handleSync(selectedNode.value)
  }
}

// 从节点获取路径信息
function getCatalogName(): string {
  if (!selectedNode.value) return ''
  const path = sourceStore.getNodePath(selectedNode.value)
  return path.catalogName || ''
}

function getDatabaseName(): string {
  if (!selectedNode.value) return ''
  const path = sourceStore.getNodePath(selectedNode.value)
  return path.databaseName || ''
}

function getTableName(): string {
  if (!selectedNode.value) return ''
  const path = sourceStore.getNodePath(selectedNode.value)
  return path.tableName || ''
}
</script>

<style scoped>
.source-page {
  display: flex;
  height: calc(100vh - 72px);
  gap: 16px;
}

.left-panel {
  width: 320px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  background: var(--color-bg-2);
  border-radius: 4px;
  border: 1px solid var(--color-border);
}

.panel-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
  padding: 10px 12px;
  background-color: var(--color-fill-1);
  border-bottom: 1px solid var(--color-border);
  border-radius: 4px 4px 0 0;
}

.panel-header-left {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}

.panel-title {
  flex-shrink: 0;
  font-weight: 600;
  font-size: 14px;
  color: var(--color-text-1);
}

.ds-sync-btn {
  padding: 0 6px;
  font-weight: 500;
  color: rgb(var(--purple-6));
}

.panel-header .ds-sync-btn:hover {
  color: rgb(var(--purple-6));
  background-color: rgb(var(--purple-1));
}

.right-panel {
  flex: 1;
  background: var(--color-bg-2);
  border-radius: 4px;
  border: 1px solid var(--color-border);
  overflow: auto;
}

.empty-panel {
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
}
</style>