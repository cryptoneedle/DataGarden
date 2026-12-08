<template>
  <div class="doris-page">
    <a-card title="Doris管理">
      <template #extra>
        <a-button type="primary" :loading="dorisStore.loading" @click="syncAllCatalog">
          <icon-sync/>
          同步全部Catalog
        </a-button>
      </template>

      <a-tabs v-model:active-key="activeTab">
        <!-- Catalog列表 -->
        <a-tab-pane key="catalog" title="Catalog">
          <a-table
              :data="dorisStore.catalogList"
              :loading="dorisStore.loading"
              :pagination="false"
              :bordered="{ cell: true }"
          >
            <template #columns>
              <a-table-column title="Catalog名称" data-index="catalogName"/>
              <a-table-column title="类型" data-index="catalogType" :width="120">
                <template #cell="{ record }">
                  <a-tag>{{ record.catalogType }}</a-tag>
                </template>
              </a-table-column>
              <a-table-column title="说明" data-index="comment" ellipsis/>
              <a-table-column title="数据源目录" data-index="sourceCatalogName" :width="150"/>
              <a-table-column title="创建时间" data-index="createDt" :width="180"/>
            </template>
          </a-table>
        </a-tab-pane>

        <!-- Database列表 -->
        <a-tab-pane key="database" title="Database">
          <div class="tab-toolbar">
            <a-input-search
                v-model="databaseSearch"
                placeholder="搜索数据库名称"
                style="width: 240px"
                allow-clear
            />
          </div>
          <a-table
              :data="filteredDatabases"
              :loading="dorisStore.loading"
              :pagination="{ pageSize: 10 }"
              :bordered="{ cell: true }"
          >
            <template #columns>
              <a-table-column title="数据库名称" data-index="databaseName"/>
              <a-table-column title="表数量" data-index="tableNum" :width="100"/>
              <a-table-column title="数据源表数量" data-index="sourceTableNum" :width="120"/>
              <a-table-column title="主键模型" data-index="uniqueNum" :width="100"/>
              <a-table-column title="明细模型" data-index="duplicateNum" :width="100"/>
              <a-table-column title="聚合模型" data-index="aggregateNum" :width="100"/>
              <a-table-column title="操作" :width="100">
                <template #cell="{ record }">
                  <a-button type="text" size="small" @click="handleSyncDatabase(record.databaseName)">
                    <icon-sync/>
                    同步
                  </a-button>
                </template>
              </a-table-column>
            </template>
          </a-table>
        </a-tab-pane>

        <!-- Table列表 -->
        <a-tab-pane key="table" title="Table">
          <div class="tab-toolbar">
            <a-space>
              <a-select v-model="selectedDatabase" placeholder="选择数据库" style="width: 200px" allow-clear>
                <a-option v-for="db in dorisStore.databaseList" :key="db.databaseName" :value="db.databaseName">
                  {{ db.databaseName }}
                </a-option>
              </a-select>
              <a-input-search
                  v-model="tableSearch"
                  placeholder="搜索表名"
                  style="width: 200px"
                  allow-clear
              />
            </a-space>
          </div>
          <a-table
              :data="filteredTables"
              :loading="dorisStore.loading"
              :pagination="{ pageSize: 10 }"
              :bordered="{ cell: true }"
          >
            <template #columns>
              <a-table-column title="数据库" data-index="databaseName" :width="150"/>
              <a-table-column title="表名" data-index="tableName"/>
              <a-table-column title="说明" data-index="comment" ellipsis/>
              <a-table-column title="模型类型" data-index="tableModelType" :width="100">
                <template #cell="{ record }">
                  <a-tag :color="getModelTypeColor(record.tableModelType)">
                    {{ getModelTypeLabel(record.tableModelType) }}
                  </a-tag>
                </template>
              </a-table-column>
              <a-table-column title="数据量" data-index="rowNum" :width="100"/>
              <a-table-column title="存储空间" data-index="storageSpaceFormat" :width="100"/>
              <a-table-column title="操作" :width="140">
                <template #cell="{ record }">
                  <a-space>
                    <a-button type="text" size="small" @click="handleSyncTable(record)">
                      <icon-sync/>
                      同步
                    </a-button>
                    <a-button type="text" size="small" @click="handleViewScript(record)">
                      <icon-code/>
                      SQL
                    </a-button>
                  </a-space>
                </template>
              </a-table-column>
            </template>
          </a-table>
        </a-tab-pane>
      </a-tabs>
    </a-card>

    <!-- SQL预览弹窗 -->
    <a-modal
        v-model:visible="sqlModalVisible"
        title="建表语句"
        :width="800"
        :footer="false"
    >
      <div class="sql-preview">
        <div class="sql-actions">
          <a-button type="primary" size="small" @click="copySQL">
            <icon-copy/>
            复制
          </a-button>
        </div>
        <pre class="sql-code"><code>{{ currentSQL }}</code></pre>
      </div>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import {computed, ref} from 'vue'
