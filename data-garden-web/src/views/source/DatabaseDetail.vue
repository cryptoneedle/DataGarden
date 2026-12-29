<template>
  <div class="database-detail">
    <div class="detail-header">
      <h3>{{ databaseName }}</h3>
      <a-space>
        <a-button type="primary" @click="$emit('sync')">
          <icon-sync/>
          同步元数据
        </a-button>
      </a-space>
    </div>

    <a-descriptions :column="3" bordered>
      <a-descriptions-item label="数据库名称">{{ databaseInfo?.id?.databaseName || databaseName }}</a-descriptions-item>
      <a-descriptions-item label="所属目录">{{ catalogName }}</a-descriptions-item>
      <a-descriptions-item label="Doris目录">{{ databaseInfo?.dorisCatalog || '-' }}</a-descriptions-item>
      <a-descriptions-item label="系统编码">{{ databaseInfo?.systemCode || '-' }}</a-descriptions-item>
      <a-descriptions-item label="采集频率">{{ databaseInfo?.collectFrequency || '-' }}</a-descriptions-item>
      <a-descriptions-item label="时间点">{{ databaseInfo?.collectTimePoint ?? '-' }}</a-descriptions-item>
      <a-descriptions-item label="总数">{{ databaseInfo?.totalNum ?? '-' }}</a-descriptions-item>
      <a-descriptions-item label="表数量">{{ databaseInfo?.tableNum ?? '-' }}</a-descriptions-item>
      <a-descriptions-item label="视图数">{{ databaseInfo?.viewNum ?? '-' }}</a-descriptions-item>
      <a-descriptions-item label="物化视图">{{ databaseInfo?.materializedViewNum ?? '-' }}</a-descriptions-item>
      <a-descriptions-item label="统计时间">{{ databaseInfo?.statisticDt || '-' }}</a-descriptions-item>
      <a-descriptions-item label="状态">
        <a-switch
            :model-value="databaseInfo?.enabled"
            size="small"
            @change="(val: string | number | boolean) => handleToggleDatabaseEnabled(!!val)"
        />
      </a-descriptions-item>
    </a-descriptions>

    <div class="section">
      <div class="section-header">
        <h4>表列表</h4>
        <a-space>
          <a-button type="outline" size="small" @click="batchEnableModalVisible = true">
            批量启用
          </a-button>
          <a-button type="outline" size="small" @click="batchCommentModalVisible = true">
            批量表注释
          </a-button>
          <a-button type="outline" size="small" @click="batchColumnCommentModalVisible = true">
            批量列注释
          </a-button>
          <a-button type="outline" size="small" @click="handleBatchCreateTable">
            批量建表
          </a-button>
          <a-button type="outline" size="small" @click="handleGenerateSeatunnelTask">
            DS任务
          </a-button>
          <a-input-search
              v-model="searchKeyword"
              placeholder="搜索表名"
              style="width: 240px"
              allow-clear
          />
        </a-space>
      </div>
      <a-table
          :data="filteredTableList"
          :loading="sourceStore.listLoading"
          :pagination="false"
          :bordered="{ cell: true }"
          :scroll="{ x: 1600 }"
      >
        <template #columns>
          <a-table-column title="表名" :width="270" fixed="left">
            <template #cell="{ record }">
              {{ record.id?.tableName }}
            </template>
          </a-table-column>
          <a-table-column title="系统编码" data-index="systemCode" :width="100"/>
          <a-table-column title="类型" data-index="tableType" :width="80">
            <template #cell="{ record }">
              <a-tag size="small">{{ record.tableType }}</a-tag>
            </template>
          </a-table-column>
          <a-table-column title="采集频率" data-index="collectFrequency" :width="100"/>
          <a-table-column title="时间点" data-index="collectTimePoint" :width="80"/>
          <a-table-column title="说明" data-index="comment" :width="200" ellipsis/>
          <a-table-column title="数据量" data-index="rowNum" :width="100"/>
          <a-table-column title="存储空间" data-index="storageSpaceFormat" :width="100"/>
          <a-table-column title="转换表名" data-index="transTableName" :width="180"/>
          <a-table-column title="转换说明" data-index="transComment" :width="200" ellipsis/>
          <a-table-column title="操作" :width="180" fixed="right">
            <template #cell="{ record }">
              <a-space>
                <a-button type="text" size="small" @click="handleSyncTable(record.id?.tableName)">
                  同步
                </a-button>
                <a-button type="text" size="small" @click="handleGenerateSQL(record)">
                  建表SQL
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

    <!-- 批量启用弹窗 -->
    <a-modal
        v-model:visible="batchEnableModalVisible"
        title="批量启用表"
        @ok="handleBatchEnable"
        @cancel="batchEnableModalVisible = false"
    >
      <a-form layout="vertical">
        <a-form-item label="表名列表" help="每行一个表名，或用空格/换行分隔">
          <a-textarea
              v-model="batchEnableInput"
              placeholder="请输入表名，每行一个&#10;例如：&#10;TABLE_A&#10;TABLE_B&#10;TABLE_C"
              :auto-size="{ minRows: 8, maxRows: 15 }"
          />
        </a-form-item>
      </a-form>
    </a-modal>

    <!-- 批量注释弹窗 -->
    <a-modal
        v-model:visible="batchCommentModalVisible"
        title="批量修改表注释"
        @ok="handleBatchComment"
        @cancel="batchCommentModalVisible = false"
    >
      <a-form layout="vertical">
        <a-form-item label="表名与注释" help="每行一条，格式：表名 注释（支持空格或 Tab 分隔）">
          <a-textarea
              v-model="batchCommentInput"
              placeholder="请输入表名和注释，每行一条（支持空格或 Tab 分隔）&#10;例如：&#10;COMPONENT 分析方法表&#10;C_LIMS_WEB&#9;分析分项表&#10;TEST&#9;检测任务 / 试验单"
              :auto-size="{ minRows: 8, maxRows: 15 }"
          />
        </a-form-item>
      </a-form>
    </a-modal>

    <!-- 批量列注释弹窗 -->
    <a-modal
        v-model:visible="batchColumnCommentModalVisible"
        title="批量修改列注释"
        @ok="handleBatchColumnComment"
        @cancel="batchColumnCommentModalVisible = false"
    >
      <a-form layout="vertical">
        <a-form-item label="表名、列名与注释" help="每行一条，格式：表名 列名 注释（支持空格或 Tab 分隔）">
          <a-textarea
              v-model="batchColumnCommentInput"
              placeholder="请输入表名、列名和注释，每行一条（支持空格或 Tab 分隔）&#10;例如：&#10;APP_MASTER_DATA APP_NAME 应用名称&#10;APP_MASTER_DATA&#9;PROPERTY_CODE&#9;属性代码&#10;APP_MASTER_DATA SEQ 序号"
              :auto-size="{ minRows: 8, maxRows: 15 }"
          />
        </a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import {computed, onMounted, ref, watch} from 'vue'
