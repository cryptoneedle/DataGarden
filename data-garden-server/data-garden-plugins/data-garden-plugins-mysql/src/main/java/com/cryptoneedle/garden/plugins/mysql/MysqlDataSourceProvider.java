package com.cryptoneedle.garden.plugins.mysql;

import com.cryptoneedle.garden.common.constants.CommonConstant;
import com.cryptoneedle.garden.common.enums.DorisDataType;
import com.cryptoneedle.garden.common.enums.SourceTimeType;
import com.cryptoneedle.garden.infrastructure.entity.source.SourceCatalog;
import com.cryptoneedle.garden.infrastructure.entity.source.SourceColumn;
import com.cryptoneedle.garden.spi.DataSourceProvider;
import com.cryptoneedle.garden.spi.SshUtil;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;

import java.util.List;

/**
 * <p>description: MySQL数据源元数据提供者实现 </p>
 * <p>
 * 提供MySQL数据库的元数据查询SQL定义，包括：
 * - 数据库版本查询SQL
 * - Schema列表查询SQL
 * - 表和视图列表查询SQL
 * - 列信息查询SQL
 * - 统计信息查询SQL
 * </p>
 * <p>
 * 具体的查询执行由SPI框架的SourceMetadataExecutor统一实现。
 * </p>
 *
 * @author CryptoNeedle
 * @date 2026-06-10
 */
public class MysqlDataSourceProvider implements DataSourceProvider {
    
    private final String JDBC_URL_TEMPLATE = "jdbc:mysql://%s:%s/%s?useSSL=false&allowPublicKeyRetrieval=true&connectTimeout=30000&socketTimeout=120000&serverTimezone=Asia/Shanghai";
    
    private final String FILTER_SYSTEM_DATABASE_CONDITION = """
            AND t.table_schema NOT IN (
              'information_schema', 'mysql', 'performance_schema', 'sys'
            )""";
    
    @Override
    public String databaseType() {
        return "MYSQL";
    }
    
    @Override
    public String buildJdbcUrl(SourceCatalog catalog) {
        if (catalog.getConfigSsh() != null) {
            Integer forwardPort = SshUtil.getForwardPort(catalog);
            return JDBC_URL_TEMPLATE.formatted(CommonConstant.LOCAL_HOST, forwardPort, catalog.getRoute());
        } else {
            return JDBC_URL_TEMPLATE.formatted(catalog.getHost(), catalog.getPort(), catalog.getRoute());
        }
    }
    
    @Override
    public String databaseSql(String databaseName) {
        String searchDatabaseCondition = StringUtils.isNotBlank(databaseName) ?
                "AND t.table_schema = '%s'".formatted(databaseName) :
                "";
        return """
                SELECT t.table_schema                                              AS "databaseName"        -- 数据库
                     , COUNT(*)                                                    AS "totalNum"            -- 总数(表数量+视图数量)
                     , SUM(CASE WHEN t.table_type = 'BASE TABLE' THEN 1 ELSE 0 END) AS "tableNum"            -- 表数量
                     , SUM(CASE WHEN t.table_type = 'VIEW' THEN 1 ELSE 0 END)       AS "viewNum"             -- 视图数量
                     , 0                                                            AS "materializedViewNum" -- 物化视图数量(MySQL不支持)
                  FROM information_schema.TABLES t
                 WHERE 1 = 1
                   %s
                   %s
                 GROUP BY t.table_schema
                 ORDER BY t.table_schema""".formatted(FILTER_SYSTEM_DATABASE_CONDITION, searchDatabaseCondition);
    }
    
