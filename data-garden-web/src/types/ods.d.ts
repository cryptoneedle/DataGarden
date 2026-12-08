export interface OdsTable {
    id: {
        databaseName: string;
        tableName: string;
    };
    comment?: string;
    createTime?: string;
    updateTime?: string;
}

export interface MappingTableRely {
    id: {
        sourceDatabaseName: string;
        sourceTableName: string;
        mappingDatabaseName: string;
        mappingTableName: string;
    };
    createTime?: string;
    updateTime?: string;
}

export interface OdsColumn {
    id: {
        databaseName: string;
        tableName: string;
        columnName: string;
    };
    comment?: string;
    sort?: number;
    translatable?: boolean;
    createTime?: string;
    updateTime?: string;
}

export interface MappingColumnRely {
    id: {
        sourceDatabaseName: string;
        sourceTableName: string;
        sourceColumnName: string;
        mappingDatabaseName: string;
        mappingTableName: string;
        mappingColumnName: string;
    };
    createTime?: string;
    updateTime?: string;
}

export interface OdsColumnVo {
    odsColumn: OdsColumn;
    mappingColumnRely: MappingColumnRely | null;
}

export interface OdsTableVo {
    odsTable: OdsTable;
    mappingTableRelyList: MappingTableRely[];
    translateColumnList: string[];
}

export interface OdsColumnTranslateKey {
    databaseName: string;
    tableName: string;
    columnName: string;
    value: string;
}

export interface OdsColumnTranslate {
    id: OdsColumnTranslateKey;
    translate: string;
}