<template>
  <div class="catalog-form-page">
    <a-card :title="formTitle">
      <a-steps :current="currentStep" class="steps">
        <a-step title="基础信息"/>
        <a-step title="连接配置"/>
        <a-step title="采集配置"/>
      </a-steps>

      <div class="form-content">
        <!-- 步骤1：基础信息 -->
        <a-form
            v-show="currentStep === 1"
            :model="formData"
            :rules="basicRules"
            ref="basicFormRef"
            layout="vertical"
        >
          <a-row :gutter="16">
            <a-col :span="12">
              <a-form-item field="catalogName" label="目录名称">
                <a-input
                    v-model="formData.catalogName"
                    placeholder="请输入目录名称"
                    :disabled="!canEditCatalogName"
                />
              </a-form-item>
            </a-col>
            <a-col :span="12">
              <a-form-item field="dorisCatalog" label="Doris目录" required>
                <a-input v-model="formData.dorisCatalog" placeholder="请输入Doris目录名称"/>
              </a-form-item>
            </a-col>
          </a-row>
          <a-row :gutter="16">
            <a-col :span="12">
              <a-form-item field="systemCode" label="系统编码" required>
                <a-input v-model="formData.systemCode" placeholder="请输入系统编码"/>
              </a-form-item>
            </a-col>
            <a-col :span="12">
              <a-form-item field="databaseType" label="数据库类型">
                <a-select v-model="formData.databaseType" placeholder="请选择数据库类型">
                  <a-option value="ORACLE">Oracle</a-option>
                  <a-option value="MYSQL">MySQL</a-option>
                  <a-option value="POSTGRESQL">PostgreSQL</a-option>
                  <a-option value="SQLSERVER">SQL Server</a-option>
                  <a-option value="DM">达梦</a-option>
                </a-select>
              </a-form-item>
            </a-col>
          </a-row>
          <a-alert v-if="isDsCatalog" type="info" style="margin-top: 8px">
            DS数据源需要补全连接信息和采集配置，保存后来源将变更为手动配置。
          </a-alert>
        </a-form>

        <!-- 步骤2：连接配置 -->
        <a-form
            v-show="currentStep === 2"
            :model="formData"
            :rules="connectionRules"
            ref="connectionFormRef"
            layout="vertical"
        >
          <a-row :gutter="16">
            <a-col :span="12">
              <a-form-item field="host" label="主机地址">
                <a-input v-model="formData.host" placeholder="请输入主机地址"/>
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item field="port" label="端口">
                <a-input-number v-model="formData.port" placeholder="端口" :min="1" :max="65535" style="width: 100%"/>
              </a-form-item>
            </a-col>
            <a-col :span="6" v-if="isOracle">
              <a-form-item field="connectType" label="连接方式" required>
                <a-select v-model="formData.connectType" placeholder="请选择">
                  <a-option value="SID">SID</a-option>
                  <a-option value="SERVICE_NAME">SERVICE_NAME</a-option>
                </a-select>
              </a-form-item>
            </a-col>
          </a-row>
          <a-row :gutter="16">
            <a-col :span="12">
              <a-form-item field="route" label="路径（可选）">
                <a-input v-model="formData.route" placeholder="数据库路径/服务名"/>
              </a-form-item>
            </a-col>
            <a-col :span="12">
              <a-form-item field="sshHost" label="SSH主机（可选）">
                <a-select
                    v-model="formData.sshHost"
                    placeholder="请选择SSH代理主机"
                    allow-clear
                    allow-search
                >
                  <a-option v-for="host in sshHosts" :key="host" :value="host" :label="host"/>
                </a-select>
              </a-form-item>
            </a-col>
          </a-row>
          <a-row :gutter="16">
            <a-col :span="12">
              <a-form-item field="username" label="用户名">
                <a-input v-model="formData.username" placeholder="请输入用户名"/>
              </a-form-item>
            </a-col>
            <a-col :span="12">
              <a-form-item field="password" label="密码">
                <a-input-password v-model="formData.password" placeholder="请输入密码"/>
              </a-form-item>
            </a-col>
          </a-row>

          <!-- 连接测试 -->
          <a-divider>连接测试</a-divider>
          <div class="connection-test">
            <div class="test-item">
              <span class="test-label">服务器连接：</span>
              <span class="test-status" :class="serverTestStatus">
                <icon-loading v-if="serverTestStatus === 'loading'" spin/>
                <icon-check-circle-fill v-else-if="serverTestStatus === 'success'"/>
                <icon-close-circle-fill v-else-if="serverTestStatus === 'error'"/>
                <icon-minus-circle v-else/>
                {{ serverTestMessage }}
              </span>
              <a-button size="small" :loading="serverTestStatus === 'loading'" @click="testServer">
                测试
              </a-button>
            </div>
            <div class="test-item">
              <span class="test-label">JDBC连接：</span>
              <span class="test-status" :class="jdbcTestStatus">
                <icon-loading v-if="jdbcTestStatus === 'loading'" spin/>
                <icon-check-circle-fill v-else-if="jdbcTestStatus === 'success'"/>
                <icon-close-circle-fill v-else-if="jdbcTestStatus === 'error'"/>
                <icon-minus-circle v-else/>
                {{ jdbcTestMessage }}
              </span>
              <a-button size="small" :loading="jdbcTestStatus === 'loading'" @click="testJdbc">
                测试
              </a-button>
            </div>
            <div class="test-item">
              <span class="test-label">Doris连接：</span>
              <span class="test-status" :class="dorisTestStatus">
                <icon-loading v-if="dorisTestStatus === 'loading'" spin/>
                <icon-check-circle-fill v-else-if="dorisTestStatus === 'success'"/>
                <icon-close-circle-fill v-else-if="dorisTestStatus === 'error'"/>
                <icon-minus-circle v-else/>
                {{ dorisTestMessage }}
              </span>
              <a-button size="small" :loading="dorisTestStatus === 'loading'" @click="testDoris">
                测试
              </a-button>
            </div>
          </div>

          <template v-if="dsTables.length > 0">
            <div class="ds-tables-header">
              <span>DS关联表</span>
              <a-space>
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
                <a-button type="outline" size="small" :loading="dsSyncLoading" @click="handleSyncDs">
                  <icon-sync/>
                  同步DS
                </a-button>
              </a-space>
            </div>
            <a-table
                :data="dsTables"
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
          </template>
        </a-form>

        <!-- 步骤3：采集配置 -->
        <a-form
            v-show="currentStep === 3"
            :model="formData"
            ref="collectFormRef"
            layout="vertical"
        >
          <a-row :gutter="16">
            <a-col :span="12">
              <a-form-item field="collectFrequency" label="采集频率">
                <a-select v-model="formData.collectFrequency" placeholder="请选择采集频率">
                  <a-option value="ONCE">一次性</a-option>
                  <a-option value="MINUTE">每分钟</a-option>
                  <a-option value="HOUR">每小时</a-option>
                  <a-option value="DAY">每天</a-option>
                  <a-option value="WEEK">每周</a-option>
                  <a-option value="MONTH">每月</a-option>
                </a-select>
              </a-form-item>
            </a-col>
            <a-col :span="12">
              <a-form-item field="collectTimePoint" label="采集时间点">
                <a-input-number v-model="formData.collectTimePoint" placeholder="例如：0（每小时第0分钟）" :min="0" style="width: 100%"/>
              </a-form-item>
            </a-col>
          </a-row>
        </a-form>
      </div>

      <div class="form-actions">
        <a-space>
          <a-button @click="handleCancel">取消</a-button>
          <a-button v-if="currentStep > 1" @click="prevStep">上一步</a-button>
          <a-button v-if="currentStep < 3" type="primary" @click="nextStep">下一步</a-button>
          <a-button v-if="currentStep === 3" type="primary" :loading="submitLoading" @click="handleSubmit">
            {{ isEdit ? '保存' : '创建' }}
          </a-button>
        </a-space>
      </div>
    </a-card>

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
import {computed, onMounted, reactive, ref, watch} from 'vue'
import {useRoute, useRouter} from 'vue-router'
import type {FormInstance} from '@arco-design/web-vue'
import {Message} from '@arco-design/web-vue'
import {
  IconCheckCircle,
  IconCheckCircleFill,
  IconCloseCircleFill,
  IconEdit,
  IconLoading,
  IconMinusCircle,
  IconSync,
} from '@arco-design/web-vue/es/icon'
import {
  addCatalog,
  alignDsTransTableNames,
  getCatalog,
  getDsCatalog,
  getSshHosts,
  saveCatalog,
  syncDolphinScheduler,
  testDorisConnection,
  testJdbcConnection,
  testServerConnection,
  updateTableTransTableName,
} from '@/api/source'
import type {
  SourceCatalog,
  SourceCatalogDs,
  SourceCatalogDsTable,
  SourceCatalogDsTransTableName,
  SourceCatalogSaveVo
} from '@/types/source'

