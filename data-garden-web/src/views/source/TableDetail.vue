<template>
  <div class="table-detail">
    <div class="detail-header">
      <h3>{{ tableName }}</h3>
      <a-space>
        <a-button @click="handleGenerateSQL">
          <icon-code/>
          生成建表SQL
        </a-button>
        <a-button @click="handleGenerateSeatunnel">
          <icon-code/>
          Seatunnel脚本
        </a-button>
        <a-button @click="handleGenerateSeatunnelTask">
          <icon-code/>
          DS任务
        </a-button>
        <a-button type="primary" @click="$emit('sync')">
          <icon-sync/>
          同步元数据
        </a-button>
      </a-space>
    </div>

    <a-descriptions :column="3" bordered>
      <a-descriptions-item label="表名">{{ tableInfo?.id?.tableName || tableName }}</a-descriptions-item>
      <a-descriptions-item label="所属数据库">{{ databaseName }}</a-descriptions-item>
      <a-descriptions-item label="所属目录">{{ catalogName }}</a-descriptions-item>
      <a-descriptions-item label="表类型">{{ tableInfo?.tableType || '-' }}</a-descriptions-item>
      <a-descriptions-item label="说明">{{ tableInfo?.comment || '-' }}</a-descriptions-item>
      <a-descriptions-item label="Doris目录">{{ tableInfo?.dorisCatalog || '-' }}</a-descriptions-item>
      <a-descriptions-item label="系统编码">
        <a-input
            v-model="systemCodeModel"
            size="small"
            placeholder="请输入系统编码"
            style="width: 150px"
            @blur="handleSystemCodeBlur"
            @press-enter="handleSystemCodeBlur"
        />
      </a-descriptions-item>
      <a-descriptions-item label="采集频率">
        <a-select
            v-model="collectFrequencyModel"
            size="small"
            style="width: 130px"
            @change="(val: string) => handleCollectFrequencyChange(val)"
        >
          <a-option value="ONCE">一次性</a-option>
          <a-option value="MINUTE">每分钟</a-option>
          <a-option value="HOUR">每小时</a-option>
          <a-option value="DAY">每天</a-option>
          <a-option value="WEEK">每周</a-option>
          <a-option value="MONTH">每月</a-option>
        </a-select>
      </a-descriptions-item>
      <a-descriptions-item label="时间点">
        <a-input-number
            v-model="collectTimePointModel"
            size="small"
            :min="0"
            style="width: 110px"
            @blur="handleCollectTimePointBlur"
            @press-enter="handleCollectTimePointBlur"
        />
      </a-descriptions-item>
      <a-descriptions-item label="转换表名">
        <a-space>
          <span>{{ tableInfo?.transTableName || '-' }}</span>
          <a-tag v-if="tableInfo?.transTableLocked" size="small" color="gray">已锁定</a-tag>
          <a-button type="text" size="mini" @click="openTransTableNameModal">
            <icon-edit/>
            修改
          </a-button>
        </a-space>
      </a-descriptions-item>
      <a-descriptions-item label="转换说明">{{ tableInfo?.transComment || '-' }}</a-descriptions-item>
      <a-descriptions-item label="分桶数">{{ tableInfo?.transBucketNum || '-' }}</a-descriptions-item>
      <a-descriptions-item label="字段数">{{ tableInfo?.columnNum ?? sourceStore.columnList.length }}</a-descriptions-item>
      <a-descriptions-item label="数据量">{{ tableInfo?.rowNum ?? '-' }}</a-descriptions-item>
      <a-descriptions-item label="预估空间">{{ tableInfo?.storageSpaceFormat || '-' }}</a-descriptions-item>
      <a-descriptions-item label="统计时间">{{ tableInfo?.statisticDt || '-' }}</a-descriptions-item>
      <a-descriptions-item label="维度数">{{ sourceStore.dimensionList.length }}</a-descriptions-item>
      <a-descriptions-item label="状态">
        <a-switch
            :model-value="tableInfo?.enabled"
            size="small"
            @change="(val: string | number | boolean) => handleToggleTableEnabled(!!val)"
        />
      </a-descriptions-item>
    </a-descriptions>

    <a-tabs default-active-key="columns">
      <a-tab-pane key="columns" title="字段列表">
        <a-table
            :data="sourceStore.columnList"
            :loading="sourceStore.listLoading"
            :pagination="false"
            :bordered="{ cell: true }"
            :scroll="{ x: 1900 }"
            size="small"
        >
          <template #columns>
            <a-table-column title="字段名" :width="160" fixed="left">
              <template #cell="{ record }">
                {{ record.id?.columnName }}
              </template>
            </a-table-column>
            <a-table-column title="转换字段" data-index="transColumnName" :width="160"/>
            <a-table-column title="说明" data-index="comment" :width="180" ellipsis/>
            <a-table-column title="转换说明" data-index="transComment" :width="180" ellipsis/>
            <a-table-column title="数据类型" data-index="dataType" :width="120"/>
            <a-table-column title="长度" data-index="length" :width="80"/>
            <a-table-column title="精度" data-index="precision" :width="80"/>
            <a-table-column title="标度" data-index="scale" :width="80"/>
            <a-table-column title="转换类型" data-index="transDataTypeFormat" :width="140"/>
            <a-table-column title="基数" data-index="distinctNum" :width="100"/>
            <a-table-column title="密度" :width="100">
              <template #cell="{ record }">
                {{ record.density ? Number(record.density).toFixed(4) : '-' }}
              </template>
            </a-table-column>
            <a-table-column title="最小值" data-index="minValue" :width="120" ellipsis/>
            <a-table-column title="最大值" data-index="maxValue" :width="120" ellipsis/>
            <a-table-column title="增量" :width="80" fixed="right">
              <template #cell="{ record }">
                <a-switch
                    :model-value="record.incremented"
                    size="small"
                    :before-change="(newVal: string | number | boolean) => handleToggleIncremented(record, !!newVal)"
                />
              </template>
            </a-table-column>
          </template>
        </a-table>
      </a-tab-pane>

      <a-tab-pane key="dimensions" title="维度管理">
        <div class="dimension-header">
          <a-button type="primary" size="small" @click="showAddDimension = true">
            <icon-plus/>
            添加维度
          </a-button>
        </div>
        <div class="dimension-groups">
          <div v-for="group in groupedDimensions" :key="group.key" class="dimension-group">
            <div class="dimension-group-header">
              <div class="dimension-group-info">
                <span class="dimension-type">{{ getDimensionTypeLabel(group.dimensionType) }}</span>
                <span class="dimension-name">{{ group.dimensionName }}</span>
              </div>
              <a-switch
                  :model-value="group.enabled"
                  size="small"
                  @change="(val: string | number | boolean) => handleToggleDimensionGroupEnabled(group, !!val)"
              />
            </div>
            <a-table
                :data="group.columns"
                :pagination="false"
                :bordered="{ cell: true }"
                :show-header="false"
                size="small"
            >
              <template #columns>
                <a-table-column title="关联字段" data-index="columnName" :width="300"/>
                <a-table-column title="转换说明" data-index="transComment"/>
              </template>
            </a-table>
          </div>
          <a-empty v-if="groupedDimensions.length === 0" description="暂无维度"/>
        </div>
      </a-tab-pane>
    </a-tabs>

    <!-- SQL预览弹窗 -->
    <a-modal
        v-model:visible="sqlModalVisible"
        title="Doris建表语句"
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

    <!-- Seatunnel脚本弹窗 -->
    <a-modal
        v-model:visible="seatunnelModalVisible"
        title="Seatunnel脚本"
        :width="800"
        :footer="false"
    >
      <div class="sql-preview">
        <div class="sql-actions">
          <a-button type="primary" size="small" @click="copySeatunnel">
            <icon-copy/>
            复制
          </a-button>
        </div>
        <pre class="sql-code"><code>{{ currentSeatunnel }}</code></pre>
      </div>
    </a-modal>

    <!-- 添加维度弹窗 -->
    <a-modal
        v-model:visible="showAddDimension"
        title="添加维度"
        @ok="handleAddDimension"
        @cancel="showAddDimension = false"
    >
      <a-form layout="vertical">
        <a-form-item label="关联字段" required>
          <a-select
              v-model="dimensionColumnNames"
              multiple
              placeholder="请选择关联字段"
              allow-search
              :max-tag-count="3"
          >
            <a-option
                v-for="col in sourceStore.columnList"
                :key="col.id?.columnName"
                :value="col.id?.columnName"
            >
              {{ col.id?.columnName }}
              <span v-if="col.comment" style="color: var(--color-text-3); margin-left: 8px;">{{ col.comment }}</span>
            </a-option>
          </a-select>
        </a-form-item>
      </a-form>
    </a-modal>

    <!-- 增量时间类型选择弹窗 -->
    <a-modal
        v-model:visible="timeTypeModalVisible"
        title="选择时间类型"
        @ok="handleConfirmTimeType"
        @cancel="handleCancelTimeType"
    >
      <a-form layout="vertical">
        <a-form-item label="时间类型" required>
          <a-select v-model="selectedTimeType" placeholder="请选择时间类型">
            <a-option value="YYYYMMDD">YYYYMMDD</a-option>
            <a-option value="YYYY_MM_DD">YYYY_MM_DD</a-option>
            <a-option value="YYYYMMDDHHMMSS">YYYYMMDDHHMMSS</a-option>
            <a-option value="YYYY_MM_DD_HH_MM_SS">YYYY_MM_DD_HH_MM_SS</a-option>
          </a-select>
        </a-form-item>
      </a-form>
    </a-modal>

    <!-- 修改转换表名弹窗 -->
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
import {Message} from '@arco-design/web-vue'
import {IconCode, IconCopy, IconEdit, IconPlus, IconSync} from '@arco-design/web-vue/es/icon'
import {useSourceStore} from '@/stores/source'
import {
  addDimension,
  generateDorisTableScript,
  generateSeatunnelScript,
  generateSeatunnelTask,
  getTable,
  toggleColumnIncremented,
  toggleDimensionEnabled,
  toggleTableEnabled,
  updateTableCollectFrequency,
  updateTableCollectTimePoint,
  updateTableSystemCode,
  updateTableTransTableName
} from '@/api/source'
import type {SourceTable} from '@/types/source'