    @Override
    public String tableSql(String databaseName, String tableName) {
        String searchDatabaseCondition = StringUtils.isNotBlank(databaseName) ?
                "AND t.table_schema = '%s'".formatted(databaseName) :
                "";
        String searchTableCondition = StringUtils.isNotBlank(tableName) ?
                "AND t.table_name = '%s'".formatted(tableName) :
                "";
        return """
                SELECT t.table_schema     AS "databaseName" -- 数据库
                     , t.table_name       AS "tableName"    -- 表
                     , t.table_comment    AS "comment"      -- 表说明
                     , 'TABLE'            AS "tableType"    -- 表类型 [TABLE("表"),VIEW("视图"),MATERIALIZED_VIEW("物化视图")]
                     , t.table_rows       AS "rowNum"       -- 数据量
                     , t.avg_row_length   AS "avgRowBytes"  -- 行平均占用空间(单位：Byte)
                     , t.update_time      AS "statisticDt"  -- 统计时间
                  FROM information_schema.TABLES t
                 WHERE t.table_type = 'BASE TABLE'
                   %s
                   %s
                   %s
                 ORDER BY t.table_schema, t.table_name""".formatted(FILTER_SYSTEM_DATABASE_CONDITION, searchDatabaseCondition, searchTableCondition);
    }
    
    @Override
    public String viewSql(String databaseName, String viewName) {
        String searchDatabaseCondition = StringUtils.isNotBlank(databaseName) ?
                "AND t.table_schema = '%s'".formatted(databaseName) :
                "";
        String searchViewCondition = StringUtils.isNotBlank(viewName) ?
                "AND t.table_name = '%s'".formatted(viewName) :
                "";
        return """
                SELECT t.table_schema     AS "databaseName" -- 数据库
                     , t.table_name       AS "tableName"    -- 表
                     , t.table_comment    AS "comment"      -- 表说明
                     , 'VIEW'             AS "tableType"    -- 表类型 [TABLE("表"),VIEW("视图"),MATERIALIZED_VIEW("物化视图")]
                     , NULL               AS "rowNum"       -- 数据量
                     , NULL               AS "avgRowBytes"  -- 行平均占用空间(单位：Byte)
                     , NULL               AS "statisticDt"  -- 统计时间
                  FROM information_schema.TABLES t
                 WHERE t.table_type = 'VIEW'
                   %s
                   %s
                   %s
                 ORDER BY t.table_schema, t.table_name""".formatted(FILTER_SYSTEM_DATABASE_CONDITION, searchDatabaseCondition, searchViewCondition);
    }
    
    @Override
    public String materializedViewSql(String databaseName, String viewName) {
        // MySQL不支持物化视图，返回空结果
        return """
                SELECT NULL AS "databaseName" -- 数据库
                     , NULL AS "tableName"    -- 表
                     , NULL AS "comment"      -- 表说明
                     , NULL AS "tableType"    -- 表类型
                     , NULL AS "rowNum"       -- 数据量
                     , NULL AS "avgRowBytes"  -- 行平均占用空间(单位：Byte)
                     , NULL AS "statisticDt"  -- 统计时间
                 WHERE 1 = 0""";
    }
    