const router = useRouter()
const route = useRoute()

const isEdit = computed(() => !!route.params.catalogName)
const isOracle = computed(() => formData.databaseType === 'ORACLE')
const currentStep = ref(1)
const submitLoading = ref(false)
const isDsCatalog = ref(false)
const originalCatalogName = ref('')
const dsTables = ref<SourceCatalogDsTable[]>([])
const sshHosts = ref<string[]>([])
const loadingCatalog = ref(false)
const transTableNameModalVisible = ref(false)
const transTableNameInput = ref('')
const transTableNameSaving = ref(false)
const editingDsTable = ref<SourceCatalogDsTable | null>(null)
const transTableNameAligning = ref(false)
const dsSyncLoading = ref(false)
const transTableNameMismatchCount = computed(() => dsTables.value.filter(needsTransTableNameAlign).length)
const formTitle = computed(() => {
  if (!isEdit.value) {
    return '新增数据源'
  }
  return isDsCatalog.value ? '配置DS数据源' : '编辑数据源'
})
const canEditCatalogName = computed(() => !isEdit.value || isDsCatalog.value)

const basicFormRef = ref<FormInstance>()
const connectionFormRef = ref<FormInstance>()

// 表单数据
const formData = reactive<SourceCatalogSaveVo>({
  catalogName: '',
  dorisCatalog: '',
  systemCode: '',
  databaseType: 'ORACLE',
  connectType: 'SID',
  host: '',
  port: 1521,
  route: '',
  username: '',
  password: '',
  sshHost: '',
  collectFrequency: 'HOUR',
  collectTimePoint: 0,
})

