export interface MappingTable {
    id: {
        databaseName: string;
        tableName: string;
    };
    comment?: string;
    createTime?: string;
    updateTime?: string;
}

export interface MappingColumn {
    id: {
        databaseName: string;
        tableName: string;
        columnName: string;
    };
    comment?: string;
    sort?: number;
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