    @Override
    public String columnSql(String databaseName, String tableName) {
        String searchDatabaseCondition = StringUtils.isNotBlank(databaseName) ?
                "AND t.table_schema = '%s'".formatted(databaseName) :
                "";
        String searchTableCondition = StringUtils.isNotBlank(tableName) ?
                "AND t.table_name = '%s'".formatted(tableName) :
                "";
        return """
                SELECT t.table_schema                                              AS "databaseName"   -- 数据库
                     , t.table_name                                                AS "tableName"      -- 表
                     , t.column_name                                               AS "columnName"     -- 字段
                     , t.column_comment                                            AS "comment"        -- 字段说明
                     , t.ordinal_position                                          AS "sort"           -- 排序
                     , t.data_type                                                 AS "dataType"       -- 数据类型
                     , t.character_maximum_length                                  AS "length"         -- 长度
                     , t.numeric_precision                                         AS "precision"      -- 精度
                     , t.numeric_scale                                             AS "scale"          -- 标度
                     , CASE WHEN t.is_nullable = 'NO' THEN 1 ELSE 0 END            AS "notNull"        -- 不可空
                     , NULL                                                        AS "sampleNum"      -- 采样数据量
                     , NULL                                                        AS "nullNum"        -- 采样空值数据量
                     , NULL                                                        AS "distinctNum"    -- 采样基数
                     , NULL                                                        AS "density"        -- 采样数据密度
                     , NULL                                                        AS "minValue"       -- 采样最小值
                     , NULL                                                        AS "maxValue"       -- 采样最大值
                     , NULL                                                        AS "avgColumnBytes" -- 字段平均占用空间(单位：Byte)
                     , NULL                                                        AS "statisticDt"    -- 统计时间
                FROM information_schema.COLUMNS t
                WHERE 1 = 1
                   %s
                   %s
                   %s
                 ORDER BY t.table_schema, t.table_name, t.ordinal_position, t.column_name""".formatted(FILTER_SYSTEM_DATABASE_CONDITION, searchDatabaseCondition, searchTableCondition);
    }
    
    @Override
    public String primaryConstraintSql(String databaseName, String tableName) {
        String searchDatabaseCondition = StringUtils.isNotBlank(databaseName) ?
                "AND t.table_schema = '%s'".formatted(databaseName) :
                "";
        String searchTableCondition = StringUtils.isNotBlank(tableName) ?
                "AND t.table_name = '%s'".formatted(tableName) :
                "";
        return """
                SELECT t.table_schema        AS "databaseName"  -- 数据库
                     , t.table_name          AS "tableName"     -- 表
                     , 'PRIMARY_CONSTRAINT'    AS "dimensionType" -- 维度类型 [PRIMARY_CONSTRAINT("主键约束", 2),UNIQUE_CONSTRAINT("唯一键约束", 3),UNIQUE_INDEX("唯一索引", 4)]
                     , t.constraint_name     AS "dimensionName" -- 维度
                     , t.column_name         AS "columnName"    -- 字段
                     , t.ordinal_position    AS "sort"          -- 排序
                  FROM information_schema.TABLE_CONSTRAINTS tc
                         INNER JOIN information_schema.KEY_COLUMN_USAGE t
                           ON tc.constraint_schema = t.constraint_schema
                          AND tc.constraint_name = t.constraint_name
                          AND tc.table_name = t.table_name
                 WHERE tc.constraint_type = 'PRIMARY KEY'
                   %s
                   %s
                   %s
                 ORDER BY t.table_schema, t.table_name, t.constraint_name, t.ordinal_position""".formatted(FILTER_SYSTEM_DATABASE_CONDITION, searchDatabaseCondition, searchTableCondition);
    }
    
    @Override
    public String uniqueConstraintSql(String databaseName, String tableName) {
        String searchDatabaseCondition = StringUtils.isNotBlank(databaseName) ?
                "AND t.table_schema = '%s'".formatted(databaseName) :
                "";
        String searchTableCondition = StringUtils.isNotBlank(tableName) ?
                "AND t.table_name = '%s'".formatted(tableName) :
                "";
        return """
                SELECT t.table_schema        AS "databaseName"  -- 数据库
                     , t.table_name          AS "tableName"     -- 表
                     , 'UNIQUE_CONSTRAINT'     AS "dimensionType" -- 维度类型 [PRIMARY_CONSTRAINT("主键约束", 2),UNIQUE_CONSTRAINT("唯一键约束", 3),UNIQUE_INDEX("唯一索引", 4)]
                     , t.constraint_name     AS "dimensionName" -- 维度
                     , t.column_name         AS "columnName"    -- 字段
                     , t.ordinal_position    AS "sort"          -- 排序
                  FROM information_schema.TABLE_CONSTRAINTS tc
                         INNER JOIN information_schema.KEY_COLUMN_USAGE t
                           ON tc.constraint_schema = t.constraint_schema
                          AND tc.constraint_name = t.constraint_name
                          AND tc.table_name = t.table_name
                 WHERE tc.constraint_type = 'UNIQUE'
                   %s
                   %s
                   %s
                 ORDER BY t.table_schema, t.table_name, t.constraint_name, t.ordinal_position""".formatted(FILTER_SYSTEM_DATABASE_CONDITION, searchDatabaseCondition, searchTableCondition);
    }
    
