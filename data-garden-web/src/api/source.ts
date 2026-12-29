import request from './request'
import type {
    SourceCatalog,
    SourceCatalogDs,
    SourceCatalogDsEnable,
    SourceCatalogDsTransTableName,
    SourceCatalogSaveVo,
    SourceColumn,
    SourceColumnAlterCommentVo,
    SourceDatabase,
    SourceDimension,
    SourceTable,
    SourceTableAlterCommentVo,
    SourceTreeDto,
} from '@/types/source'

// ========== SSH配置 ==========

// 获取SSH主机列表
export function getSshHosts() {
    return request.post<string[]>('/source/ssh/list')
}

// ========== 连接测试 ==========

// 测试服务器连接
export function testServerConnection(data: SourceCatalogSaveVo) {
    return request.post<boolean>('/source/catalog/test/server', data)
}

// 测试JDBC连接
export function testJdbcConnection(data: SourceCatalogSaveVo) {
    return request.post<boolean>('/source/catalog/test/jdbc', data)
}

// 测试Doris连接
export function testDorisConnection(data: SourceCatalogSaveVo) {
    return request.post<boolean>('/source/catalog/test/doris', data)
}

// ========== 目录管理 ==========

// 添加数据源目录
export function addCatalog(data: SourceCatalogSaveVo) {
    return request.post<SourceCatalog>('/source/catalog/add', data)
}

// 保存数据源配置
export function saveCatalog(data: SourceCatalogSaveVo) {
    return request.post<SourceCatalog>('/source/catalog/save', data)
}

// 获取数据源树形结构
export function getCatalogTree() {
    return request.post<SourceTreeDto[]>('/source/catalog/tree')
}

// 获取目录详情
export function getCatalog(catalogName: string) {
    return request.post<SourceCatalog>(`/source/catalog/${catalogName}`)
}

// 扫描DS关联数据源目录
export function scanDsCatalogs() {
    return request.post<SourceCatalogDs[]>('/source/catalog/ds/scan')
}

// 获取DS关联数据源目录详情
export function getDsCatalog(catalogName: string) {
    return request.post<SourceCatalogDs>(`/source/catalog/ds/${catalogName}`)
}

// 开启DS关联且已存在的数据库、表
export function enableDsCatalogDatabasesTables(catalogName: string) {
    return request.post<SourceCatalogDsEnable>(`/source/catalog/${catalogName}/ds/enabled`)
}

// 一键对齐DS关联表的转换表名
export function alignDsTransTableNames(catalogName: string) {
    return request.post<SourceCatalogDsTransTableName>(`/source/catalog/${catalogName}/ds/transTableName/align`)
}

// 批量开启数据库
export function batchEnableDatabases(catalogName: string, databaseNames: string[]) {
    return request.post(`/source/catalog/${catalogName}/database/enabled/batch`, databaseNames)
}

// 获取数据库详情
export function getDatabase(catalogName: string, databaseName: string) {
    return request.post<SourceDatabase>(`/source/catalog/${catalogName}/database/${databaseName}`)
}

// 获取表详情
export function getTable(catalogName: string, databaseName: string, tableName: string) {
    return request.post<SourceTable>(`/source/catalog/${catalogName}/database/${databaseName}/table/${tableName}`)
}

// ========== 同步操作 ==========

// 同步目录元数据
export function syncCatalog(catalogName: string) {
    return request.post(`/source/catalog/${catalogName}/sync`)
}

// 同步数据库
export function syncDatabase(catalogName: string, databaseName: string) {
    return request.post(`/source/catalog/${catalogName}/database/${databaseName}/sync`)
}

// 同步表
export function syncTable(catalogName: string, databaseName: string, tableName: string) {
    return request.post(`/source/catalog/${catalogName}/database/${databaseName}/table/${tableName}/sync`)
}

// ========== 列表查询 ==========

// 获取数据库列表
export function getDatabases(catalogName: string, onlyEnabled: boolean = false) {
    return request.post<SourceDatabase[]>(`/source/catalog/${catalogName}/database/list`, null, {
        params: {onlyEnabled}
    })
}

// 获取表列表
export function getTables(catalogName: string, databaseName: string, onlyEnabled: boolean = false) {
    return request.post<SourceTable[]>(`/source/catalog/${catalogName}/database/${databaseName}/table/list`, null, {
        params: {onlyEnabled}
    })
}

// 获取字段列表
export function getColumns(catalogName: string, databaseName: string, tableName: string) {
    return request.post<SourceColumn[]>(`/source/catalog/${catalogName}/database/${databaseName}/table/${tableName}/column/list`)
}

// 获取维度列表
export function getDimensions(catalogName: string, databaseName: string, tableName: string) {
    return request.post<SourceDimension[]>(`/source/catalog/${catalogName}/database/${databaseName}/table/${tableName}/dimension/list`)
}

// ========== 状态控制 ==========

// 启用/禁用目录
export function toggleCatalogEnabled(catalogName: string, enabled: boolean) {
    return request.post(`/source/catalog/${catalogName}/enabled`, null, {
        params: {enabled}
    })
}

// 设置目录采集频率
export function updateCatalogCollectFrequency(catalogName: string, collectFrequency: string) {
    return request.post(`/source/catalog/${catalogName}/collectFrequency`, null, {
        params: {collectFrequency}
    })
}

// 设置目录采集时间点
export function updateCatalogCollectTimePoint(catalogName: string, collectTimePoint: number) {
    return request.post(`/source/catalog/${catalogName}/collectTimePoint`, null, {
        params: {collectTimePoint}
    })
}

