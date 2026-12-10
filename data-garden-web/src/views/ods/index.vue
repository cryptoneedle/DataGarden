<template>
  <div class="ods-page">
    <a-card title="ODS 管理">
      <div class="toolbar">
        <a-space>
          <a-input-search
              v-model="searchKey"
              placeholder="搜索表名"
              style="width: 240px"
              allow-clear
              @search="handleSearch"
              @clear="handleSearch"
              @keyup.enter="handleSearch"
          />
        </a-space>
      </div>

      <a-table
          :data="tableData"
          :loading="loading"
          :pagination="pagination"
          :bordered="{ cell: true }"
          @page-change="handlePageChange"
      >
        <template #columns>
          <a-table-column title="表名" data-index="odsTable.id.tableName" :width="300"/>
          <a-table-column title="注释" data-index="odsTable.comment" :width="300"/>
          <a-table-column title="翻译字段">
            <template #cell="{ record }">
              <a-space direction="vertical" fill>
                <a-typography-text v-if="record.translateColumnList && record.translateColumnList.length > 0">
                  {{ record.translateColumnList.join(', ') }}
                </a-typography-text>
                <a-button type="text" size="small" @click="openTranslateModal(record)">
                  <template #icon>
                    <icon-language/>
                  </template>
                  添加翻译
                </a-button>
              </a-space>
            </template>
          </a-table-column>
          <a-table-column title="映射关系">
            <template #cell="{ record }">
              <div v-for="(mapping, index) in record.mappingTableRelyList" :key="index" class="mapping-item">
                <a-tag color="blue" closable @close="handleDeleteMapping(mapping)" style="cursor: pointer" @click="openEditMappingModal(record, mapping)">
                  {{ mapping.id.sourceTableName }}
                  <icon-arrow-right/>
                  {{ mapping.id.mappingTableName }}
                </a-tag>
              </div>
              <a-space>
                <a-button type="text" size="small" @click="openAddMappingModal(record)">
                  <template #icon>
                    <icon-plus/>
                  </template>
                  添加映射
                </a-button>
              </a-space>
            </template>
          </a-table-column>
        </template>
      </a-table>
    </a-card>

    <a-modal
        v-model:visible="addMappingModalVisible"
        :title="modalTitle"
        width="800px"
        @ok="handleAddMapping"
        @cancel="addMappingModalVisible = false"
    >
      <a-form :model="mappingForm" layout="inline" :style="{ display: 'flex', width: '100%', justifyContent: 'space-between' }">
        <a-form-item label="原表" style="flex: 1; margin-right: 16px;">
          <a-input :model-value="`${mappingForm.sourceTableName}${mappingForm.sourceTableComment ? ` (${mappingForm.sourceTableComment})` : ''}`" disabled style="width: 100%"/>
        </a-form-item>
        <a-form-item label="映射表" field="mappingTableStr" required style="flex: 1; margin-right: 0;">
          <a-select v-model="mappingForm.mappingTableStr" placeholder="请选择映射表" allow-clear style="width: 100%" @change="handleMappingTableChange"
                    :disabled="modalTitle === '编辑表与字段映射关系'">
            <a-option
                v-for="table in mappingTables"
                :key="`${table.id.databaseName}.${table.id.tableName}`"
                :value="`${table.id.databaseName}.${table.id.tableName}`"
                :label="`${table.id.tableName}${table.comment ? ` (${table.comment})` : ''}`"
            />
          </a-select>
        </a-form-item>
      </a-form>

      <a-divider/>

      <div v-if="odsColumns.length > 0">
        <h4 style="margin-bottom: 16px;">字段映射关系配置</h4>
        <a-table
            :data="odsColumns"
            :loading="columnsLoading"
            :pagination="false"
            :bordered="{ cell: true }"
        >
          <template #columns>
            <a-table-column title="原字段 (ODS)" data-index="odsColumn.id.columnName" :width="180"/>
            <a-table-column title="原字段注释" data-index="odsColumn.comment" :width="180">
              <template #cell="{ record }">
                <a-typography-text type="secondary" style="font-size: 13px;">
                  {{ record.odsColumn.comment || '-' }}
                </a-typography-text>
              </template>
            </a-table-column>
            <a-table-column title="映射状态" :width="100" align="center">
              <template #cell="{ record }">
                <a-tag v-if="record.mappingColumnRely" color="green">已映射</a-tag>
                <a-tag v-else color="gray">未映射</a-tag>
              </template>
            </a-table-column>
            <a-table-column title="映射字段配置 (Mapping)">
              <template #cell="{ record }">
                <div v-if="record.mappingColumnRely" class="mapped-field">
                  <a-tag color="blue" closable @close="handleUnrelyColumn(record)">
                    {{ record.mappingColumnRely.id.mappingColumnName }}
                    <span v-if="getMappingColumnComment(record.mappingColumnRely.id.mappingColumnName)" style="opacity: 0.8; margin-left: 4px;">
                      ({{ getMappingColumnComment(record.mappingColumnRely.id.mappingColumnName) }})
                    </span>
                  </a-tag>
                </div>
                <div v-else>
                  <a-select
                      v-model="record.selectedMappingColumn"
                      placeholder="选择字段进行映射"
                      allow-clear
                      @change="(val: string) => handleRelyColumn(record, val)"
                  >
                    <a-option
                        v-for="col in mappingColumns"
                        :key="col.id.columnName"
                        :value="col.id.columnName"
                        :label="col.comment ? `${col.id.columnName} (${col.comment})` : col.id.columnName"
                    />
                  </a-select>
                </div>
              </template>
            </a-table-column>
          </template>
        </a-table>
      </div>
    </a-modal>

    <!-- 字段翻译配置弹窗 -->
    <a-modal
        v-model:visible="translateModalVisible"
        title="字段翻译配置"
        width="1200px"
        @ok="handleSaveTranslate"
        @cancel="translateModalVisible = false"
        :ok-loading="saveTranslateLoading"
    >
      <div style="display: flex; gap: 16px; height: 500px;">
        <!-- 左侧字段列表 -->
        <div style="flex: 0 0 550px; border-right: 1px solid var(--color-border-2); padding-right: 16px; overflow-y: auto;">
          <h4 style="margin-top: 0; margin-bottom: 16px;">选择字段 ({{ currentTranslateTable?.odsTable.id.tableName }})</h4>
          <a-table
              :data="currentTranslateColumnList"
              :loading="translateColumnsLoading"
              :pagination="false"
              :bordered="{ cell: true }"
              row-key="odsColumn.id.columnName"
              :row-class="getTranslateRowClass"
              @row-click="handleTranslateColumnClick"
              size="small"
          >
            <template #columns>
              <a-table-column title="字段名称" data-index="odsColumn.id.columnName" :width="200">
                <template #cell="{ record }">
                  <a-typography-text>{{ record.odsColumn.id.columnName }}</a-typography-text>
                  <a-tag v-if="record.odsColumn.translatable" color="arcoblue" size="small" style="margin-left: 8px;">可翻译</a-tag>
                </template>
              </a-table-column>
              <a-table-column title="说明" data-index="odsColumn.comment"/>
            </template>
          </a-table>
        </div>
        <!-- 右侧翻译配置 -->
        <div style="flex: 1; overflow-y: auto;">
          <div v-if="selectedTranslateColumnKeys.length > 0">
            <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px;">
              <h4 style="margin: 0;">翻译值配置: {{ selectedTranslateColumnKeys[0] }}</h4>
              <a-space>
                <a-button type="outline" status="success" size="small" @click="handleAITranslate" :loading="aiTranslateLoading">
                  <template #icon>
                    <icon-robot/>
                  </template>
                  AI翻译
                </a-button>
                <a-button type="primary" size="small" @click="handleAddTranslateRow">添加翻译值</a-button>
              </a-space>
            </div>

            <a-table
                :data="translateDataList"
                :loading="translateDataLoading"
                :pagination="false"
                :bordered="{ cell: true }"
                size="small"
            >
              <template #columns>
                <a-table-column title="字段值">
                  <template #cell="{ record }">
                    <a-input v-model="record.id.value" placeholder="输入原值"/>
                  </template>
                </a-table-column>
                <a-table-column title="翻译值">
                  <template #cell="{ record }">
                    <a-input v-model="record.translate" placeholder="输入翻译"/>
                  </template>
                </a-table-column>
                <a-table-column title="操作" :width="80" align="center">
                  <template #cell="{ rowIndex }">
                    <a-button type="text" status="danger" size="small" @click="handleDeleteTranslateRow(rowIndex)">
                      删除
                    </a-button>
                  </template>
                </a-table-column>
              </template>
            </a-table>
          </div>
          <div v-else style="display: flex; height: 100%; justify-content: center; align-items: center; color: var(--color-text-3);">
            请在左侧选择要配置翻译的字段
          </div>
        </div>
      </div>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import {onMounted, reactive, ref} from 'vue'