    @Override
    public String uniqueIndexSql(String databaseName, String tableName) {
        String searchDatabaseCondition = StringUtils.isNotBlank(databaseName) ?
                "AND t.table_schema = '%s'".formatted(databaseName) :
                "";
        String searchTableCondition = StringUtils.isNotBlank(tableName) ?
                "AND t.table_name = '%s'".formatted(tableName) :
                "";
        return """
                SELECT t.table_schema      AS "databaseName"  -- 数据库
                     , t.table_name        AS "tableName"     -- 表
                     , 'UNIQUE_INDEX'      AS "dimensionType" -- 维度类型 [PRIMARY_CONSTRAINT("主键约束", 2),UNIQUE_CONSTRAINT("唯一键约束", 3),UNIQUE_INDEX("唯一索引", 4)]
                     , t.index_name        AS "dimensionName" -- 维度
                     , t.column_name       AS "columnName"    -- 字段
                     , t.seq_in_index      AS "sort"          -- 排序
                  FROM information_schema.STATISTICS t
                 WHERE t.non_unique = 0
                   AND NOT EXISTS (
                       SELECT 1 FROM information_schema.TABLE_CONSTRAINTS tc
                        WHERE tc.constraint_schema = t.table_schema
                          AND tc.table_name = t.table_name
                          AND tc.constraint_name = t.index_name
                          AND tc.constraint_type IN ('PRIMARY KEY', 'UNIQUE')
                   )
                   %s
                   %s
                   %s
                 ORDER BY t.table_schema, t.table_name, t.index_name, t.seq_in_index""".formatted(FILTER_SYSTEM_DATABASE_CONDITION, searchDatabaseCondition, searchTableCondition);
    }
    
