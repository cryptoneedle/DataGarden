import {defineStore} from 'pinia'
import {ref} from 'vue'
import type {DorisCatalog, DorisDatabase, DorisTable} from '@/types/doris'
import {syncDorisCatalog as syncDorisCatalogApi, syncDorisDatabase as syncDorisDatabaseApi, syncDorisTable as syncDorisTableApi,} from '@/api/doris'

export const useDorisStore = defineStore('doris', () => {
    // 数据
    const catalogList = ref<DorisCatalog[]>([])
    const databaseList = ref<DorisDatabase[]>([])
    const tableList = ref<DorisTable[]>([])
    const currentTable = ref<DorisTable | null>(null)

    // 加载状态
    const loading = ref(false)

    // 同步Doris目录
    async function syncCatalog() {
        loading.value = true
        try {
            const data = await syncDorisCatalogApi() as unknown as DorisCatalog[]
            catalogList.value = data || []
        } catch (error) {
            console.error('同步Doris目录失败:', error)
        } finally {
            loading.value = false
        }
    }

    // 同步Doris数据库
    async function syncDatabase(databaseName: string) {
        loading.value = true
        try {
            const data = await syncDorisDatabaseApi(databaseName) as unknown as DorisDatabase
            // 更新列表中的数据库
            const index = databaseList.value.findIndex(db => db.databaseName === databaseName)
            if (index >= 0) {
                databaseList.value[index] = data
            } else {
                databaseList.value.push(data)
            }
        } catch (error) {
            console.error('同步Doris数据库失败:', error)
        } finally {
            loading.value = false
        }
    }

    // 同步Doris表
    async function syncTable(databaseName: string, tableName: string) {
        loading.value = true
        try {
            const data = await syncDorisTableApi(databaseName, tableName) as unknown as DorisTable
            currentTable.value = data
            // 更新列表中的表
            const index = tableList.value.findIndex(t => t.databaseName === databaseName && t.tableName === tableName)
            if (index >= 0) {
                tableList.value[index] = data
            } else {
                tableList.value.push(data)
            }
        } catch (error) {
            console.error('同步Doris表失败:', error)
        } finally {
            loading.value = false
        }
    }

    // 清除缓存
    function clearCache() {
        catalogList.value = []
        databaseList.value = []
        tableList.value = []
        currentTable.value = null
    }

    return {
        // state
        catalogList,
        databaseList,
        tableList,
        currentTable,
        loading,
        // actions
        syncCatalog,
        syncDatabase,
        syncTable,
        clearCache,
    }
})