const props = defineProps<{
  catalogName: string
  databaseName: string
  tableName: string
}>()

defineEmits<{
  (e: 'sync'): void
}>()

const sourceStore = useSourceStore()

const tableInfo = ref<SourceTable | null>(null)
const sqlModalVisible = ref(false)
const currentSQL = ref('')
const seatunnelModalVisible = ref(false)
const currentSeatunnel = ref('')
const showAddDimension = ref(false)
const dimensionColumnNames = ref<string[]>([])
const transTableNameModalVisible = ref(false)
const transTableNameInput = ref('')
const transTableNameSaving = ref(false)
const savedCollectConfig = ref({
  systemCode: '',
  collectFrequency: 'HOUR',
  collectTimePoint: 0,
})

const systemCodeModel = computed({
  get: () => tableInfo.value?.systemCode || '',
  set: (value: string) => {
    if (tableInfo.value) {
      tableInfo.value.systemCode = value
    }
  },
})

const collectFrequencyModel = computed({
  get: () => tableInfo.value?.collectFrequency || 'HOUR',
  set: (value: string) => {
    if (tableInfo.value) {
      tableInfo.value.collectFrequency = value
    }
  },
})

const collectTimePointModel = computed<number | undefined>({
  get: () => tableInfo.value?.collectTimePoint,
  set: (value: number | undefined) => {
    if (tableInfo.value) {
      tableInfo.value.collectTimePoint = value ?? 0
    }
  },
})