    @Override
    public void transform(SourceColumn column) {
        String dataType = column.getDataType();
        Long length = column.getLength();
        Long precision = column.getPrecision();
        Long scale = column.getScale();
        
        DorisDataType dorisDataType = null;
        Long dorisLength = null;
        Long dorisPrecision = null;
        Long dorisScale = null;
        String warn = null;
        String error = null;
        Boolean dorisDataTypeToChar = false;
        
        switch (dataType) {
            // ============ 布尔/位类型 ============
            case "boolean" -> {
                dorisDataType = DorisDataType.TINYINT;
            }
            case "tinyint" -> {
                if (length != null && length == 1) {
                    // TINYINT(1) 在MySQL中通常用作布尔值
                    dorisDataType = DorisDataType.TINYINT;
                } else {
                    dorisDataType = DorisDataType.TINYINT;
                }
            }
            // ============ 整数类型 ============
            case "smallint" -> {
                dorisDataType = DorisDataType.SMALLINT;
            }
            case "mediumint" -> {
                dorisDataType = DorisDataType.INT;
            }
            case "int", "integer" -> {
                dorisDataType = DorisDataType.INT;
            }
            case "bigint" -> {
                dorisDataType = DorisDataType.BIGINT;
            }
            case "unsigned smallint" -> {
                dorisDataType = DorisDataType.SMALLINT;
            }
            case "unsigned mediumint" -> {
                dorisDataType = DorisDataType.INT;
            }
            case "unsigned int" -> {
                dorisDataType = DorisDataType.BIGINT;
            }
            case "unsigned bigint" -> {
                dorisDataType = DorisDataType.LARGEINT;
            }
            // ============ 浮点类型 ============
            case "float" -> {
                dorisDataType = DorisDataType.FLOAT;
                dorisPrecision = precision;
                dorisScale = scale;
            }
            case "double", "real" -> {
                dorisDataType = DorisDataType.DOUBLE;
                dorisPrecision = precision;
                dorisScale = scale;
            }
            // ============ 精确数值类型 ============
            case "decimal", "numeric" -> {
                if (precision == null && (scale == null || scale == 0)) {
                    // MySQL中decimal未指定精度默认decimal(10,0)
                    dorisDataType = DorisDataType.BIGINT;
                } else if (scale == null || scale == 0) {
                    if (precision == 1) {
                        dorisDataType = DorisDataType.TINYINT;
                        dorisDataTypeToChar = true;
                    } else if (precision < 3) {
                        dorisDataType = DorisDataType.TINYINT;
                    } else if (precision < 5) {
                        dorisDataType = DorisDataType.SMALLINT;
                    } else if (precision < 10) {
                        dorisDataType = DorisDataType.INT;
                    } else if (precision < 19) {
                        dorisDataType = DorisDataType.BIGINT;
                    } else {
                        dorisDataType = DorisDataType.LARGEINT;
                    }
                } else if (scale > 0) {
                    if (precision > scale) {
                        dorisDataType = DorisDataType.DECIMAL;
                        dorisPrecision = precision;
                        dorisScale = scale;
                    } else {
                        dorisDataType = DorisDataType.DECIMAL;
                        dorisPrecision = scale;
                        dorisScale = scale;
                    }
                } else if (scale < 0) {
                    precision = precision - scale;
                    if (precision == 1) {
                        dorisDataType = DorisDataType.TINYINT;
                        dorisDataTypeToChar = true;
                    } else if (precision < 3) {
                        dorisDataType = DorisDataType.TINYINT;
                    } else if (precision < 5) {
                        dorisDataType = DorisDataType.SMALLINT;
                    } else if (precision < 10) {
                        dorisDataType = DorisDataType.INT;
                    } else if (precision < 19) {
                        dorisDataType = DorisDataType.BIGINT;
                    } else {
                        dorisDataType = DorisDataType.LARGEINT;
                    }
                } else {
                    error = "不支持的decimal(p,s)类型: decimal(" + precision + "," + scale + ")";
                }
            }
            // ============ 日期时间类型 ============
            case "date" -> {
                dorisDataType = DorisDataType.DATE;
            }
            case "datetime" -> {
                dorisDataType = DorisDataType.DATETIME;
                if (scale != null && scale > 0) {
                    dorisScale = scale;
                }
            }
            case "timestamp" -> {
                dorisDataType = DorisDataType.DATETIME;
                if (scale != null && scale > 0) {
                    dorisScale = scale;
                }
                warn = "TIMESTAMP类型映射为DATETIME，请注意时区差异";
            }
            case "time" -> {
                // Doris不支持TIME类型，映射为STRING
                dorisDataType = DorisDataType.STRING;
            }
            case "year" -> {
                dorisDataType = DorisDataType.SMALLINT;
            }
            // ============ 字符类型 ============
            case "char" -> {
                dorisDataType = DorisDataType.CHAR;
                if (length != null && length > 0) {
                    dorisLength = length * 4;
                }
            }
            case "varchar" -> {
                dorisDataType = DorisDataType.VARCHAR;
                if (length != null && length > 0) {
                    dorisLength = length * 4;
                }
            }
            case "tinytext" -> {
                dorisDataType = DorisDataType.STRING;
            }
            case "text" -> {
                dorisDataType = DorisDataType.STRING;
            }
            case "mediumtext" -> {
                dorisDataType = DorisDataType.STRING;
            }
            case "longtext" -> {
                dorisDataType = DorisDataType.STRING;
            }
            // ============ 二进制类型 ============
            case "binary" -> {
                dorisDataType = DorisDataType.STRING;
            }
            case "varbinary" -> {
                dorisDataType = DorisDataType.STRING;
            }
            case "tinyblob" -> {
                dorisDataType = DorisDataType.STRING;
            }
            case "blob" -> {
                dorisDataType = DorisDataType.STRING;
            }
            case "mediumblob" -> {
                dorisDataType = DorisDataType.STRING;
            }
            case "longblob" -> {
                dorisDataType = DorisDataType.STRING;
            }
            // ============ 枚举/集合类型 ============
            case "enum" -> {
                dorisDataType = DorisDataType.STRING;
            }
            case "set" -> {
                dorisDataType = DorisDataType.STRING;
            }
            // ============ JSON类型 ============
            case "json" -> {
                dorisDataType = DorisDataType.STRING;
                warn = "JSON类型映射为STRING，以平衡读取和计算性能";
            }
            // ============ 位类型 ============
            case "bit" -> {
                if (length != null && length == 1) {
                    dorisDataType = DorisDataType.BOOLEAN;
                } else {
                    dorisDataType = DorisDataType.STRING;
                }
            }
            // ============ 空间类型 ============
            case "geometry", "point", "linestring", "polygon",
                 "multipoint", "multilinestring", "multipolygon", "geometrycollection" -> {
                dorisDataType = DorisDataType.STRING;
            }
            
            default -> {
                error = "表:%s -> 列:%s -> 不支持的数据类型 => dataType=%s, length=%s, precision=%s, scale=%s"
                        .formatted(column.getId().getTableName(), column.getId()
                                                                        .getColumnName(), dataType, length, precision, scale);
            }
        }
        
        column.setTransDataType(dorisDataType);
        column.setTransLength(dorisLength);
        column.setTransPrecision(dorisPrecision);
        column.setTransScale(dorisScale);
        column.setTransSort(column.getSort());
        //column.setTransToChar(dorisDataTypeToChar);
        
        //        if (warn != null) {
        //            column.setTransWarn(warn);
        //            log.warn(warn);
        //        }
        //        if (error != null) {
        //            column.setTransError(error);
        //            log.error(error);
        //        }
    }
    
