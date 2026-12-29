// 数据源目录
export interface SourceCatalog {
    id?: {
        catalogName: string
    }
    catalogName?: string
    originType: 'MANUAL' | 'SEATUNNEL'
    dorisCatalog: string
    systemCode: string
    collectFrequency: string
    collectTimePoint: number
    host: string
    port: number
    databaseType: string
    connectType: string
    route: string
    username: string
    password: string
    url: string
    version: string
    serverConnected: boolean
    jdbcConnected: boolean
    dorisConnected: boolean
    serverConnectedDt: string
    jdbcConnectedDt: string
    dorisConnectedDt: string
    sshHost?: string
    enabled: boolean
}

// 数据源目录保存VO
export interface SourceCatalogSaveVo {
    needStore?: boolean
    catalogName: string
    newCatalogName?: string
    dorisCatalog: string
    systemCode: string
    collectFrequency: string
    collectTimePoint: number
    host: string
    port: number
    databaseType: string
    connectType: string
    route?: string
    username: string
    password: string
    sshHost?: string
}

// 数据源数据库ID
export interface SourceDatabaseId {
    catalogName: string
    databaseName: string
}

// 数据源数据库
export interface SourceDatabase {
    id: SourceDatabaseId
    dorisCatalog: string
    systemCode: string
    collectFrequency: string
    collectTimePoint: number
    totalNum: string
    tableNum: string
    viewNum: string
    materializedViewNum: string
    statisticDt: string
    enabled: boolean
}

// 数据源表ID
export interface SourceTableId {
    catalogName: string
    databaseName: string
    tableName: string
}

// 数据源表
export interface SourceTable {
    id: SourceTableId
    comment: string
    tableType: string
    dorisCatalog: string
    systemCode: string
    dimension: string | null
    collectFrequency: string
    collectTimePoint: number
    collectGroupNum: number | null
    transTableName: string
    transComment: string
    transBucketNum: string
    columnNum: number | null
    rowNum: string
    storageSpaceFormat: string | null
    storageMegaBytes: number | null
    avgRowBytes: string
    statisticDt: string
    transTableLocked: boolean
    transCommentLocked: boolean
    enabled: boolean
}

// 数据源字段ID
export interface SourceColumnId {
    catalogName: string
    databaseName: string
    tableName: string
    columnName: string
}

// 数据源字段
export interface SourceColumn {
    id: SourceColumnId
    comment: string
    dorisCatalog: string
    systemCode: string
    columnType: string | null
    transTableName: string
    transColumnName: string
    transComment: string
    sort: string
    transSort: string
    dataTypeFormat: string | null
    transDataTypeFormat: string
    dataType: string
    transDataType: string
    length: string | null
    transLength: number | null
    precision: number | null
    transPrecision: number | null
    scale: number | null
    transScale: number | null
    notNull: boolean
    transNotNull: boolean | null
    rowNum: number | null
    sampleNum: string
    sampleRate: number | null
    nullNum: string
    distinctNum: string
    density: string
    minValue: string
    maxValue: string
    avgColumnBytes: string
    storageMegaBytes: number | null
    storageFormat: string | null
    statisticDt: string
    transColumnLocked: boolean
    transCommentLocked: boolean
    transDataTypeLocked: string | null
    enabled: boolean
}

// 数据源维度ID
export interface SourceDimensionId {
    catalogName: string
    databaseName: string
    tableName: string
    dimensionType: string
    dimensionName: string
    columnName: string
}

// 数据源维度
export interface SourceDimension {
    id: SourceDimensionId
    sort: string
    enabled: boolean
}

// 树形节点DTO（后端返回的已经是树形结构）
export interface SourceTreeDto {
    id: string
    parentId: string | null
    name: string
    nodeType: 'CATALOG' | 'DS_CATALOG' | 'DATABASE' | 'TABLE' | 'COLUMN'
    databaseType: string | null
    enabled: boolean | null
    activeDimensionName: string | null
    children?: SourceTreeDto[]
    selector?: number
}

// 树形节点（用于组件）
export interface TreeNode {
    key: string
    title: string
    name: string
    nodeType: 'CATALOG' | 'DS_CATALOG' | 'DATABASE' | 'TABLE' | 'COLUMN'
    databaseType: string | null
    enabled: boolean | null
    id: string
    parentId: string | null
    activeDimensionName: string | null
    children?: TreeNode[]
    isLeaf?: boolean
}

// DS数据源目录-关联数据库
export interface SourceCatalogDsDatabase {
    databaseName: string
    exists: boolean
    enabled: boolean
}

// DS数据源目录-关联表
export interface SourceCatalogDsTable {
    projectCode: number | null
    projectName: string | null
    workflowCode: number | null
    workflowName: string | null
    taskCode: number | null
    taskName: string | null
    databaseName: string
    tableName: string
    transTableName: string | null
    dorisTable: string | null
    exists: boolean
    enabled: boolean
}

// DS数据源目录-扫描详情
export interface SourceCatalogDs {
    catalogName: string
    originType: 'MANUAL' | 'SEATUNNEL'
    configured: boolean
    enabled: boolean
    host: string
    port: number
    databaseType: string
    connectType: string
    route: string
    username: string
    password: string
    dorisCatalog: string | null
    systemCode: string | null
    collectFrequency: string | null
    collectTimePoint: number | null
    databases: SourceCatalogDsDatabase[]
    tables: SourceCatalogDsTable[]
}

// DS数据源目录-开启结果
export interface SourceCatalogDsEnable {
    databaseTotal: number
    databaseEnabled: number
    tableTotal: number
    tableEnabled: number
    missingDatabases: string[]
    missingTables: string[]
}

// DS数据源目录-转换表名对齐结果
export interface SourceCatalogDsTransTableName {
    tableTotal: number
    aligned: number
    matched: number
    missingTables: string[]
    conflictTables: string[]
}

// 启用/禁用请求
export interface EnabledRequest {
    enabled: boolean
}

// 表注释修改VO
export interface SourceTableAlterCommentVo {
    tableName: string
    comment: string
}

// 列注释修改VO
export interface SourceColumnAlterCommentVo {
    tableName: string
    columnName: string
    comment: string
}

// 连接测试结果
export interface ConnectionTestResult {
    success: boolean
    message: string
    duration?: number
}