<template>
  <div class="data-source-tree">
    <div class="tree-header">
      <a-input-search
          v-model="searchValue"
          placeholder="搜索数据源"
          allow-clear
      />
    </div>
    <div class="tree-content">
      <a-spin :loading="loading" style="width: 100%">
        <a-tree
            v-if="filteredTreeData.length > 0"
            :data="filteredTreeData"
            :selected-keys="selectedKeys"
            :expanded-keys="expandedKeys"
            :field-names="{ key: 'key', title: 'title', children: 'children' }"
            block-node
            show-line
            @select="handleSelect"
            @expand="handleExpand"
        >
          <template #title="nodeData">
            <a-dropdown trigger="contextMenu" @select="(key: string) => handleContextMenu(key, nodeData)">
              <div class="tree-node" @click.stop="handleNodeClick(nodeData)">
                <span class="node-icon">
                  <icon-storage v-if="nodeData.nodeType === 'CATALOG'" :style="{ color: getNodeColor(nodeData) }"/>
                  <icon-cloud v-else-if="nodeData.nodeType === 'DS_CATALOG'" :style="{ color: getNodeColor(nodeData) }"/>
                  <icon-folder v-else-if="nodeData.nodeType === 'DATABASE'" :style="{ color: getNodeColor(nodeData) }"/>
                  <icon-file v-else-if="nodeData.nodeType === 'TABLE'" :style="{ color: getNodeColor(nodeData) }"/>
                  <icon-code v-else :style="{ color: getNodeColor(nodeData) }"/>
                </span>
                <span
                    class="node-title"
                    :class="{
                    disabled: !nodeData.enabled && nodeData.nodeType !== 'DS_CATALOG',
                    'no-dimension': nodeData.nodeType === 'TABLE' && !nodeData.activeDimensionName
                  }"
                >
                  {{ nodeData.title }}
                </span>
                <span v-if="nodeData.databaseType" class="node-tag">
                  <a-tag size="small" color="arcoblue">{{ nodeData.databaseType }}</a-tag>
                </span>
                <span v-if="nodeData.nodeType === 'DS_CATALOG'" class="node-tag">
                  <a-tag size="small" color="purple">DS</a-tag>
                </span>
              </div>
              <template #content>
                <a-doption v-if="nodeData.nodeType !== 'DS_CATALOG'" value="sync">
                  <icon-sync/>
                  同步
                </a-doption>
                <a-doption
                    v-if="nodeData.nodeType !== 'COLUMN' && nodeData.nodeType !== 'DS_CATALOG'"
                    :value="nodeData.enabled ? 'disable' : 'enable'"
                >
                  <icon-check-circle v-if="!nodeData.enabled"/>
                  <icon-close-circle v-else/>
                  {{ nodeData.enabled ? '禁用' : '启用' }}
                </a-doption>
                <a-doption v-if="nodeData.nodeType === 'CATALOG'" value="edit">
                  <icon-edit/>
                  编辑
                </a-doption>
                <a-doption v-if="nodeData.nodeType === 'DS_CATALOG'" value="configure">
                  <icon-settings/>
                  配置数据源
                </a-doption>
              </template>
            </a-dropdown>
          </template>
        </a-tree>
        <a-empty v-else description="暂无数据源"/>
      </a-spin>
    </div>
  </div>
</template>

<script setup lang="ts">
import {computed, ref, watch} from 'vue'
import {
  IconCheckCircle,
  IconCloud,
  IconCloseCircle,
  IconCode,
  IconEdit,
  IconFile,
  IconFolder,
  IconSettings,
  IconStorage,
  IconSync,
} from '@arco-design/web-vue/es/icon'
import type {SourceTreeDto, TreeNode} from '@/types/source'

interface Props {
  treeData: TreeNode[]
  loading?: boolean
  selectedKeys?: string[]
  expandedKeys?: string[]
}

const props = withDefaults(defineProps<Props>(), {
  loading: false,
  selectedKeys: () => [],
  expandedKeys: () => [],
})

const emit = defineEmits<{
  (e: 'select', node: SourceTreeDto | null): void
  (e: 'sync', node: SourceTreeDto): void
  (e: 'toggle-enabled', node: SourceTreeDto, enabled: boolean): void
  (e: 'edit', node: SourceTreeDto): void
  (e: 'configure', node: SourceTreeDto): void
  (e: 'update:selectedKeys', keys: string[]): void
  (e: 'update:expandedKeys', keys: string[]): void
}>()

const searchValue = ref('')
const selectedKeys = ref<string[]>(props.selectedKeys)
const expandedKeys = ref<string[]>(props.expandedKeys)

// 监听外部传入的选中keys
watch(() => props.selectedKeys, (val) => {
  selectedKeys.value = val
})

watch(() => props.expandedKeys, (val) => {
  expandedKeys.value = val
})

// 过滤树形数据
const filteredTreeData = computed(() => {
  if (!searchValue.value) {
    return props.treeData
  }
  return filterTree(props.treeData, searchValue.value.toLowerCase())
})

function filterTree(data: TreeNode[], keyword: string): TreeNode[] {
  const result: TreeNode[] = []
  for (const node of data) {
    if (node.title.toLowerCase().includes(keyword)) {
      result.push(node)
    } else if (node.children) {
      const children = filterTree(node.children, keyword)
      if (children.length > 0) {
        result.push({...node, children})
      }
    }
  }
  return result
}

// 获取节点颜色
function getNodeColor(node: TreeNode): string {
  if (node.nodeType === 'DS_CATALOG') {
    return 'rgb(var(--purple-6))'
  }
  if (!node.enabled) {
    return 'var(--color-text-4)'
  }
  switch (node.nodeType) {
    case 'CATALOG':
      return 'rgb(var(--arcoblue-6))'
    case 'DATABASE':
      return 'rgb(var(--green-6))'
    case 'TABLE':
      return 'rgb(var(--orange-6))'
    default:
      return 'rgb(var(--purple-6))'
  }
}

// 选择节点
function handleSelect(keys: string[], data: { node?: TreeNode }) {
  selectedKeys.value = keys
  emit('update:selectedKeys', keys)
  if (data.node) {
    emit('select', data.node as SourceTreeDto)
  } else {
    emit('select', null)
  }
}

// 点击节点名称直接选中
function handleNodeClick(node: TreeNode) {
  selectedKeys.value = [node.key]
  emit('update:selectedKeys', [node.key])
  emit('select', node as SourceTreeDto)
}

// 展开/收起
function handleExpand(keys: string[]) {
  expandedKeys.value = keys
  emit('update:expandedKeys', keys)
}

// 右键菜单
function handleContextMenu(action: string, node: TreeNode) {
  switch (action) {
    case 'sync':
      emit('sync', node as SourceTreeDto)
      break
    case 'enable':
      emit('toggle-enabled', node as SourceTreeDto, true)
      break
    case 'disable':
      emit('toggle-enabled', node as SourceTreeDto, false)
      break
    case 'edit':
      emit('edit', node as SourceTreeDto)
      break
    case 'configure':
      emit('configure', node as SourceTreeDto)
      break
  }
}
</script>

<style scoped>
.data-source-tree {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.tree-header {
  padding: 12px;
  border-bottom: 1px solid var(--color-border);
}

.tree-content {
  flex: 1;
  overflow: auto;
  padding: 8px;
}

.tree-node {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 2px 0;
}

.node-icon {
  display: flex;
  align-items: center;
}

.node-title {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.node-title.disabled {
  color: var(--color-text-4);
}

.node-title.no-dimension {
  color: rgb(var(--red-6));
}

.node-tag {
  flex-shrink: 0;
}
</style>