    @Override
    public String identifierDelimiter() {
        return "`";
    }
    
    @Override
    public String timeTypeFormat(SourceTimeType incrementType) {
        if (SourceTimeType.YYYYMMDD.equals(incrementType)) {
            return "%Y%m%d";
        } else if (SourceTimeType.YYYY_MM_DD.equals(incrementType)) {
            return "%Y-%m-%d";
        } else if (SourceTimeType.YYYYMMDDHHMMSS.equals(incrementType)) {
            return "%Y%m%d%H%i%s";
        } else if (SourceTimeType.YYYY_MM_DD_HH_MM_SS.equals(incrementType)) {
            return "%Y-%m-%d %H:%i:%s";
        } else if (SourceTimeType.YYYY_MM_DD_HH_MM_SS_S1.equals(incrementType)) {
            return "%Y-%m-%d %H:%i:%s.%f";
        } else if (SourceTimeType.YYYY_MM_DD_HH_MM_SS_S2.equals(incrementType)) {
            return "%Y-%m-%d %H:%i:%s.%f";
        } else if (SourceTimeType.YYYY_MM_DD_HH_MM_SS_S3.equals(incrementType)) {
            return "%Y-%m-%d %H:%i:%s.%f";
        } else if (SourceTimeType.YYYY_MM_DD_HH_MM_SS_S4.equals(incrementType)) {
            return "%Y-%m-%d %H:%i:%s.%f";
        } else if (SourceTimeType.YYYY_MM_DD_HH_MM_SS_S5.equals(incrementType)) {
            return "%Y-%m-%d %H:%i:%s.%f";
        } else if (SourceTimeType.YYYY_MM_DD_HH_MM_SS_S6.equals(incrementType)) {
            return "%Y-%m-%d %H:%i:%s.%f";
        }
        throw new RuntimeException("未配置时间格式");
    }
    
