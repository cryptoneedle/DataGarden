// Doris目录
export interface DorisCatalog {
    catalogName: string
    catalogType: string
    comment: string
    sourceCatalogName: string
    createDt: string
    updateDt: string
}

// Doris数据库
export interface DorisDatabase {
    databaseName: string
    tableNum: number
    sourceTableNum: number
    uniqueNum: number
    duplicateNum: number
    aggregateNum: number
    sort: number
}

// Doris表
export interface DorisTable {
    databaseName: string
    tableName: string
    comment: string
    tableType: string
    tableModelType: 'UNIQUE_KEY' | 'DUPLICATE_KEY' | 'AGGREGATE_KEY'
    replicaCount: number
    partitioned: boolean
    bucketNum: number
    estimateBucketNum: number
    remoteSize: number
    columnNum: number
    rowNum: number
    storageSpaceFormat: string
    storageBytes: number
    avgRowBytes: number
    createDt: string
    updateDt: string
    createTableScript: string
}

// Doris字段
export interface DorisColumn {
    databaseName: string
    tableName: string
    columnName: string
    comment: string
    sort: number
    columnType: string
    dataTypeFormat: string
    dataType: string
    length: number
    precision: number
    scale: number
    notNull: boolean
    extra: string
    defaultValue: string
}