import {Message, Modal} from '@arco-design/web-vue'
import {IconArrowRight, IconLanguage, IconPlus, IconRobot} from '@arco-design/web-vue/es/icon'
import {odsApi} from '@/api/ods'
import {mappingApi} from '@/api/mapping'
import type {MappingColumnRely, MappingTableRely, OdsColumnTranslate, OdsColumnVo, OdsTableVo} from '@/types/ods'
import type {MappingColumn, MappingTable} from '@/types/mapping'

const loading = ref(false)
const columnsLoading = ref(false)
const tableData = ref<OdsTableVo[]>([])
const searchKey = ref('')
const mappingTables = ref<MappingTable[]>([])
const odsColumns = ref<(OdsColumnVo & { selectedMappingColumn?: string })[]>([])
const mappingColumns = ref<MappingColumn[]>([])
const pendingRelyColumns = ref<MappingColumnRely[]>([])
const pendingUnrelyColumns = ref<MappingColumnRely[]>([])

// Translate feature state
const translateModalVisible = ref(false)
const currentTranslateTable = ref<OdsTableVo | null>(null)
const currentTranslateColumnList = ref<OdsColumnVo[]>([])
const translateColumnsLoading = ref(false)
const selectedTranslateColumnKeys = ref<string[]>([])
const translateDataList = ref<OdsColumnTranslate[]>([])
const translateDataLoading = ref(false)
const saveTranslateLoading = ref(false)
const aiTranslateLoading = ref(false)

