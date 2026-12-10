import request from './request'
import type {DorisCatalog, DorisDatabase, DorisTable} from '@/types/doris'

// 同步Doris目录
export function syncDorisCatalog() {
    return request.post<DorisCatalog[]>('/doris/catalog/sync')
}

// 同步Doris数据库
export function syncDorisDatabase(databaseName: string) {
    return request.post<DorisDatabase>(`/doris/catalog/database/${databaseName}/sync`)
}

// 同步Doris表
export function syncDorisTable(databaseName: string, tableName: string) {
    return request.post<DorisTable>(`/doris/catalog/database/${databaseName}/table/${tableName}/sync`)
}

// 获取表血缘数据
export function getTableDataLingage(databaseName: string, tableName: string): Promise<any> {
    return request.post<any>(`/doris/catalog/database/${databaseName}/table/${tableName}/lineage`)
}