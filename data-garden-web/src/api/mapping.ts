import request from './request'
import type {MappingColumn, MappingTable, MappingTableRely} from '@/types/mapping'
import type {MappingColumnRely} from '@/types/ods'

export const mappingApi = {
    /**
     * 获取 Mapping 表列表
     */
    listTables() {
        return request.post<unknown, MappingTable[]>('/mapping/table/list')
    },

    /**
     * 获取 Mapping 表字段列表
     */
    listColumns(tableName: string) {
        return request.post<unknown, MappingColumn[]>(`/mapping/${tableName}/column/list`)
    },

    /**
     * 获取已存在的映射字段关系列表
     */
    listColumnsByMapping(tableName: string, sourceTableName: string) {
        return request.post<unknown, MappingColumnRely[]>(`/mapping/${tableName}/column/${sourceTableName}/list`)
    },

    /**
     * 添加映射表关系
     */
    relyTable(data: MappingTableRely) {
        return request.post<unknown, void>('/mapping/rely/table', data)
    },

    /**
     * 删除映射表关系
     */
    unrelyTable(data: MappingTableRely) {
        return request.post<unknown, void>('/mapping/unrely/table', data)
    },

    /**
     * 添加映射列关系
     */
    relyColumn(data: MappingColumnRely) {
        return request.post<unknown, void>('/mapping/rely/column', data)
    },

    /**
     * 删除映射列关系
     */
    unrelyColumn(data: MappingColumnRely) {
        return request.post<unknown, void>('/mapping/unrely/column', data)
    }
}