const addMappingModalVisible = ref(false)
const modalTitle = ref('配置表与字段映射关系')
const mappingForm = reactive({
  sourceDatabaseName: '',
  sourceTableName: '',
  sourceTableComment: '',
  mappingTableStr: ''
})

const pagination = reactive({
  current: 1,
  pageSize: 10,
  total: 0,
  showTotal: true
})

async function fetchMappingTables() {
  try {
    const res = await mappingApi.listTables()
    mappingTables.value = res || []
  } catch (error) {
    Message.error('获取 Mapping 表失败')
  }
}

async function fetchTableData() {
  loading.value = true
  try {
    const params: any = {
      page: pagination.current - 1, // backend page starts at 0
      size: pagination.pageSize
    }
    if (searchKey.value) {
      params.tableName = searchKey.value
    }

    const res = await odsApi.getOdsTableList(params)

    tableData.value = res.content || []
    pagination.total = res.totalElements || 0
  } catch (error) {
    Message.error('获取 ODS 表失败')
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  pagination.current = 1
  fetchTableData()
}

function handlePageChange(page: number) {
  pagination.current = page
  fetchTableData()
}

async function openAddMappingModal(record: OdsTableVo) {
  modalTitle.value = '配置表与字段映射关系'
  mappingForm.sourceDatabaseName = record.odsTable.id.databaseName
  mappingForm.sourceTableName = record.odsTable.id.tableName
  mappingForm.sourceTableComment = record.odsTable.comment || ''
  mappingForm.mappingTableStr = ''
  odsColumns.value = []
  mappingColumns.value = []
  pendingRelyColumns.value = []
  pendingUnrelyColumns.value = []
  addMappingModalVisible.value = true

  columnsLoading.value = true
  try {
    const res = await odsApi.getOdsColumnList(record.odsTable.id.tableName)
    odsColumns.value = (res || []).map(col => ({
      ...col,
      mappingColumnRely: null,
      selectedMappingColumn: undefined
    }))
  } catch (error) {
    Message.error('获取 ODS 字段信息失败')
  } finally {
    columnsLoading.value = false
  }
}

async function openEditMappingModal(record: OdsTableVo, mapping: MappingTableRely) {
  modalTitle.value = '编辑表与字段映射关系'
  mappingForm.sourceDatabaseName = record.odsTable.id.databaseName
  mappingForm.sourceTableName = record.odsTable.id.tableName
  mappingForm.sourceTableComment = record.odsTable.comment || ''
  mappingForm.mappingTableStr = `${mapping.id.mappingDatabaseName}.${mapping.id.mappingTableName}`

  odsColumns.value = []
  mappingColumns.value = []
  pendingRelyColumns.value = []
  pendingUnrelyColumns.value = []
  addMappingModalVisible.value = true

  columnsLoading.value = true
  try {
    // 1. 获取原表的所有字段
    const odsColsRes = await odsApi.getOdsColumnList(record.odsTable.id.tableName)

    // 2. 获取映射表的所有字段
    const mappingColsRes = await mappingApi.listColumns(mapping.id.mappingTableName)
    mappingColumns.value = mappingColsRes || []

    // 3. 获取已存在的字段映射关系
    const mappingRelyRes = await mappingApi.listColumnsByMapping(mapping.id.mappingTableName, record.odsTable.id.tableName)
    const existingMappings = mappingRelyRes || []

    // 4. 组装展示数据
    odsColumns.value = (odsColsRes || []).map(col => {
      // 查找当前原字段是否有对应的映射关系
      const rely = existingMappings.find(m => m.id.sourceColumnName === col.odsColumn.id.columnName)
      return {
        ...col,
        mappingColumnRely: rely || null,
        selectedMappingColumn: undefined
      }
    })
  } catch (error) {
    Message.error('获取字段映射信息失败')
  } finally {
    columnsLoading.value = false
  }
}

function getMappingColumnComment(columnName: string) {
  const col = mappingColumns.value.find(c => c.id.columnName === columnName)
  return col ? col.comment : ''
}

async function handleMappingTableChange(val: string) {
  if (!val) {
    mappingColumns.value = []
    // Clear pending changes since mapping table was cleared
    pendingRelyColumns.value = []
    pendingUnrelyColumns.value = []

    // Reset any existing column selections
    odsColumns.value = odsColumns.value.map(col => ({
      ...col,
      mappingColumnRely: null,
      selectedMappingColumn: undefined
    }))
    return
  }

  columnsLoading.value = true
  try {
    const mappingTableName = val.split('.')[1] || ''
    const res = await mappingApi.listColumns(mappingTableName)
    mappingColumns.value = res || []

    // Check if there are existing mappings for this table combination
    const mappingRelyRes = await mappingApi.listColumnsByMapping(mappingTableName, mappingForm.sourceTableName)
    const existingMappings = mappingRelyRes || []

    // Reset any existing column selections and update with fetched mappings
    odsColumns.value = odsColumns.value.map(col => {
      const rely = existingMappings.find(m => m.id.sourceColumnName === col.odsColumn.id.columnName)
      return {
        ...col,
        mappingColumnRely: rely || null,
        selectedMappingColumn: undefined
      }
    })

    // Clear pending changes since we loaded fresh data
    pendingRelyColumns.value = []
    pendingUnrelyColumns.value = []
  } catch (error) {
    Message.error('获取 Mapping 字段信息失败')
  } finally {
    columnsLoading.value = false
  }
}

function handleRelyColumn(record: OdsColumnVo & { selectedMappingColumn?: string }, mappingColumnName: string) {
  if (!mappingColumnName) return

  const [mappingDatabaseName, mappingTableName] = mappingForm.mappingTableStr.split('.') as [string, string]

  const newMapping: MappingColumnRely = {
    id: {
      sourceDatabaseName: record.odsColumn.id.databaseName,
      sourceTableName: record.odsColumn.id.tableName,
      sourceColumnName: record.odsColumn.id.columnName,
      mappingDatabaseName,
      mappingTableName,
      mappingColumnName
    }
  }

  // Check if it's already in pendingUnrelyColumns
  const unrelyIndex = pendingUnrelyColumns.value.findIndex(
      m => m.id.sourceColumnName === newMapping.id.sourceColumnName &&
          m.id.mappingColumnName === newMapping.id.mappingColumnName
  )
  if (unrelyIndex >= 0) {
    // If we just unmapped the exact same thing, cancel the unmap
    pendingUnrelyColumns.value.splice(unrelyIndex, 1)
  } else {
    // Check if we already have a pending rely for this source column
    // If so, update it instead of pushing a new one
    const relyIndex = pendingRelyColumns.value.findIndex(
        m => m.id.sourceColumnName === newMapping.id.sourceColumnName
    )
    if (relyIndex >= 0) {
      pendingRelyColumns.value[relyIndex] = newMapping
    } else {
      pendingRelyColumns.value.push(newMapping)
    }
  }

  record.mappingColumnRely = newMapping
  record.selectedMappingColumn = undefined
}

function handleUnrelyColumn(record: OdsColumnVo & { selectedMappingColumn?: string }) {
  if (!record.mappingColumnRely) return

  const mappingToRemove = record.mappingColumnRely

  const relyIndex = pendingRelyColumns.value.findIndex(
      m => m.id.sourceColumnName === mappingToRemove.id.sourceColumnName &&
          m.id.mappingColumnName === mappingToRemove.id.mappingColumnName
  )

  if (relyIndex >= 0) {
    pendingRelyColumns.value.splice(relyIndex, 1)
  } else {
    pendingUnrelyColumns.value.push(mappingToRemove)
  }

  record.mappingColumnRely = null
  record.selectedMappingColumn = undefined
}

async function handleAddMapping() {
  if (!mappingForm.mappingTableStr) {
    Message.warning('请选择映射表')
    return false
  }

  const [mappingDatabaseName, mappingTableName] = mappingForm.mappingTableStr.split('.') as [string, string]

  try {
    const data: MappingTableRely = {
      id: {
        sourceDatabaseName: mappingForm.sourceDatabaseName,
        sourceTableName: mappingForm.sourceTableName,
        mappingDatabaseName,
        mappingTableName
      }
    }

    console.log('Sending relyTable:', data)
    await mappingApi.relyTable(data)

    // Execute pending unrely columns
    if (pendingUnrelyColumns.value.length > 0) {
      console.log('Sending unrelyColumns:', pendingUnrelyColumns.value)
      for (const mapping of pendingUnrelyColumns.value) {
        await mappingApi.unrelyColumn(mapping)
      }
    }

    // Execute pending rely columns
    if (pendingRelyColumns.value.length > 0) {
      console.log('Sending relyColumns:', pendingRelyColumns.value)
      for (const mapping of pendingRelyColumns.value) {
        await mappingApi.relyColumn(mapping)
      }
    }

    Message.success('添加映射成功')
    addMappingModalVisible.value = false
    fetchTableData()
    return true
  } catch (error) {
    console.error('Mapping error:', error)
    Message.error('添加映射或字段映射失败')
    return false
  }
}

function handleDeleteMapping(mapping: MappingTableRely) {
  Modal.confirm({
    title: '确认删除',
    content: `确认删除映射关系: ${mapping.id.sourceTableName} -> ${mapping.id.mappingTableName} 吗？`,
    onOk: async () => {
      try {
        // 使用 unrelyTable 接口删除表映射关系
        await mappingApi.unrelyTable(mapping)
        Message.success('删除映射成功')
        fetchTableData()
      } catch (error) {
        Message.error('删除映射失败')
      }
    }
  })
}

// --- Translate Features ---

async function openTranslateModal(record: OdsTableVo) {
  currentTranslateTable.value = record
  currentTranslateColumnList.value = []
  selectedTranslateColumnKeys.value = []
  translateDataList.value = []
  translateModalVisible.value = true

  translateColumnsLoading.value = true
  try {
    const res = await odsApi.getOdsColumnList(record.odsTable.id.tableName)
    currentTranslateColumnList.value = res || []
  } catch (error) {
    Message.error('获取字段信息失败')
  } finally {
    translateColumnsLoading.value = false
  }
}

async function handleTranslateColumnClick(record: OdsColumnVo) {
  const columnName = record.odsColumn.id.columnName
  selectedTranslateColumnKeys.value = [columnName]

  if (!currentTranslateTable.value) return

  translateDataLoading.value = true
  try {
    const tableName = currentTranslateTable.value.odsTable.id.tableName
    const res = await odsApi.getTranslateColumnList(tableName, columnName)
    translateDataList.value = res || []
  } catch (error) {
    Message.error('获取字段翻译失败')
    translateDataList.value = []
  } finally {
    translateDataLoading.value = false
  }
}

function getTranslateRowClass(record: OdsColumnVo) {
  const classes = []
  if (record.odsColumn.translatable) {
    classes.push('translatable-row')
  }
  if (selectedTranslateColumnKeys.value.includes(record.odsColumn.id.columnName)) {
    classes.push('selected-translate-row')
  }
  return classes
}

function handleAddTranslateRow() {
  if (!currentTranslateTable.value || selectedTranslateColumnKeys.value.length === 0) return
  const columnName = selectedTranslateColumnKeys.value[0]
  if (!columnName) return

  translateDataList.value.push({
    id: {
      databaseName: currentTranslateTable.value.odsTable.id.databaseName,
      tableName: currentTranslateTable.value.odsTable.id.tableName,
      columnName,
      value: ''
    },
    translate: ''
  })
}

function handleDeleteTranslateRow(index: number) {
  translateDataList.value.splice(index, 1)
}

async function handleAITranslate() {
  if (!currentTranslateTable.value || selectedTranslateColumnKeys.value.length === 0) return

  const tableName = currentTranslateTable.value.odsTable.id.tableName
  const columnName = selectedTranslateColumnKeys.value[0]
  if (!columnName) return

  aiTranslateLoading.value = true
  try {
    await odsApi.aiTranslateColumn(tableName, columnName)
    Message.success('AI 翻译请求已发送')

    // 重新获取翻译列表
    translateDataLoading.value = true
    const res = await odsApi.getTranslateColumnList(tableName, columnName)
    translateDataList.value = res || []

    fetchTableData() // 刷新列表以显示最新的翻译字段状态
  } catch (error) {
    Message.error('AI 翻译请求失败')
  } finally {
    aiTranslateLoading.value = false
    translateDataLoading.value = false
  }
}

async function handleSaveTranslate() {
  if (!currentTranslateTable.value || selectedTranslateColumnKeys.value.length === 0) {
    Message.warning('没有可保存的数据')
    return false
  }

  const invalidRows = translateDataList.value.filter(item => !item.id.value || !item.translate)
  if (invalidRows.length > 0) {
    Message.warning('字段值和翻译值均不能为空')
    return false
  }

  saveTranslateLoading.value = true
  try {
    const tableName = currentTranslateTable.value.odsTable.id.tableName
    const columnName = selectedTranslateColumnKeys.value[0]
    if (!columnName) return false

    await odsApi.saveTranslateColumnList(tableName, columnName, translateDataList.value)
    Message.success('保存字段翻译成功')
    translateModalVisible.value = false
    fetchTableData() // 刷新列表以显示最新的翻译字段状态
    return true
  } catch (error) {
    Message.error('保存字段翻译失败')
    return false
  } finally {
    saveTranslateLoading.value = false
  }
}

onMounted(() => {
  fetchMappingTables()
  fetchTableData()
})
</script>

<style scoped>
.ods-page {
  height: 100%;
}

.toolbar {
  margin-bottom: 16px;
}

.mapping-item {
  margin-bottom: 4px;
}

.mapping-item:last-child {
  margin-bottom: 0;
}

:deep(.arco-table-tr.translatable-row .arco-table-td) {
  background-color: var(--color-primary-light-1);
}

:deep(.arco-table-tr.selected-translate-row .arco-table-td) {
  background-color: var(--color-primary-light-3) !important;
  font-weight: 500;
}

:deep(.arco-table-tr.translatable-row.selected-translate-row .arco-table-td) {
  background-color: var(--color-primary-light-3) !important;
}

:deep(.arco-table-tr) {
  cursor: pointer;
}
</style>