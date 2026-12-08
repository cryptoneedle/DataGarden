<template>
  <div class="column-detail">
    <div class="detail-header">
      <h3>{{ columnName }}</h3>
    </div>

    <a-descriptions :column="2" bordered>
      <a-descriptions-item label="字段名">{{ columnName }}</a-descriptions-item>
      <a-descriptions-item label="所属表">{{ tableName }}</a-descriptions-item>
      <a-descriptions-item label="所属数据库">{{ databaseName }}</a-descriptions-item>
      <a-descriptions-item label="所属目录">{{ catalogName }}</a-descriptions-item>
    </a-descriptions>

    <div v-if="columnInfo" class="section">
      <h4>字段详情</h4>
      <a-descriptions :column="2" bordered>
        <a-descriptions-item label="说明">{{ columnInfo.comment || '-' }}</a-descriptions-item>
        <a-descriptions-item label="数据类型">{{ columnInfo.dataTypeFormat }}</a-descriptions-item>
        <a-descriptions-item label="转换后类型">
          <a-tag v-if="columnInfo.transDataType" color="green">{{ columnInfo.transDataTypeFormat }}</a-tag>
          <span v-else>-</span>
        </a-descriptions-item>
        <a-descriptions-item label="是否非空">
          <a-tag :color="columnInfo.notNull ? 'green' : 'default'">{{ columnInfo.notNull ? '是' : '否' }}</a-tag>
        </a-descriptions-item>
        <a-descriptions-item label="字段长度">{{ columnInfo.length || '-' }}</a-descriptions-item>
        <a-descriptions-item label="精度">{{ columnInfo.precision || '-' }}</a-descriptions-item>
        <a-descriptions-item label="标度">{{ columnInfo.scale || '-' }}</a-descriptions-item>
        <a-descriptions-item label="状态">
          <a-badge :status="columnInfo.enabled ? 'success' : 'default'" :text="columnInfo.enabled ? '启用' : '禁用'"/>
        </a-descriptions-item>
      </a-descriptions>
    </div>

    <div v-if="columnInfo" class="section">
      <h4>统计信息</h4>
      <a-descriptions :column="2" bordered>
        <a-descriptions-item label="数据量">{{ columnInfo.rowNum || '-' }}</a-descriptions-item>
        <a-descriptions-item label="采样数据量">{{ columnInfo.sampleNum || '-' }}</a-descriptions-item>
        <a-descriptions-item label="采样率">{{ columnInfo.sampleRate ? (columnInfo.sampleRate * 100).toFixed(2) + '%' : '-' }}</a-descriptions-item>
        <a-descriptions-item label="空值数量">{{ columnInfo.nullNum ?? '-' }}</a-descriptions-item>
        <a-descriptions-item label="基数(去重)">{{ columnInfo.distinctNum ?? '-' }}</a-descriptions-item>
        <a-descriptions-item label="数据密度">{{ columnInfo.density || '-' }}</a-descriptions-item>
        <a-descriptions-item label="最小值">{{ columnInfo.minValue || '-' }}</a-descriptions-item>
        <a-descriptions-item label="最大值">{{ columnInfo.maxValue || '-' }}</a-descriptions-item>
        <a-descriptions-item label="平均字节数">{{ columnInfo.avgColumnBytes ? columnInfo.avgColumnBytes + ' Bytes' : '-' }}</a-descriptions-item>
        <a-descriptions-item label="预估占用空间">{{ columnInfo.storageFormat || '-' }}</a-descriptions-item>
      </a-descriptions>
    </div>
  </div>
</template>

<script setup lang="ts">
import {computed, onMounted, watch} from 'vue'
import {useSourceStore} from '@/stores/source'
import type {SourceColumn} from '@/types/source'

const props = defineProps<{
  catalogName: string
  databaseName: string
  tableName: string
  columnName: string
}>()

const sourceStore = useSourceStore()

const columnInfo = computed<SourceColumn | undefined>(() => {
  return sourceStore.columnList.find(c => c.id?.columnName === props.columnName)
})

onMounted(() => {
  loadData()
})

watch([() => props.catalogName, () => props.databaseName, () => props.tableName], () => {
  loadData()
})

async function loadData() {
  if (props.catalogName && props.databaseName && props.tableName) {
    // 如果列表为空，加载列数据
    if (sourceStore.columnList.length === 0) {
      await sourceStore.fetchColumns(props.catalogName, props.databaseName, props.tableName)
    }
  }
}
</script>

<style scoped>
.column-detail {
  padding: 20px;
}

.detail-header {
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