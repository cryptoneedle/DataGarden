<template>
  <div class="catalog-form-page">
    <a-card :title="isEdit ? '编辑数据源' : '新增数据源'">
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
              <a-form-item field="catalogName" label="目录名称" :disabled="isEdit">
                <a-input v-model="formData.catalogName" placeholder="请输入目录名称" :disabled="isEdit"/>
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
                </a-select>
              </a-form-item>
            </a-col>
          </a-row>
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
                <a-input v-model="formData.sshHost" placeholder="SSH代理主机地址"/>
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
  </div>
</template>

<script setup lang="ts">
import {computed, onMounted, reactive, ref, watch} from 'vue'
import {useRoute, useRouter} from 'vue-router'
import type {FormInstance} from '@arco-design/web-vue'
import {Message} from '@arco-design/web-vue'
import {IconCheckCircleFill, IconCloseCircleFill, IconLoading, IconMinusCircle,} from '@arco-design/web-vue/es/icon'
import {addCatalog, saveCatalog, testDorisConnection, testJdbcConnection, testServerConnection,} from '@/api/source'
import type {SourceCatalogSaveVo} from '@/types/source'

const router = useRouter()
const route = useRoute()

const isEdit = computed(() => !!route.params.catalogName)
const isOracle = computed(() => formData.databaseType === 'ORACLE')
const currentStep = ref(1)
const submitLoading = ref(false)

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

onMounted(() => {
  if (isEdit.value) {
    // 编辑模式：加载数据
    formData.catalogName = route.params.catalogName as string
    // TODO: 从API加载数据源详情
  }
})

// 监听数据库类型变化，自动设置连接方式
watch(() => formData.databaseType, (newType) => {
  if (newType === 'ORACLE') {
    formData.connectType = 'SID'
  } else {
    formData.connectType = 'DIRECT'
  }
}, {immediate: true})

// 测试服务器连接
async function testServer() {
  serverTestStatus.value = 'loading'
  serverTestMessage.value = '测试中...'
  try {
    const startTime = Date.now()
    await testServerConnection({...formData, needStore: false})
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
    await testJdbcConnection({...formData, needStore: false})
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
    await testDorisConnection({...formData, needStore: false})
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

// 取消
function handleCancel() {
  router.push('/source')
}

// 提交
async function handleSubmit() {
  submitLoading.value = true
  try {
    const submitData = {...formData, needStore: true}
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
  max-width: 800px;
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
</style>