// 增量时间类型选择
const timeTypeModalVisible = ref(false)
const selectedTimeType = ref('')
const pendingIncrementedRecord = ref<{ id?: { columnName?: string }; incremented?: boolean } | null>(null)
let timeTypeResolve: ((value: boolean) => void) | null = null

// 维度分组数据
interface DimensionGroup {
  key: string
  dimensionType: string
  dimensionName: string
  enabled: boolean
  columns: { columnName: string; transComment: string }[]
}

const groupedDimensions = computed<DimensionGroup[]>(() => {
  const groups = new Map<string, DimensionGroup>()

  for (const dim of sourceStore.dimensionList) {
    const key = `${dim.id?.dimensionType}-${dim.id?.dimensionName}`
    if (!groups.has(key)) {
      groups.set(key, {
        key,
        dimensionType: dim.id?.dimensionType || '',
        dimensionName: dim.id?.dimensionName || '',
        enabled: dim.enabled,
        columns: [],
      })
    }
    const group = groups.get(key)!
    group.columns.push({
      columnName: dim.id?.columnName || '',
      transComment: getColumnTransComment(dim.id?.columnName),
    })
  }

  return Array.from(groups.values())
})

// 根据字段名获取转换说明
function getColumnTransComment(columnName: string | undefined): string {
  if (!columnName) return '-'
  const column = sourceStore.columnList.find(col => col.id?.columnName === columnName)
  return column?.transComment || '-'
}

onMounted(() => {
  loadData()
})

watch([() => props.catalogName, () => props.databaseName, () => props.tableName], () => {
  loadData()
})

async function loadData() {
  if (props.catalogName && props.databaseName && props.tableName) {
    await Promise.all([
      fetchTableInfo(),
      sourceStore.fetchColumns(props.catalogName, props.databaseName, props.tableName),
      sourceStore.fetchDimensions(props.catalogName, props.databaseName, props.tableName),
    ])
  }
}