// 启用/禁用数据库
export function toggleDatabaseEnabled(catalogName: string, databaseName: string, enabled: boolean) {
    return request.post(`/source/catalog/${catalogName}/database/${databaseName}/enabled`, null, {
        params: {enabled}
    })
}

// 设置数据库采集频率
export function updateDatabaseCollectFrequency(catalogName: string, databaseName: string, collectFrequency: string) {
    return request.post(`/source/catalog/${catalogName}/database/${databaseName}/collectFrequency`, null, {
        params: {collectFrequency}
    })
}

// 设置数据库采集时间点
export function updateDatabaseCollectTimePoint(catalogName: string, databaseName: string, collectTimePoint: number) {
    return request.post(`/source/catalog/${catalogName}/database/${databaseName}/collectTimePoint`, null, {
        params: {collectTimePoint}
    })
}

// 启用/禁用表
export function toggleTableEnabled(catalogName: string, databaseName: string, tableName: string, enabled: boolean) {
    return request.post(`/source/catalog/${catalogName}/database/${databaseName}/table/${tableName}/enabled`, null, {
        params: {enabled}
    })
}

// 修改转换表名
export function updateTableTransTableName(catalogName: string, databaseName: string, tableName: string, transTableName: string) {
    return request.post(`/source/catalog/${catalogName}/database/${databaseName}/table/${tableName}/transTableName`, null, {
        params: {transTableName}
    })
}

// 设置表系统编码
export function updateTableSystemCode(catalogName: string, databaseName: string, tableName: string, systemCode: string) {
    return request.post(`/source/catalog/${catalogName}/database/${databaseName}/table/${tableName}/systemCode`, null, {
        params: {systemCode}
    })
}

// 设置表采集频率
export function updateTableCollectFrequency(catalogName: string, databaseName: string, tableName: string, collectFrequency: string) {
    return request.post(`/source/catalog/${catalogName}/database/${databaseName}/table/${tableName}/collectFrequency`, null, {
        params: {collectFrequency}
    })
}

// 设置表采集时间点
export function updateTableCollectTimePoint(catalogName: string, databaseName: string, tableName: string, collectTimePoint: number) {
    return request.post(`/source/catalog/${catalogName}/database/${databaseName}/table/${tableName}/collectTimePoint`, null, {
        params: {collectTimePoint}
    })
}

// 批量启用表
export function batchEnableTables(catalogName: string, databaseName: string, tableNames: string[]) {
    return request.post(`/source/catalog/${catalogName}/database/${databaseName}/table/enabled/batch`, tableNames)
}

// 批量修改表注释
export function batchUpdateTableComments(catalogName: string, databaseName: string, vos: SourceTableAlterCommentVo[]) {
    return request.post(`/source/catalog/${catalogName}/database/${databaseName}/table/transComment/batch`, vos)
}

// 批量修改列注释
export function batchUpdateColumnComments(catalogName: string, databaseName: string, vos: SourceColumnAlterCommentVo[]) {
    return request.post(`/source/catalog/${catalogName}/database/${databaseName}/table/column/transComment/batch`, vos)
}

// 设置字段增量状态
export function toggleColumnIncremented(
    catalogName: string,
    databaseName: string,
    tableName: string,
    columnName: string,
    incremented: boolean,
    timeType: string
) {
    return request.post(
        `/source/catalog/${catalogName}/database/${databaseName}/table/${tableName}/column/${columnName}/incremented`,
        null,
        {params: {incremented, timeType}}
    )
}

// 启用/禁用维度
export function toggleDimensionEnabled(
    catalogName: string,
    databaseName: string,
    tableName: string,
    dimensionName: string,
    dimensionType: string,
    enabled: boolean
) {
    return request.post(
        `/source/catalog/${catalogName}/database/${databaseName}/table/${tableName}/dimension/${dimensionName}/${dimensionType}/enabled`,
        null,
        {params: {enabled}}
    )
}

// ========== 维度管理 ==========

// 添加维度
export function addDimension(
    catalogName: string,
    databaseName: string,
    tableName: string,
    columnNames: string[]
) {
    return request.post(
        `/source/catalog/${catalogName}/database/${databaseName}/table/${tableName}/dimension/add`,
        columnNames
    )
}

// ========== 工具 ==========

// 生成Doris建表语句（单表）
export function generateDorisTableScript(catalogName: string, databaseName: string, tableName: string) {
    return request.post<string>(
        `/source/catalog/${catalogName}/database/${databaseName}/table/${tableName}/createDorisTable`
    )
}

// 批量生成Doris建表语句
export function batchCreateDorisTable(catalogName: string, databaseName: string) {
    return request.post<string>(
        `/source/catalog/${catalogName}/database/${databaseName}/createDorisTable`
    )
}

// 生成Seatunnel脚本
export function generateSeatunnelScript(catalogName: string, databaseName: string, tableName: string) {
    return request.post<string>(
        `/source/catalog/${catalogName}/database/${databaseName}/table/${tableName}/createSeatunnelScript`
    )
}

// 同步DolphinScheduler数据
export function syncDolphinScheduler() {
    return request.post('/dolphin-scheduler/sync')
}

// 批量生成DS任务（数据库层级）
export function generateSeatunnelTaskBatch(catalogName: string, databaseName: string) {
    return request.post(
        `/dolphin-scheduler/source/catalog/${catalogName}/database/${databaseName}/generateSeatunnelTask`
    )
}

// 生成DS任务（表层级）
export function generateSeatunnelTask(catalogName: string, databaseName: string, tableName: string) {
    return request.post(
        `/dolphin-scheduler/source/catalog/${catalogName}/database/${databaseName}/table/${tableName}/generateSeatunnelTask`
    )
}