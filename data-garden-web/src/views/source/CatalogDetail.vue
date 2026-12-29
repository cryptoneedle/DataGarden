<template>
  <div class="catalog-detail">
    <div class="detail-header">
      <div class="detail-title">
        <h3>{{ displayCatalogName }}</h3>
        <a-tag v-if="isDsCatalog" color="purple">DS待配置</a-tag>
      </div>
      <a-space>
        <a-button v-if="isDsCatalog" type="primary" @click="handleConfigure">
          <icon-settings/>
          配置数据源
        </a-button>
        <a-button v-else type="primary" @click="$emit('sync')">
          <icon-sync/>
          同步元数据
        </a-button>
      </a-space>
    </div>

    <a-descriptions :column="3" bordered>
      <a-descriptions-item label="目录名称">{{ displayCatalogName }}</a-descriptions-item>
      <a-descriptions-item label="来源类型">
        <a-tag :color="isDsCatalog ? 'purple' : 'green'">{{ isDsCatalog ? 'DS解析' : '手动配置' }}</a-tag>
      </a-descriptions-item>
      <a-descriptions-item label="数据库类型">
        <a-tag color="arcoblue">{{ catalogInfo?.databaseType || '-' }}</a-tag>
      </a-descriptions-item>
      <a-descriptions-item label="主机地址">{{ catalogInfo?.host || '-' }}</a-descriptions-item>
      <a-descriptions-item label="端口">{{ catalogInfo?.port || '-' }}</a-descriptions-item>
      <a-descriptions-item label="连接方式">{{ catalogInfo?.connectType || '-' }}</a-descriptions-item>
      <a-descriptions-item label="路径">{{ catalogInfo?.route || '-' }}</a-descriptions-item>
      <a-descriptions-item label="用户名">{{ catalogInfo?.username || '-' }}</a-descriptions-item>
      <a-descriptions-item label="版本">{{ catalogInfo?.version || '-' }}</a-descriptions-item>
      <a-descriptions-item label="Doris目录">{{ catalogInfo?.dorisCatalog || '-' }}</a-descriptions-item>
      <a-descriptions-item label="系统编码">{{ catalogInfo?.systemCode || '-' }}</a-descriptions-item>
      <a-descriptions-item label="采集频率">{{ catalogInfo?.collectFrequency || '-' }}</a-descriptions-item>
      <a-descriptions-item label="时间点">{{ catalogInfo?.collectTimePoint ?? '-' }}</a-descriptions-item>
      <a-descriptions-item label="服务器连接">
        <a-badge :status="catalogInfo?.serverConnected ? 'success' : 'error'" :text="catalogInfo?.serverConnected ? '已连接' : '未连接'"/>
      </a-descriptions-item>
      <a-descriptions-item label="JDBC连接">
        <a-badge :status="catalogInfo?.jdbcConnected ? 'success' : 'error'" :text="catalogInfo?.jdbcConnected ? '已连接' : '未连接'"/>
      </a-descriptions-item>
      <a-descriptions-item label="Doris连接">
        <a-badge :status="catalogInfo?.dorisConnected ? 'success' : 'error'" :text="catalogInfo?.dorisConnected ? '已连接' : '未连接'"/>
      </a-descriptions-item>
      <a-descriptions-item label="状态">
        <a-tag v-if="isDsCatalog" color="orange">需配置后开启</a-tag>
        <a-switch
            v-else
            :model-value="catalogInfo?.enabled"
            size="small"
            @change="(val: string | number | boolean) => handleToggleCatalogEnabled(!!val)"
        />
      </a-descriptions-item>
    </a-descriptions>

    <div class="section">
      <h4>数据库列表</h4>
      <a-table
          :data="sourceStore.databaseList"
          :loading="sourceStore.listLoading"
          :pagination="false"
          :bordered="{ cell: true }"
          :scroll="{ x: 1400 }"
      >
        <template #columns>
          <a-table-column title="数据库名称" :width="160" fixed="left">
            <template #cell="{ record }">
              {{ record.id?.databaseName }}
            </template>
          </a-table-column>
          <a-table-column title="系统编码" data-index="systemCode" :width="100"/>
          <a-table-column title="采集频率" data-index="collectFrequency" :width="100"/>
          <a-table-column title="时间点" data-index="collectTimePoint" :width="80"/>
          <a-table-column title="总数" data-index="totalNum" :width="80"/>
          <a-table-column title="表数量" data-index="tableNum" :width="80"/>
          <a-table-column title="视图数" data-index="viewNum" :width="80"/>
          <a-table-column title="物化视图" data-index="materializedViewNum" :width="90"/>
          <a-table-column title="统计时间" data-index="statisticDt" :width="160"/>
          <a-table-column title="操作" :width="120" fixed="right">
            <template #cell="{ record }">
              <a-space>
                <a-button type="text" size="small" @click="handleSyncDatabase(record.id?.databaseName)">
                  同步
                </a-button>
                <a-switch
                    :model-value="record.enabled"
                    size="small"
                    :disabled="isDsCatalog"
                    @change="(val: string | number | boolean) => handleToggleEnabled(record, !!val)"
                />
              </a-space>
            </template>
          </a-table-column>
        </template>
      </a-table>
    </div>

    <div v-if="dsInfo && dsInfo.tables.length > 0" class="section">
      <div class="section-header">
        <h4>DS关联表</h4>
        <a-space>
          <span class="section-hint">共 {{ dsInfo.tables.length }} 条关联记录</span>
          <a-button v-if="!isDsCatalog" type="outline" size="small" @click="handleEnableDsDatabasesTables">
            开启已存在数据库/表
          </a-button>
          <a-button
              v-if="!isDsCatalog"
              type="outline"
              size="small"
              :loading="transTableNameAligning"
              :disabled="transTableNameMismatchCount === 0"
              @click="handleAlignTransTableNames"
          >
            <icon-check-circle/>
            一键对齐转换表名
          </a-button>
        </a-space>
      </div>
      <a-table
          :data="dsInfo.tables"
          :pagination="false"
          :bordered="{ cell: true }"
          :scroll="{ x: 1550 }"
          size="small"
      >
        <template #columns>
          <a-table-column title="项目" :width="160" ellipsis tooltip>
            <template #cell="{ record }">
              <span>{{ record.projectName || record.projectCode || '-' }}</span>
            </template>
          </a-table-column>
          <a-table-column title="工作流" :width="180" ellipsis tooltip>
            <template #cell="{ record }">
              <span>{{ record.workflowName || record.workflowCode || '-' }}</span>
            </template>
          </a-table-column>
          <a-table-column title="任务" :width="220" ellipsis tooltip>
            <template #cell="{ record }">
              <span>{{ record.taskName || record.taskCode || '-' }}</span>
            </template>
          </a-table-column>
          <a-table-column title="源数据库" data-index="databaseName" :width="140" ellipsis tooltip/>
          <a-table-column title="源表" data-index="tableName" :width="200" ellipsis tooltip/>
          <a-table-column title="转换表名" :width="200" ellipsis>
            <template #cell="{ record }">
              <a-tooltip v-if="isTransTableMismatch(record)" content="转换表名与Doris表名不一致">
                <span class="trans-table-mismatch">{{ record.transTableName }}</span>
              </a-tooltip>
              <span v-else>{{ record.transTableName || '-' }}</span>
            </template>
          </a-table-column>
          <a-table-column title="Doris表" data-index="dorisTable" :width="240" ellipsis tooltip>
            <template #cell="{ record }">
              <a-tag v-if="record.dorisTable" color="green">{{ record.dorisTable }}</a-tag>
              <span v-else>-</span>
            </template>
          </a-table-column>
          <a-table-column title="状态" :width="110">
            <template #cell="{ record }">
              <a-tooltip v-if="!record.exists" content="source_table 中不存在，请先同步元数据">
                <a-tag color="gray">未同步</a-tag>
              </a-tooltip>
              <a-tag v-else :color="record.enabled ? 'green' : 'orange'">
                {{ record.enabled ? '已开启' : '未开启' }}
              </a-tag>
            </template>
          </a-table-column>
          <a-table-column title="操作" :width="90" fixed="right">
            <template #cell="{ record }">
              <a-button type="text" size="small" :disabled="!record.exists" @click="openTransTableNameModal(record)">
                <icon-edit/>
                修改
              </a-button>
            </template>
          </a-table-column>
        </template>
      </a-table>
    </div>

    <a-modal
        v-model:visible="transTableNameModalVisible"
        title="修改转换表名"
        :ok-loading="transTableNameSaving"
        @ok="handleSaveTransTableName"
        @cancel="transTableNameModalVisible = false"
    >
      <a-form layout="vertical">
        <a-form-item label="转换表名" required>
          <a-input v-model="transTableNameInput" placeholder="请输入转换表名"/>
        </a-form-item>
        <a-alert type="warning">
          保存后将锁定转换表名，后续元数据转换不会自动覆盖。
        </a-alert>
      </a-form>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import {computed, onMounted, ref, watch} from 'vue'