async function fetchTableInfo() {
  try {
    const data = await getTable(props.catalogName, props.databaseName, props.tableName) as unknown as SourceTable
    tableInfo.value = data
    savedCollectConfig.value = {
      systemCode: data.systemCode || '',
      collectFrequency: data.collectFrequency || 'HOUR',
      collectTimePoint: data.collectTimePoint ?? 0,
    }
  } catch (error) {
    console.error('获取表信息失败:', error)
  }
}

async function handleToggleTableEnabled(enabled: boolean) {
  try {
    await toggleTableEnabled(props.catalogName, props.databaseName, props.tableName, enabled)
    await fetchTableInfo()
    Message.success(enabled ? '已启用' : '已禁用')
  } catch (error) {
    console.error('操作失败:', error)
  }
}

async function handleSystemCodeBlur() {
  if (!tableInfo.value) {
    return
  }
  const systemCode = (tableInfo.value.systemCode || '').trim()
  if (!systemCode) {
    Message.warning('系统编码不能为空')
    tableInfo.value.systemCode = savedCollectConfig.value.systemCode
    return
  }
  if (systemCode === savedCollectConfig.value.systemCode) {
    return
  }
  try {
    await updateTableSystemCode(props.catalogName, props.databaseName, props.tableName, systemCode)
    await fetchTableInfo()
    Message.success('系统编码修改成功')
  } catch (error) {
    console.error('修改系统编码失败:', error)
    await fetchTableInfo()
  }
}

async function handleCollectFrequencyChange(value: string) {
  if (!tableInfo.value || !value || value === savedCollectConfig.value.collectFrequency) {
    return
  }
  try {
    await updateTableCollectFrequency(props.catalogName, props.databaseName, props.tableName, value)
    await fetchTableInfo()
    Message.success('采集频率修改成功')
  } catch (error) {
    console.error('修改采集频率失败:', error)
    await fetchTableInfo()
  }
}

async function handleCollectTimePointBlur() {
  if (!tableInfo.value) {
    return
  }
  const collectTimePoint = tableInfo.value.collectTimePoint
  if (collectTimePoint == null) {
    Message.warning('采集时间点不能为空')
    tableInfo.value.collectTimePoint = savedCollectConfig.value.collectTimePoint
    return
  }
  if (collectTimePoint === savedCollectConfig.value.collectTimePoint) {
    return
  }
  try {
    await updateTableCollectTimePoint(props.catalogName, props.databaseName, props.tableName, collectTimePoint)
    await fetchTableInfo()
    Message.success('采集时间点修改成功')
  } catch (error) {
    console.error('修改采集时间点失败:', error)
    await fetchTableInfo()
  }
}

function openTransTableNameModal() {
  transTableNameInput.value = tableInfo.value?.transTableName || ''
  transTableNameModalVisible.value = true
}

async function handleSaveTransTableName() {
  const transTableName = transTableNameInput.value.trim()
  if (!transTableName) {
    Message.warning('转换表名不能为空')
    return
  }
  transTableNameSaving.value = true
  try {
    await updateTableTransTableName(props.catalogName, props.databaseName, props.tableName, transTableName)
    transTableNameModalVisible.value = false
    await fetchTableInfo()
    Message.success('转换表名修改成功，已锁定')
  } catch (error) {
    console.error('修改转换表名失败:', error)
  } finally {
    transTableNameSaving.value = false
  }
}

async function handleGenerateSQL() {
  try {
    const sql = await generateDorisTableScript(props.catalogName, props.databaseName, props.tableName) as unknown as string
    currentSQL.value = sql || '-- 无法生成建表语句'
    sqlModalVisible.value = true
  } catch (error) {
    console.error('生成SQL失败:', error)
    Message.error('生成SQL失败')
  }
}

function copySQL() {
  navigator.clipboard.writeText(currentSQL.value)
  Message.success('已复制到剪贴板')
}

async function handleGenerateSeatunnel() {
  try {
    const script = await generateSeatunnelScript(props.catalogName, props.databaseName, props.tableName) as unknown as string
    currentSeatunnel.value = script || '-- 无法生成Seatunnel脚本'
    seatunnelModalVisible.value = true
  } catch (error) {
    console.error('生成Seatunnel脚本失败:', error)
    Message.error('生成Seatunnel脚本失败')
  }
}

function copySeatunnel() {
  navigator.clipboard.writeText(currentSeatunnel.value)
  Message.success('已复制到剪贴板')
}