// 表单校验规则
const basicRules = {
  catalogName: [{required: true, message: '请输入目录名称'}],
  dorisCatalog: [{required: true, message: '请输入Doris目录名称'}],
  systemCode: [{required: true, message: '请输入系统编码'}],
  databaseType: [{required: true, message: '请选择数据库类型'}],
}

const connectionRules = {
  host: [{required: true, message: '请输入主机地址'}],
  port: [{required: true, message: '请输入端口'}],
  databaseType: [{required: true, message: '请选择数据库类型'}],
  connectType: [{required: true, message: '请选择连接方式'}],
  username: [{required: true, message: '请输入用户名'}],
  password: [{required: true, message: '请输入密码'}],
}

// 连接测试状态
type TestStatus = 'idle' | 'loading' | 'success' | 'error'
const serverTestStatus = ref<TestStatus>('idle')
const serverTestMessage = ref('未测试')
const jdbcTestStatus = ref<TestStatus>('idle')
const jdbcTestMessage = ref('未测试')
const dorisTestStatus = ref<TestStatus>('idle')
const dorisTestMessage = ref('未测试')

onMounted(async () => {
  await fetchSshHosts()
  if (isEdit.value) {
    originalCatalogName.value = route.params.catalogName as string
    await loadCatalog()
  }
  if (formData.sshHost && !sshHosts.value.includes(formData.sshHost)) {
    sshHosts.value.unshift(formData.sshHost)
  }
})

async function fetchSshHosts() {
  try {
    sshHosts.value = await getSshHosts() as unknown as string[] || []
  } catch (error) {
    console.error('获取SSH主机列表失败:', error)
    sshHosts.value = []
  }
}

async function loadCatalog() {
  try {
    const catalog = await getCatalog(originalCatalogName.value) as unknown as SourceCatalog
    const catalogName = catalog.id?.catalogName || catalog.catalogName || originalCatalogName.value
    isDsCatalog.value = catalog.originType === 'SEATUNNEL'
    loadingCatalog.value = true
    formData.catalogName = catalogName
    formData.dorisCatalog = catalog.dorisCatalog || ''
    formData.systemCode = catalog.systemCode || ''
    formData.databaseType = catalog.databaseType || 'ORACLE'
    formData.connectType = catalog.connectType || 'SID'
    formData.host = catalog.host || ''
    formData.port = catalog.port || 0
    formData.route = catalog.route || ''
    formData.username = catalog.username || ''
    formData.password = catalog.password || ''
    formData.sshHost = catalog.sshHost || ''
    formData.collectFrequency = catalog.collectFrequency || 'HOUR'
    formData.collectTimePoint = catalog.collectTimePoint ?? 0
    loadingCatalog.value = false
  } catch (error) {
    console.error('加载数据源失败:', error)
  }
  await fetchDsTables()
}

async function fetchDsTables() {
  try {
    const dsInfo = await getDsCatalog(originalCatalogName.value) as unknown as SourceCatalogDs
    dsTables.value = dsInfo.tables || []
  } catch (error) {
    dsTables.value = []
  }
}

async function handleSyncDs() {
  dsSyncLoading.value = true
  try {
    await syncDolphinScheduler()
    await fetchDsTables()
    Message.success('DS同步完成')
  } catch (error) {
    console.error('DS同步失败:', error)
  } finally {
    dsSyncLoading.value = false
  }
}

// 监听数据库类型变化，自动设置连接方式
watch(() => formData.databaseType, (newType) => {
  if (loadingCatalog.value) return
  if (newType === 'ORACLE') {
    formData.connectType = 'SID'
  } else if (!formData.connectType || formData.connectType === 'SID' || formData.connectType === 'SERVICE_NAME') {
    formData.connectType = 'DIRECT'
  }
})