import {useRouter} from 'vue-router'
import {Message} from '@arco-design/web-vue'
import {IconCheckCircle, IconEdit, IconSettings} from '@arco-design/web-vue/es/icon'
import {useSourceStore} from '@/stores/source'
import {
  alignDsTransTableNames,
  enableDsCatalogDatabasesTables,
  getCatalog,
  getDsCatalog,
  toggleCatalogEnabled,
  updateTableTransTableName
} from '@/api/source'
import type {
  SourceCatalog,
  SourceCatalogDs,
  SourceCatalogDsTable,
  SourceCatalogDsTransTableName,
  SourceDatabase
} from '@/types/source'

const props = withDefaults(defineProps<{
  catalogName: string
  nodeType?: 'CATALOG' | 'DS_CATALOG'
}>(), {
  nodeType: 'CATALOG',
})

defineEmits<{
  (e: 'sync'): void
}>()

const router = useRouter()
const sourceStore = useSourceStore()
const catalogInfo = ref<SourceCatalog | null>(null)
const dsInfo = ref<SourceCatalogDs | null>(null)
const transTableNameModalVisible = ref(false)
const transTableNameInput = ref('')
const transTableNameSaving = ref(false)
const transTableNameAligning = ref(false)
const editingDsTable = ref<SourceCatalogDsTable | null>(null)