import {Message} from '@arco-design/web-vue'
import {IconCopy, IconSync} from '@arco-design/web-vue/es/icon'
import {useSourceStore} from '@/stores/source'
import {
  batchCreateDorisTable,
  batchEnableTables,
  batchUpdateColumnComments,
  batchUpdateTableComments,
  generateDorisTableScript,
  generateSeatunnelTaskBatch,
  getDatabase,
  toggleDatabaseEnabled
} from '@/api/source'
import type {SourceColumnAlterCommentVo, SourceDatabase, SourceTable, SourceTableAlterCommentVo} from '@/types/source'

const props = defineProps<{
  catalogName: string
  databaseName: string
}>()

defineEmits<{
  (e: 'sync'): void
}>()

const sourceStore = useSourceStore()

const databaseInfo = ref<SourceDatabase | null>(null)
const sqlModalVisible = ref(false)
const currentSQL = ref('')
const searchKeyword = ref('')
const batchEnableModalVisible = ref(false)
const batchEnableInput = ref('')
const batchCommentModalVisible = ref(false)
const batchCommentInput = ref('')
const batchColumnCommentModalVisible = ref(false)
const batchColumnCommentInput = ref('')

// 过滤后的表列表
const filteredTableList = computed(() => {
  if (!searchKeyword.value) {
    return sourceStore.tableList
  }
  const keyword = searchKeyword.value.toLowerCase()
  return sourceStore.tableList.filter(table =>
      table.id?.tableName?.toLowerCase().includes(keyword) ||
      table.comment?.toLowerCase().includes(keyword)
  )
})

onMounted(() => {
  loadData()
})

watch([() => props.catalogName, () => props.databaseName], () => {
  loadData()
})

async function loadData() {
  if (props.catalogName && props.databaseName) {
    await Promise.all([
      fetchDatabaseInfo(),
      sourceStore.fetchTables(props.catalogName, props.databaseName),
    ])
  }
}

async function fetchDatabaseInfo() {
  try {
    const data = await getDatabase(props.catalogName, props.databaseName) as unknown as SourceDatabase
    databaseInfo.value = data
  } catch (error) {
    console.error('获取数据库信息失败:', error)
  }
}

async function handleToggleDatabaseEnabled(enabled: boolean) {
  try {
    await toggleDatabaseEnabled(props.catalogName, props.databaseName, enabled)
    await fetchDatabaseInfo()
    Message.success(enabled ? '已启用' : '已禁用')
  } catch (error) {
    console.error('操作失败:', error)
  }
}

async function handleSyncTable(tableName: string) {
  try {
    await sourceStore.syncTable(props.catalogName, props.databaseName, tableName)
    Message.success('同步成功')
  } catch (error) {
    console.error('同步失败:', error)
  }
}

