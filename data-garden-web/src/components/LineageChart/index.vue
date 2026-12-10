<template>
  <div class="lineage-page">
    <a-card :title="`表血缘 - ${databaseName}.${tableName}`" class="full-height">
      <template #extra>
        <a-button @click="router.back()">返回</a-button>
      </template>
      <div ref="chartRef" class="chart-container"></div>
    </a-card>
  </div>
</template>

<script setup lang="ts">
import {onMounted, onUnmounted, ref} from 'vue'
import {useRoute, useRouter} from 'vue-router'
import {getTableDataLingage} from '@/api/doris'
import {Message} from '@arco-design/web-vue'
import * as echarts from 'echarts'

const route = useRoute()
const router = useRouter()

const databaseName = route.params.databaseName as string
const tableName = route.params.tableName as string

const chartRef = ref<HTMLElement | null>(null)
let chartInstance: echarts.ECharts | null = null

const initChart = async () => {
  if (!chartRef.value) return

  chartInstance = echarts.init(chartRef.value)
  chartInstance.showLoading()

  try {
    const res = await getTableDataLingage(databaseName, tableName)
    const data = res.data || []

    const nodesMap = new Map<string, any>()
    const linksMap = new Map<string, any>()

    data.forEach((row: any) => {
      const n = row.n
      const m = row.m
      const o = row.o

      if (n) {
        const nId = `Table_${n.fullName}`
        nodesMap.set(nId, {
          id: nId,
          name: n.tableName,
          fullName: n.fullName,
          category: 0,
          symbolSize: 60,
        })
      }

      if (m) {
        const mId = `Table_${m.fullName}`
        nodesMap.set(mId, {
          id: mId,
          name: m.tableName,
          fullName: m.fullName,
          category: 0,
          symbolSize: 60,
        })

        if (n) {
          const linkId = `${n.fullName}->${m.fullName}`
          linksMap.set(linkId, {
            source: `Table_${n.fullName}`,
            target: `Table_${m.fullName}`,
          })
        }
      }

      if (o) {
        const oId = `Column_${o.fullName}`
        nodesMap.set(oId, {
          id: oId,
          name: o.columnName,
          fullName: o.fullName,
          category: 1,
          symbolSize: 40,
        })

        if (m) {
          const linkId = `${m.fullName}->${o.fullName}`
          linksMap.set(linkId, {
            source: `Table_${m.fullName}`,
            target: `Column_${o.fullName}`,
          })
        }
      }
    })

    const nodes = Array.from(nodesMap.values())
    const links = Array.from(linksMap.values())

    const option = {
      tooltip: {
        formatter: function (params: any) {
          if (params.dataType === 'node') {
            return `节点类型: ${params.data.category === 0 ? '表 (Table)' : '字段 (Column)'}<br/>全名: ${params.data.fullName}`
          }
          return ''
        }
      },
      legend: {
        data: ['Table', 'Column']
      },
      series: [
        {
          type: 'graph',
          layout: 'force',
          data: nodes,
          links: links,
          categories: [
            {name: 'Table', itemStyle: {color: '#165DFF'}},
            {name: 'Column', itemStyle: {color: '#00B42A'}}
          ],
          roam: true,
          label: {
            show: true,
            position: 'right',
            formatter: '{b}'
          },
          force: {
            repulsion: 300,
            edgeLength: 100
          },
          edgeSymbol: ['circle', 'arrow'],
          edgeSymbolSize: [4, 10],
          lineStyle: {
            color: '#999',
            curveness: 0.2
          }
        }
      ]
    }

    chartInstance.setOption(option)
  } catch (error) {
    Message.error('获取血缘关系失败')
    console.error(error)
  } finally {
    chartInstance.hideLoading()
  }
}

onMounted(() => {
  initChart()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  if (chartInstance) {
    chartInstance.dispose()
  }
  window.removeEventListener('resize', handleResize)
})

const handleResize = () => {
  if (chartInstance) {
    chartInstance.resize()
  }
}
</script>

<style scoped>
.lineage-page {
  height: 100%;
  padding: 16px;
}

.full-height {
  height: calc(100vh - 100px);
  display: flex;
  flex-direction: column;
}

:deep(.arco-card-body) {
  flex: 1;
  padding: 0;
}

.chart-container {
  width: 100%;
  height: 100%;
  min-height: 600px;
}
</style>