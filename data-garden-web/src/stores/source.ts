import {defineStore} from 'pinia'
import {computed, ref} from 'vue'
import {Message} from '@arco-design/web-vue'
import type {SourceColumn, SourceDatabase, SourceDimension, SourceTable, SourceTreeDto, TreeNode,} from '@/types/source'
import {
    getCatalogTree,
    getColumns,
    getDatabases,
    getDimensions,
    getTables,
    syncCatalog as syncCatalogApi,
    syncDatabase as syncDatabaseApi,
    syncTable as syncTableApi,
    toggleCatalogEnabled as toggleCatalogEnabledApi,
    toggleDatabaseEnabled as toggleDatabaseEnabledApi,
    toggleTableEnabled as toggleTableEnabledApi,
} from '@/api/source'

export const useSourceStore = defineStore('source', () => {
    // 树形数据
    const treeData = ref<SourceTreeDto[]>([])
    const treeLoading = ref(false)

    // 当前选中节点
    const selectedNode = ref<SourceTreeDto | null>(null)
    const selectedKeys = ref<string[]>([])
    const expandedKeys = ref<string[]>([])

    // 列表缓存
    const databaseList = ref<SourceDatabase[]>([])
    const tableList = ref<SourceTable[]>([])
    const columnList = ref<SourceColumn[]>([])
    const dimensionList = ref<SourceDimension[]>([])

    // 加载状态
    const listLoading = ref(false)

    // 将后端返回的树形数据转换为组件需要的格式
    function convertToTreeNode(item: SourceTreeDto): TreeNode {
        return {
            ...item,
            key: item.id,
            title: item.name,
            isLeaf: item.nodeType === 'COLUMN' || !item.children || item.children.length === 0,
            children: item.children?.map(child => convertToTreeNode(child)),
        }
    }

    // 后端返回的已经是树形结构，直接转换格式
    const treeNodes = computed<TreeNode[]>(() => {
        return treeData.value.map(item => convertToTreeNode(item))
    })

    // 构建id到节点的映射（用于通过parentId查找父节点）
    const nodeMap = computed<Map<string, SourceTreeDto>>(() => {
        const map = new Map<string, SourceTreeDto>()

        function traverse(nodes: SourceTreeDto[]) {
            for (const node of nodes) {
                map.set(node.id, node)
                if (node.children) {
                    traverse(node.children)
                }
            }
        }

        traverse(treeData.value)
        return map
    })

    // 获取当前节点类型
    const currentNodeType = computed(() => selectedNode.value?.nodeType || null)

    // 获取树形数据
    async function fetchTreeData() {
        treeLoading.value = true
        try {
            const data = await getCatalogTree() as unknown as SourceTreeDto[]
            treeData.value = data || []
        } catch (error) {
            console.error('获取树形数据失败:', error)
            treeData.value = []
        } finally {
            treeLoading.value = false
        }
    }

    // 选择节点
    function selectNode(node: SourceTreeDto | null) {
        selectedNode.value = node
        if (node) {
            selectedKeys.value = [node.id]
        } else {
            selectedKeys.value = []
        }
    }

    // 根据节点获取其路径信息（通过parentId链向上查找，返回name而非id）
    function getNodePath(node: SourceTreeDto | null): { catalogName?: string; databaseName?: string; tableName?: string } {
        if (!node) return {}

        const result: { catalogName?: string; databaseName?: string; tableName?: string } = {}

        if (node.nodeType === 'CATALOG' || node.nodeType === 'DS_CATALOG') {
            result.catalogName = node.name
        } else if (node.nodeType === 'DATABASE') {
            result.databaseName = node.name
            // 查找父节点（Catalog）的 name
            if (node.parentId) {
                const catalogNode = nodeMap.value.get(node.parentId)
                result.catalogName = catalogNode?.name || undefined
            }
        } else if (node.nodeType === 'TABLE') {
            result.tableName = node.name
            // 查找父节点（Database）的 name
            if (node.parentId) {
                const dbNode = nodeMap.value.get(node.parentId)
                result.databaseName = dbNode?.name || undefined
                // 查找 Database 的父节点（Catalog）的 name
                if (dbNode?.parentId) {
                    const catalogNode = nodeMap.value.get(dbNode.parentId)
                    result.catalogName = catalogNode?.name || undefined
                }
            }
        } else if (node.nodeType === 'COLUMN') {
            // Column 的 parentId 是 Table
            if (node.parentId) {
                const tableNode = nodeMap.value.get(node.parentId)
                result.tableName = tableNode?.name || undefined
                if (tableNode?.parentId) {
                    const dbNode = nodeMap.value.get(tableNode.parentId)
                    result.databaseName = dbNode?.name || undefined
                    if (dbNode?.parentId) {
                        const catalogNode = nodeMap.value.get(dbNode.parentId)
                        result.catalogName = catalogNode?.name || undefined
                    }
                }
            }
        }

        return result
    }

    // 兼容旧的parseNodePath（已废弃，使用getNodePath代替）
    function parseNodePath(nodeId: string): { catalogName?: string; databaseName?: string; tableName?: string } {
        const node = nodeMap.value.get(nodeId)
        return getNodePath(node || null)
    }

    // 获取数据库列表
    async function fetchDatabases(catalogName: string) {
        listLoading.value = true
        try {
            const data = await getDatabases(catalogName) as unknown as SourceDatabase[]
            databaseList.value = data || []
        } catch (error) {
            console.error('获取数据库列表失败:', error)
            databaseList.value = []
        } finally {
            listLoading.value = false
        }
    }

    // 获取表列表
    async function fetchTables(catalogName: string, databaseName: string) {
        listLoading.value = true
        try {
            const data = await getTables(catalogName, databaseName) as unknown as SourceTable[]
            tableList.value = data || []
        } catch (error) {
            console.error('获取表列表失败:', error)
            tableList.value = []
        } finally {
            listLoading.value = false
        }
    }

    // 获取字段列表
    async function fetchColumns(catalogName: string, databaseName: string, tableName: string) {
        listLoading.value = true
        try {
            const data = await getColumns(catalogName, databaseName, tableName) as unknown as SourceColumn[]
            columnList.value = data || []
        } catch (error) {
            console.error('获取字段列表失败:', error)
            columnList.value = []
        } finally {
            listLoading.value = false
        }
    }

    // 获取维度列表
    async function fetchDimensions(catalogName: string, databaseName: string, tableName: string) {
        try {
            const data = await getDimensions(catalogName, databaseName, tableName) as unknown as SourceDimension[]
            dimensionList.value = data || []
        } catch (error) {
            console.error('获取维度列表失败:', error)
            dimensionList.value = []
        }
    }

    // 同步目录
    async function syncCatalog(catalogName: string) {
        await syncCatalogApi(catalogName)
        Message.success('数据源同步已在后台执行,请稍后刷新查看结果')
        // 延迟刷新,给后台一些处理时间
        setTimeout(() => {
            fetchTreeData()
        }, 2000)
    }

    // 同步数据库
    async function syncDatabase(catalogName: string, databaseName: string) {
        await syncDatabaseApi(catalogName, databaseName)
        Message.success('数据库同步已在后台执行,请稍后刷新查看结果')
        setTimeout(() => {
            fetchDatabases(catalogName)
        }, 2000)
    }

    // 同步表
    async function syncTable(catalogName: string, databaseName: string, tableName: string) {
        await syncTableApi(catalogName, databaseName, tableName)
        Message.success('表同步已在后台执行,请稍后刷新查看结果')
        setTimeout(() => {
            fetchTables(catalogName, databaseName)
        }, 2000)
    }

    // 切换数据库启用状态
    async function toggleDatabaseEnabled(catalogName: string, databaseName: string, enabled: boolean) {
        await toggleDatabaseEnabledApi(catalogName, databaseName, enabled)
        await fetchDatabases(catalogName)
    }

    // 切换表启用状态
    async function toggleTableEnabled(catalogName: string, databaseName: string, tableName: string, enabled: boolean) {
        await toggleTableEnabledApi(catalogName, databaseName, tableName, enabled)
        await fetchTables(catalogName, databaseName)
    }

    // 切换目录启用状态
    async function toggleCatalogEnabled(catalogName: string, enabled: boolean) {
        await toggleCatalogEnabledApi(catalogName, enabled)
    }

    // 清除缓存
    function clearCache() {
        databaseList.value = []
        tableList.value = []
        columnList.value = []
        dimensionList.value = []
    }

    return {
        // state
        treeData,
        treeLoading,
        selectedNode,
        selectedKeys,
        expandedKeys,
        databaseList,
        tableList,
        columnList,
        dimensionList,
        listLoading,
        // getters
        treeNodes,
        nodeMap,
        currentNodeType,
        // actions
        fetchTreeData,
        selectNode,
        getNodePath,
        parseNodePath,
        fetchDatabases,
        fetchTables,
        fetchColumns,
        fetchDimensions,
        syncCatalog,
        syncDatabase,
        syncTable,
        toggleCatalogEnabled,
        toggleDatabaseEnabled,
        toggleTableEnabled,
        clearCache,
    }
})