// 生成DS任务
async function handleGenerateSeatunnelTask() {
  try {
    await generateSeatunnelTask(props.catalogName, props.databaseName, props.tableName)
    Message.success('DS任务生成成功')
  } catch (error) {
    console.error('DS任务生成失败:', error)
    Message.error('DS任务生成失败')
  }
}

// 切换字段增量状态
async function handleToggleIncremented(record: { id?: { columnName?: string }; incremented?: boolean }, incremented: boolean): Promise<boolean> {
  const columnName = record.id?.columnName
  if (!columnName) return false

  // 如果要开启增量，需要先选择时间类型
  if (incremented) {
    pendingIncrementedRecord.value = record
    selectedTimeType.value = ''
    timeTypeModalVisible.value = true
    // 返回一个Promise，等待用户确认或取消
    return new Promise((resolve) => {
      timeTypeResolve = resolve
    })
  }

  // 关闭增量，直接调用API
  try {
    await toggleColumnIncremented(props.catalogName, props.databaseName, props.tableName, columnName, false, '')
    await sourceStore.fetchColumns(props.catalogName, props.databaseName, props.tableName)
    Message.success('已取消增量字段')
    return true
  } catch (error) {
    console.error('操作失败:', error)
    return false
  }
}

// 确认时间类型选择
async function handleConfirmTimeType() {
  if (!selectedTimeType.value) {
    Message.warning('请选择时间类型')
    return
  }

  const record = pendingIncrementedRecord.value
  const columnName = record?.id?.columnName
  if (!columnName) {
    timeTypeModalVisible.value = false
    if (timeTypeResolve) timeTypeResolve(false)
    return
  }

  try {
    await toggleColumnIncremented(props.catalogName, props.databaseName, props.tableName, columnName, true, selectedTimeType.value)
    await sourceStore.fetchColumns(props.catalogName, props.databaseName, props.tableName)
    Message.success('已设为增量字段')
    timeTypeModalVisible.value = false
    if (timeTypeResolve) timeTypeResolve(true)
  } catch (error) {
    console.error('操作失败:', error)
    timeTypeModalVisible.value = false
    if (timeTypeResolve) timeTypeResolve(false)
  }
}

// 取消时间类型选择
function handleCancelTimeType() {
  timeTypeModalVisible.value = false
  pendingIncrementedRecord.value = null
  selectedTimeType.value = ''
  if (timeTypeResolve) timeTypeResolve(false)
}

// 维度类型标签映射
function getDimensionTypeLabel(type: string): string {
  const labels: Record<string, string> = {
    'UNIQUE_KEY': '主键',
    'DUPLICATE_KEY': '明细键',
    'AGGREGATE_KEY': '聚合键',
  }
  return labels[type] || type
}

async function handleToggleDimensionGroupEnabled(group: DimensionGroup, enabled: boolean) {
  try {
    await toggleDimensionEnabled(
        props.catalogName,
        props.databaseName,
        props.tableName,
        group.dimensionName,
        group.dimensionType,
        enabled
    )
    await sourceStore.fetchDimensions(props.catalogName, props.databaseName, props.tableName)
    Message.success(enabled ? '已启用' : '已禁用')
  } catch (error) {
    console.error('操作失败:', error)
  }
}

async function handleAddDimension() {
  if (!dimensionColumnNames.value.length) {
    Message.warning('请选择关联字段')
    return
  }
  try {
    await addDimension(props.catalogName, props.databaseName, props.tableName, dimensionColumnNames.value)
    await sourceStore.fetchDimensions(props.catalogName, props.databaseName, props.tableName)
    showAddDimension.value = false
    dimensionColumnNames.value = []
    Message.success('添加成功')
  } catch (error) {
    console.error('添加失败:', error)
  }
}
</script>

<style scoped>
.table-detail {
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

.dimension-header {
  margin-bottom: 12px;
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

.dimension-groups {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.dimension-group {
  border: 1px solid var(--color-border-2);
  border-radius: 6px;
  overflow: hidden;
  background: var(--color-bg-2);
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.04);
}

.dimension-group-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 14px;
  background: var(--color-fill-1);
}

.dimension-group-info {
  display: flex;
  align-items: center;
  gap: 8px;
}

.dimension-type {
  font-size: 12px;
  font-weight: 500;
  color: rgb(var(--primary-6));
  background: rgb(var(--primary-1));
  padding: 2px 8px;
  border-radius: 4px;
}

.dimension-name {
  font-weight: 500;
  color: var(--color-text-1);
}

.dimension-group :deep(.arco-table) {
  background: transparent;
}

.dimension-group :deep(.arco-table-td) {
  padding: 8px 12px;
  font-size: 13px;
}
</style>