const isDsCatalog = computed(() => props.nodeType === 'DS_CATALOG')
const displayCatalogName = computed(() => catalogInfo.value?.id?.catalogName || catalogInfo.value?.catalogName || props.catalogName)
const transTableNameMismatchCount = computed(() => dsInfo.value?.tables.filter(needsTransTableNameAlign).length ?? 0)

onMounted(() => {
  loadData()
})

watch(() => props.catalogName, () => {
  loadData()
})

async function loadData() {
  if (props.catalogName) {
    await Promise.all([
      fetchCatalogInfo(),
      fetchDsInfo(),
      sourceStore.fetchDatabases(props.catalogName),
    ])
  }
}

defineExpose({
  refresh: loadData,
})

async function fetchCatalogInfo() {
  try {
    const data = await getCatalog(props.catalogName) as unknown as SourceCatalog
    catalogInfo.value = data
  } catch (error) {
    console.error('获取目录信息失败:', error)
  }
}

async function fetchDsInfo() {
  try {
    dsInfo.value = await getDsCatalog(props.catalogName) as unknown as SourceCatalogDs
  } catch (error) {
    console.error('获取DS数据源信息失败:', error)
    dsInfo.value = null
  }
}

async function handleSyncDatabase(databaseName: string) {
  try {
    await sourceStore.syncDatabase(props.catalogName, databaseName)
    Message.success('同步成功')
  } catch (error) {
    console.error('同步失败:', error)
  }
}

async function handleToggleEnabled(record: SourceDatabase, enabled: boolean) {
  try {
    await sourceStore.toggleDatabaseEnabled(props.catalogName, record.id.databaseName, enabled)
    Message.success(enabled ? '已启用' : '已禁用')
  } catch (error) {
    console.error('操作失败:', error)
  }
}