import {Message} from '@arco-design/web-vue'
import {IconCode, IconCopy, IconSync} from '@arco-design/web-vue/es/icon'
import {useDorisStore} from '@/stores/doris'
import type {DorisTable} from '@/types/doris'

const dorisStore = useDorisStore()

const activeTab = ref('catalog')
const databaseSearch = ref('')
const tableSearch = ref('')
const selectedDatabase = ref('')
const sqlModalVisible = ref(false)
const currentSQL = ref('')

// 过滤数据库
const filteredDatabases = computed(() => {
  if (!databaseSearch.value) {
    return dorisStore.databaseList
  }
  return dorisStore.databaseList.filter(db =>
      db.databaseName.toLowerCase().includes(databaseSearch.value.toLowerCase())
  )
})

// 过滤表
const filteredTables = computed(() => {
  let tables = dorisStore.tableList
  if (selectedDatabase.value) {
    tables = tables.filter(t => t.databaseName === selectedDatabase.value)
  }
  if (tableSearch.value) {
    tables = tables.filter(t =>
        t.tableName.toLowerCase().includes(tableSearch.value.toLowerCase())
    )
  }
  return tables
})

// 获取模型类型颜色
function getModelTypeColor(type: string): string {
  switch (type) {
    case 'UNIQUE_KEY':
      return 'green'
    case 'DUPLICATE_KEY':
      return 'blue'
    case 'AGGREGATE_KEY':
      return 'orange'
    default:
      return 'default'
  }
}

// 获取模型类型标签
function getModelTypeLabel(type: string): string {
  switch (type) {
    case 'UNIQUE_KEY':
      return '主键'
    case 'DUPLICATE_KEY':
      return '明细'
    case 'AGGREGATE_KEY':
      return '聚合'
    default:
      return type
  }
}

// 同步全部Catalog
async function syncAllCatalog() {
  try {
    await dorisStore.syncCatalog()
    Message.success('同步成功')
  } catch (error) {
    console.error('同步失败:', error)
  }
}

// 同步数据库
async function handleSyncDatabase(databaseName: string) {
  try {
    await dorisStore.syncDatabase(databaseName)
    Message.success('同步成功')
  } catch (error) {
    console.error('同步失败:', error)
  }
}

// 同步表
async function handleSyncTable(table: DorisTable) {
  try {
    await dorisStore.syncTable(table.databaseName, table.tableName)
    Message.success('同步成功')
  } catch (error) {
    console.error('同步失败:', error)
  }
}

// 查看建表语句
function handleViewScript(table: DorisTable) {
  currentSQL.value = table.createTableScript || '-- 无建表语句'
  sqlModalVisible.value = true
}

// 复制SQL
function copySQL() {
  navigator.clipboard.writeText(currentSQL.value)
  Message.success('已复制到剪贴板')
}
</script>

<style scoped>
.doris-page {
  height: calc(100vh - 72px);
}

.tab-toolbar {
  margin-bottom: 16px;
}

.sql-preview {
  background: var(--color-fill-2);
  border-radius: 4px;
  padding: 16px;
}

.sql-actions {
  margin-bottom: 12px;
  text-align: right;
}

.sql-code {
  margin: 0;
  padding: 12px;
  background: var(--color-bg-2);
  border-radius: 4px;
  overflow: auto;
  max-height: 400px;
  font-family: 'Monaco', 'Menlo', 'Ubuntu Mono', monospace;
  font-size: 13px;
  line-height: 1.5;
}
</style>