import request from './request'
import type {PageRequest, PageResult} from '@/types/api'
import type {OdsColumnTranslate, OdsColumnVo, OdsTableVo} from '@/types/ods'

export interface OdsTableListParams extends PageRequest {
    tableName?: string;
}

export const odsApi = {
    /**
     * 获取 ODS 表列表
     */
    getOdsTableList(params: OdsTableListParams) {
        return request.post<unknown, PageResult<OdsTableVo>>('/ods/table/list', null, {
            params,
        })
    },

    /**
     * 获取 ODS 表字段列表
     */
    getOdsColumnList(tableName: string) {
        return request.post<unknown, OdsColumnVo[]>(`/ods/${tableName}/column/list`)
    },

    /**
     * 获取 ODS 字段翻译列表
     */
    getTranslateColumnList(tableName: string, columnName: string) {
        return request.post<unknown, OdsColumnTranslate[]>(`/ods/${tableName}/${columnName}/column/translate/list`)
    },

    /**
     * 保存 ODS 字段翻译列表
     */
    saveTranslateColumnList(tableName: string, columnName: string, list: OdsColumnTranslate[]) {
        return request.post<unknown, void>(`/ods/${tableName}/${columnName}/column/translate/save`, list)
    },

    /**
     * 使用 AI 翻译 ODS 字段
     */
    aiTranslateColumn(tableName: string, columnName: string) {
        return request.post<unknown, void>(`/ai/${tableName}/${columnName}/column/translate`)
    }
}