function testPayload(): SourceCatalogSaveVo {
  return {
    ...formData,
    catalogName: originalCatalogName.value || formData.catalogName,
    needStore: false,
  }
}

// 测试服务器连接
async function testServer() {
  serverTestStatus.value = 'loading'
  serverTestMessage.value = '测试中...'
  try {
    const startTime = Date.now()
    await testServerConnection(testPayload())
    const duration = Date.now() - startTime
    serverTestStatus.value = 'success'
    serverTestMessage.value = `连接成功 (${duration}ms)`
  } catch (error) {
    serverTestStatus.value = 'error'
    serverTestMessage.value = '连接失败'
  }
}

// 测试JDBC连接
async function testJdbc() {
  jdbcTestStatus.value = 'loading'
  jdbcTestMessage.value = '测试中...'
  try {
    const startTime = Date.now()
    await testJdbcConnection(testPayload())
    const duration = Date.now() - startTime
    jdbcTestStatus.value = 'success'
    jdbcTestMessage.value = `连接成功 (${duration}ms)`
  } catch (error) {
    jdbcTestStatus.value = 'error'
    jdbcTestMessage.value = '连接失败'
  }
}

// 测试Doris连接
async function testDoris() {
  dorisTestStatus.value = 'loading'
  dorisTestMessage.value = '测试中...'
  try {
    const startTime = Date.now()
    await testDorisConnection(testPayload())
    const duration = Date.now() - startTime
    dorisTestStatus.value = 'success'
    dorisTestMessage.value = `连接成功 (${duration}ms)`
  } catch (error) {
    dorisTestStatus.value = 'error'
    dorisTestMessage.value = '连接失败'
  }
}

// 上一步
function prevStep() {
  if (currentStep.value > 1) {
    currentStep.value--
  }
}

// 下一步
async function nextStep() {
  if (currentStep.value === 1) {
    const valid = await basicFormRef.value?.validate()
    if (!valid) {
      currentStep.value = 2
    }
  } else if (currentStep.value === 2) {
    const valid = await connectionFormRef.value?.validate()
    if (!valid) {
      currentStep.value = 3
    }
  }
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

async function handleAlignTransTableNames() {
  if (transTableNameMismatchCount.value === 0) {
    Message.info('没有需要对齐的转换表名')
    return
  }
  transTableNameAligning.value = true
  try {
    const result = await alignDsTransTableNames(originalCatalogName.value) as unknown as SourceCatalogDsTransTableName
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
    await fetchDsTables()
  } catch (error) {
    console.error('对齐转换表名失败:', error)
  } finally {
    transTableNameAligning.value = false
  }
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
    await updateTableTransTableName(originalCatalogName.value,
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

// 取消
function handleCancel() {
  router.push('/source')
}

// 提交
async function handleSubmit() {
  submitLoading.value = true
  try {
    const submitData: SourceCatalogSaveVo = {
      ...formData,
      catalogName: originalCatalogName.value || formData.catalogName,
      needStore: true,
    }
    if (isDsCatalog.value && formData.catalogName !== originalCatalogName.value) {
      submitData.newCatalogName = formData.catalogName
    }
    if (isEdit.value) {
      await saveCatalog(submitData)
      Message.success('保存成功')
    } else {
      await addCatalog(submitData)
      Message.success('创建成功')
    }
    router.push('/source')
  } catch (error) {
    console.error('提交失败:', error)
  } finally {
    submitLoading.value = false
  }
}
</script>

<style scoped>
.catalog-form-page {
  max-width: 900px;
  margin: 0 auto;
}

.steps {
  margin-bottom: 32px;
}

.form-content {
  min-height: 300px;
}

.form-actions {
  margin-top: 24px;
  padding-top: 16px;
  border-top: 1px solid var(--color-border);
  display: flex;
  justify-content: flex-end;
}

.ds-tables-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin: 16px 0 12px;
  font-weight: 600;
  font-size: 14px;
}

.connection-test {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.test-item {
  display: flex;
  align-items: center;
  gap: 12px;
}

.test-label {
  width: 100px;
  text-align: right;
  color: var(--color-text-2);
}

.test-status {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 8px;
}

.test-status.idle {
  color: var(--color-text-3);
}

.test-status.loading {
  color: rgb(var(--arcoblue-6));
}

.test-status.success {
  color: rgb(var(--green-6));
}

.test-status.error {
  color: rgb(var(--red-6));
}

.trans-table-mismatch {
  color: rgb(var(--red-6));
  font-weight: 600;
  background: rgb(var(--red-1));
  padding: 0 4px;
  border-radius: 2px;
}
</style>