async function handleToggleEnabled(record: SourceTable, enabled: boolean) {
  try {
    await sourceStore.toggleTableEnabled(props.catalogName, props.databaseName, record.id.tableName, enabled)
    Message.success(enabled ? '已启用' : '已禁用')
  } catch (error) {
    console.error('操作失败:', error)
  }
}

async function handleGenerateSQL(record: SourceTable) {
  try {
    const sql = await generateDorisTableScript(props.catalogName, props.databaseName, record.id.tableName) as unknown as string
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

// 批量启用表
async function handleBatchEnable() {
  if (!batchEnableInput.value.trim()) {
    Message.warning('请输入表名')
    return
  }

  // 解析输入：去除空格、换行，过滤空值
  const tableNames = batchEnableInput.value
      .split(/[\s,\n]+/)
      .map(name => name.trim())
      .filter(name => name.length > 0)

  if (tableNames.length === 0) {
    Message.warning('请输入有效的表名')
    return
  }

  try {
    await batchEnableTables(props.catalogName, props.databaseName, tableNames)
    await loadData()
    batchEnableModalVisible.value = false
    batchEnableInput.value = ''
    Message.success(`已启用 ${tableNames.length} 个表`)
  } catch (error) {
    console.error('批量启用失败:', error)
    Message.error('批量启用失败')
  }
}

// 批量修改表注释
async function handleBatchComment() {
  if (!batchCommentInput.value.trim()) {
    Message.warning('请输入表名和注释')
    return
  }

  // 解析输入：每行格式为"表名 注释"，支持空格、Tab 或全角空格分隔
  const lines = batchCommentInput.value.split(/\r?\n/).filter(line => line.trim())
  const vos: SourceTableAlterCommentVo[] = []

  for (const line of lines) {
    const trimmedLine = line.trim()
    const match = trimmedLine.match(/^(\S+)\s+(.+)$/)
    if (match && match[1] && match[2]) {
      const tableName = match[1].trim()
      const comment = match[2].trim()
      if (tableName && comment) {
        vos.push({tableName, comment})
      }
    }
  }

  if (vos.length === 0) {
    Message.warning('请输入有效的表名和注释，格式：表名 注释（支持空格或 Tab 分隔）')
    return
  }

  try {
    await batchUpdateTableComments(props.catalogName, props.databaseName, vos)
    await loadData()
    batchCommentModalVisible.value = false
    batchCommentInput.value = ''
    Message.success(`已更新 ${vos.length} 个表的注释`)
  } catch (error) {
    console.error('批量注释失败:', error)
    Message.error('批量注释失败')
  }
}

// 批量修改列注释
async function handleBatchColumnComment() {
  if (!batchColumnCommentInput.value.trim()) {
    Message.warning('请输入表名、列名和注释')
    return
  }

  // 解析输入：每行格式为"表名 列名 注释"，支持空格、Tab 或全角空格分隔
  const lines = batchColumnCommentInput.value.split(/\r?\n/).filter(line => line.trim())
  const vos: SourceColumnAlterCommentVo[] = []

  for (const line of lines) {
    const trimmedLine = line.trim()
    // 使用正则匹配连续空白作为分隔符，只分割前两个
    const match = trimmedLine.match(/^(\S+)\s+(\S+)\s+(.+)$/)
    if (match && match[1] && match[2] && match[3]) {
      const tableName = match[1].trim()
      const columnName = match[2].trim()
      const comment = match[3].trim()
      if (tableName && columnName && comment) {
        vos.push({tableName, columnName, comment})
      }
    }
  }

  if (vos.length === 0) {
    Message.warning('请输入有效的内容，格式：表名 列名 注释（支持空格或 Tab 分隔）')
    return
  }

  try {
    await batchUpdateColumnComments(props.catalogName, props.databaseName, vos)
    await loadData()
    batchColumnCommentModalVisible.value = false
    batchColumnCommentInput.value = ''
    Message.success(`已更新 ${vos.length} 个列的注释`)
  } catch (error) {
    console.error('批量列注释失败:', error)
    Message.error('批量列注释失败')
  }
}

// 批量建表
async function handleBatchCreateTable() {
  try {
    const sql = await batchCreateDorisTable(props.catalogName, props.databaseName) as unknown as string
    currentSQL.value = sql || '-- 无法生成建表语句'
    sqlModalVisible.value = true
  } catch (error) {
    console.error('批量建表失败:', error)
    Message.error('批量建表失败')
  }
}

// 生成DS任务
async function handleGenerateSeatunnelTask() {
  try {
    await generateSeatunnelTaskBatch(props.catalogName, props.databaseName)
    Message.success('DS任务生成成功')
  } catch (error) {
    console.error('DS任务生成失败:', error)
    Message.error('DS任务生成失败')
  }
}
</script>

<style scoped>
.database-detail {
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
  margin: 0;
  font-size: 14px;
  font-weight: 600;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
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
</style>