    @Override
    public String incrementCondition(List<SourceColumn> columns, String offsetBeforeDay) {
        String delimiter = identifierDelimiter();
        String dataType;
        SourceTimeType timeType;
        StringBuilder sb = new StringBuilder();
        
        for (int i = 0; i < columns.size(); i++) {
            if (i == 0) {
                sb.append(" ${collectAll} WHERE ");
            } else {
                sb.append(" OR ");
            }
            SourceColumn column = columns.get(i);
            dataType = column.getDataType();
            String newColumnName = delimiter + column.getId().getColumnName() + delimiter;
            if (Strings.CI.equalsAny(dataType, "date", "datetime", "timestamp")) {
                // 日期时间类型：直接比较
                sb.append("%s >= DATE_SUB(CURDATE(), INTERVAL %s DAY)".formatted(newColumnName, offsetBeforeDay));
            } else if (Strings.CI.equalsAny(dataType, "char", "varchar", "tinytext", "text", "mediumtext", "longtext")) {
                // 字符串类型：使用 DATE_FORMAT 比较
                timeType = column.getTimeType();
                String format = timeTypeFormat(timeType);
                // 对带毫秒精度的类型做截断处理（MySQL %f 固定6位微秒，需截取）
                if (SourceTimeType.YYYY_MM_DD_HH_MM_SS_S1.equals(timeType)) {
                    sb.append("%s >= LEFT(DATE_FORMAT(DATE_SUB(NOW(), INTERVAL %s DAY), '%s'), 21)".formatted(newColumnName, offsetBeforeDay, format));
                } else if (SourceTimeType.YYYY_MM_DD_HH_MM_SS_S2.equals(timeType)) {
                    sb.append("%s >= LEFT(DATE_FORMAT(DATE_SUB(NOW(), INTERVAL %s DAY), '%s'), 22)".formatted(newColumnName, offsetBeforeDay, format));
                } else if (SourceTimeType.YYYY_MM_DD_HH_MM_SS_S3.equals(timeType)) {
                    sb.append("%s >= LEFT(DATE_FORMAT(DATE_SUB(NOW(), INTERVAL %s DAY), '%s'), 23)".formatted(newColumnName, offsetBeforeDay, format));
                } else if (SourceTimeType.YYYY_MM_DD_HH_MM_SS_S4.equals(timeType)) {
                    sb.append("%s >= LEFT(DATE_FORMAT(DATE_SUB(NOW(), INTERVAL %s DAY), '%s'), 24)".formatted(newColumnName, offsetBeforeDay, format));
                } else if (SourceTimeType.YYYY_MM_DD_HH_MM_SS_S5.equals(timeType)) {
                    sb.append("%s >= LEFT(DATE_FORMAT(DATE_SUB(NOW(), INTERVAL %s DAY), '%s'), 25)".formatted(newColumnName, offsetBeforeDay, format));
                } else if (SourceTimeType.YYYY_MM_DD_HH_MM_SS_S6.equals(timeType)) {
                    sb.append("%s >= DATE_FORMAT(DATE_SUB(NOW(), INTERVAL %s DAY), '%s')".formatted(newColumnName, offsetBeforeDay, format));
                } else {
                    sb.append("%s >= DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL %s DAY), '%s')".formatted(newColumnName, offsetBeforeDay, format));
                }
            } else {
                throw new RuntimeException("MySQL增量字段不支持数据类型:" + dataType);
            }
        }
        return sb.toString();
    }
    
    @Override
    public String seatunnelProperties() {
        return """
                    properties {
                      maxPoolSize = 3
                      minPoolSize = 1
                      initialPoolSize = 1
                      maxIdleTime = 60
                      connectTimeout = 300000
                      socketTimeout = 300000
                    }
                """;
    }
}