async function handleToggleCatalogEnabled(enabled: boolean) {
  if (isDsCatalog.value) {
    Message.warning('DS数据源请先完成配置')
    return
  }
  try {
    await toggleCatalogEnabled(props.catalogName, enabled)
    await fetchCatalogInfo()
    Message.success(enabled ? '已启用' : '已禁用')
  } catch (error) {
    console.error('操作失败:', error)
  }
}

function handleConfigure() {
  router.push(`/source/catalog/${props.catalogName}/edit`)
}

function isTransTableMismatch(record: SourceCatalogDsTable): boolean {
  return !!record.transTableName
      && !!record.dorisTable
      && record.transTableName !== record.dorisTable
}

function needsTransTableNameAlign(record: SourceCatalogDsTable): boolean {
  return record.exists
      && !!record.dorisTable
      && record.transTableName !== record.dorisTable
}

function openTransTableNameModal(record: SourceCatalogDsTable) {
  editingDsTable.value = record
  transTableNameInput.value = record.transTableName || ''
  transTableNameModalVisible.value = true
}

async function handleSaveTransTableName() {
  if (!editingDsTable.value) {
    return
  }
  const transTableName = transTableNameInput.value.trim()
  if (!transTableName) {
    Message.warning('转换表名不能为空')
    return
  }
  transTableNameSaving.value = true
  try {
    await updateTableTransTableName(props.catalogName,
                                    editingDsTable.value.databaseName,
                                    editingDsTable.value.tableName,
                                    transTableName)
    editingDsTable.value.transTableName = transTableName
    transTableNameModalVisible.value = false
    Message.success('转换表名修改成功，已锁定')
  } catch (error) {
    console.error('修改转换表名失败:', error)
  } finally {
    transTableNameSaving.value = false
  }
}

async function handleAlignTransTableNames() {
  if (transTableNameMismatchCount.value === 0) {
    Message.info('没有需要对齐的转换表名')
    return
  }
  transTableNameAligning.value = true
  try {
    const result = await alignDsTransTableNames(props.catalogName) as unknown as SourceCatalogDsTransTableName
    if (result.aligned > 0) {
      Message.success(`已对齐 ${result.aligned} 张表的转换表名`)
    } else {
      Message.info('没有需要对齐的转换表名')
    }
    if (result.missingTables.length > 0) {
      Message.warning(`存在未同步的表：${result.missingTables.join(', ')}`)
    }
    if (result.conflictTables.length > 0) {
      Message.warning(`同一源表对应多个Doris表，已跳过：${result.conflictTables.join(', ')}`)
    }
    await fetchDsInfo()
  } catch (error) {
    console.error('对齐转换表名失败:', error)
  } finally {
    transTableNameAligning.value = false
  }
}

async function handleEnableDsDatabasesTables() {
  try {
    const result = await enableDsCatalogDatabasesTables(props.catalogName) as unknown as {
      databaseTotal: number
      databaseEnabled: number
      tableTotal: number
      tableEnabled: number
      missingDatabases: string[]
      missingTables: string[]
    }
    Message.success(`已开启数据库 ${result.databaseEnabled}/${result.databaseTotal}，表 ${result.tableEnabled}/${result.tableTotal}`)
    if (result.missingDatabases.length > 0 || result.missingTables.length > 0) {
      Message.warning(`存在未同步的库/表：${[...result.missingDatabases, ...result.missingTables].join(', ')}`)
    }
    await loadData()
  } catch (error) {
    console.error('开启失败:', error)
  }
}
</script>

<style scoped>
.catalog-detail {
  padding: 20px;
}

.detail-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.detail-title {
  display: flex;
  align-items: center;
  gap: 12px;
}

.detail-header h3 {
  margin: 0;
  font-size: 18px;
}

.section {
  margin-top: 24px;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.section h4 {
  margin: 0 0 12px;
  font-size: 14px;
  font-weight: 600;
}

.section-header h4 {
  margin-bottom: 0;
}

.section-hint {
  color: var(--color-text-3);
  font-size: 12px;
}

.trans-table-mismatch {
  color: rgb(var(--red-6));
  font-weight: 600;
  background: rgb(var(--red-1));
  padding: 0 4px;
  border-radius: 2px;
}
</style>