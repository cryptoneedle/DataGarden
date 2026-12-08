<template>
  <div class="catalog-detail">
    <div class="detail-header">
      <h3>{{ catalogName }}</h3>
      <a-space>
        <a-button type="primary" @click="$emit('sync')">
          <icon-sync/>
          同步元数据
        </a-button>
      </a-space>
    </div>

    <a-descriptions :column="3" bordered>
      <a-descriptions-item label="目录名称">{{ catalogInfo?.catalogName || catalogName }}</a-descriptions-item>
      <a-descriptions-item label="数据库类型">
        <a-tag color="arcoblue">{{ catalogInfo?.databaseType || '-' }}</a-tag>
      </a-descriptions-item>
      <a-descriptions-item label="Doris目录">{{ catalogInfo?.dorisCatalog || '-' }}</a-descriptions-item>
      <a-descriptions-item label="系统编码">{{ catalogInfo?.systemCode || '-' }}</a-descriptions-item>
      <a-descriptions-item label="采集频率">
        <a-select
            :model-value="catalogInfo?.collectFrequency"
            size="small"
            style="width: 120px"
            @change="(val: string | number | boolean | Record<string, unknown> | (string | number | boolean | Record<string, unknown>)[]) => handleUpdateCollectFrequency(String(val))"
        >
          <a-option value="MINUTE">每分钟</a-option>
          <a-option value="HOUR">每小时</a-option>
          <a-option value="DAY">每天</a-option>
        </a-select>
      </a-descriptions-item>
      <a-descriptions-item label="时间点">
        <a-input-number
            :model-value="catalogInfo?.collectTimePoint"
            size="small"
            style="width: 80px"
            :min="0"
            :max="59"
            @change="(val: number | undefined) => handleUpdateCollectTimePoint(val ?? 0)"
        />
      </a-descriptions-item>
      <a-descriptions-item label="主机地址">{{ catalogInfo?.host || '-' }}</a-descriptions-item>
      <a-descriptions-item label="端口">{{ catalogInfo?.port || '-' }}</a-descriptions-item>
      <a-descriptions-item label="版本">{{ catalogInfo?.version || '-' }}</a-descriptions-item>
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
        <a-switch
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
                    @change="(val: string | number | boolean) => handleToggleEnabled(record, !!val)"
                />
              </a-space>
            </template>
          </a-table-column>
        </template>
      </a-table>
    </div>
  </div>
</template>

<script setup lang="ts">
import {onMounted, ref, watch} from 'vue'
import {Message} from '@arco-design/web-vue'
import {IconSync} from '@arco-design/web-vue/es/icon'
import {useSourceStore} from '@/stores/source'
import {getCatalog, toggleCatalogEnabled} from '@/api/source'
import type {SourceCatalog, SourceDatabase} from '@/types/source'

const props = defineProps<{
  catalogName: string
}>()

defineEmits<{
  (e: 'sync'): void
}>()

const sourceStore = useSourceStore()
const catalogInfo = ref<SourceCatalog | null>(null)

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
      sourceStore.fetchDatabases(props.catalogName),
    ])
  }
}

async function fetchCatalogInfo() {
  try {
    const data = await getCatalog(props.catalogName) as unknown as SourceCatalog
    catalogInfo.value = data
  } catch (error) {
    console.error('获取目录信息失败:', error)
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
  try {
    await toggleCatalogEnabled(props.catalogName, enabled)
    await fetchCatalogInfo()
    Message.success(enabled ? '已启用' : '已禁用')
  } catch (error) {
    console.error('操作失败:', error)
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

.detail-header h3 {
  margin: 0;
  font-size: 18px;
}

.section {
  margin-top: 24px;
}

.section h4 {
  margin-bottom: 12px;
  font-size: 14px;
  font-weight: 600;
}
</style>