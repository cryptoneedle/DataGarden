package com.cryptoneedle.garden.plugins.dameng;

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
import java.util.Locale;

/**
 * <p>description: 达梦数据源元数据提供者实现 </p>
 * <p>
 * 提供达梦数据库的元数据查询SQL定义，包括：
 * - 数据库(Schema)版本查询SQL
 * - Schema列表查询SQL
 * - 表和视图列表查询SQL
 * - 列信息查询SQL
 * - 统计信息查询SQL
 * </p>
 * <p>
 * 达梦数据库兼容 Oracle 数据字典，主要使用 ALL_* 视图进行元数据查询。
 * 具体的查询执行由SPI框架的SourceMetadataExecutor统一实现。
 * </p>
 *
 * @author CryptoNeedle
 * @date 2026-12-09
 */
public class DamengDataSourceProvider implements DataSourceProvider {
    
    private final String JDBC_URL_TEMPLATE = "jdbc:dm://%s:%s";
    private final String JDBC_URL_SCHEMA_TEMPLATE = "jdbc:dm://%s:%s/%s";
    private final String JDBC_URL_PROPERTIES = "?connectTimeout=30000&socketTimeout=120000";
    
    private final String FILTER_SYSTEM_SCHEMA_CONDITION = """
            AND t.owner NOT IN (
              'SYS', 'CTISYS', 'SYSAUDITOR', 'SYSSSO', 'SYSDBO', 'SYSJOB'
            )""";
    
    private final String FILTER_SYSTEM_TABLE_OWNER_CONDITION = """
            AND t.table_owner NOT IN (
              'SYS', 'CTISYS', 'SYSAUDITOR', 'SYSSSO', 'SYSDBO', 'SYSJOB'
            )""";
    
    @Override
    public String databaseType() {
        return "DM";
    }
    
    @Override
    public String buildJdbcUrl(SourceCatalog catalog) {
        String host;
        Integer port;
        if (catalog.getConfigSsh() != null) {
            host = CommonConstant.LOCAL_HOST;
            port = SshUtil.getForwardPort(catalog);
        } else {
            host = catalog.getHost();
            port = catalog.getPort();
        }
        
        String jdbcUrl;
        if (StringUtils.isNotBlank(catalog.getRoute())) {
            jdbcUrl = JDBC_URL_SCHEMA_TEMPLATE.formatted(host, port, catalog.getRoute());
        } else {
            jdbcUrl = JDBC_URL_TEMPLATE.formatted(host, port);
        }
        return jdbcUrl + JDBC_URL_PROPERTIES;
    }
    
    @Override
    public String databaseSql(String databaseName) {
        String searchDatabaseCondition = StringUtils.isNotBlank(databaseName) ?
                "AND t.owner = '%s'".formatted(databaseName) :
                "";
        return """
                SELECT t.owner                                                                                    AS "databaseName"        -- 数据库(Schema)
                     , SUM(CASE WHEN t.object_type IN ('TABLE', 'VIEW', 'MATERIALIZED VIEW') THEN 1 ELSE 0 END) AS "totalNum"            -- 总数(表数量+视图数量+物化视图数量)
                     , SUM(CASE WHEN t.object_type = 'TABLE' THEN 1 ELSE 0 END)                                 AS "tableNum"            -- 表数量
                     , SUM(CASE WHEN t.object_type = 'VIEW' THEN 1 ELSE 0 END)                                  AS "viewNum"             -- 视图数量
                     , SUM(CASE WHEN t.object_type = 'MATERIALIZED VIEW' THEN 1 ELSE 0 END)                     AS "materializedViewNum" -- 物化视图数量
                  FROM all_objects t
                 WHERE t.object_type IN ('TABLE', 'VIEW', 'MATERIALIZED VIEW')
                   %s
                   %s
                 GROUP BY t.owner
                 ORDER BY t.owner""".formatted(FILTER_SYSTEM_SCHEMA_CONDITION, searchDatabaseCondition);
    }
    
    @Override
    public String tableSql(String databaseName, String tableName) {
        String searchDatabaseCondition = StringUtils.isNotBlank(databaseName) ?
                "AND t.owner = '%s'".formatted(databaseName) :
                "";
        String searchTableCondition = StringUtils.isNotBlank(tableName) ?
                "AND t.table_name = '%s'".formatted(tableName) :
                "";
        return """
                SELECT t.owner         AS "databaseName" -- 数据库(Schema)
                     , t.table_name    AS "tableName"    -- 表
                     , c.comments      AS "comment"      -- 表说明
                     , 'TABLE'         AS "tableType"    -- 表类型 [TABLE("表"),VIEW("视图"),MATERIALIZED_VIEW("物化视图")]
                     , t.num_rows      AS "rowNum"       -- 数据量
                     , t.avg_row_len   AS "avgRowBytes"  -- 行平均占用空间(单位：Byte)
                     , t.last_analyzed AS "statisticDt"  -- 统计时间
                  FROM all_tables t
                         LEFT JOIN all_tab_comments c
                                   ON t.owner = c.owner
                                  AND t.table_name = c.table_name
                                  AND c.table_type = 'TABLE'
                 WHERE 1 = 1
                   %s
                   %s
                   %s
                 ORDER BY t.owner, t.table_name""".formatted(FILTER_SYSTEM_SCHEMA_CONDITION, searchDatabaseCondition, searchTableCondition);
    }
    
    @Override
    public String viewSql(String databaseName, String viewName) {
        String searchDatabaseCondition = StringUtils.isNotBlank(databaseName) ?
                "AND t.owner = '%s'".formatted(databaseName) :
                "";
        String searchViewCondition = StringUtils.isNotBlank(viewName) ?
                "AND t.view_name = '%s'".formatted(viewName) :
                "";
        return """
                SELECT t.owner      AS "databaseName" -- 数据库(Schema)
                     , t.view_name  AS "tableName"    -- 表
                     , c.comments   AS "comment"      -- 表说明
                     , 'VIEW'       AS "tableType"    -- 表类型 [TABLE("表"),VIEW("视图"),MATERIALIZED_VIEW("物化视图")]
                     , NULL         AS "rowNum"       -- 数据量
                     , NULL         AS "avgRowBytes"  -- 行平均占用空间(单位：Byte)
                     , NULL         AS "statisticDt"  -- 统计时间
                  FROM all_views t
                         LEFT JOIN all_tab_comments c
                                   ON t.owner = c.owner
                                  AND t.view_name = c.table_name
                                  AND c.table_type = 'VIEW'
                 WHERE 1 = 1
                   %s
                   %s
                   %s
                 ORDER BY t.owner, t.view_name""".formatted(FILTER_SYSTEM_SCHEMA_CONDITION, searchDatabaseCondition, searchViewCondition);
    }
    
    @Override
    public String materializedViewSql(String databaseName, String viewName) {
        String searchDatabaseCondition = StringUtils.isNotBlank(databaseName) ?
                "AND t.owner = '%s'".formatted(databaseName) :
                "";
        String searchViewCondition = StringUtils.isNotBlank(viewName) ?
                "AND t.mview_name = '%s'".formatted(viewName) :
                "";
        return """
                SELECT t.owner      AS "databaseName" -- 数据库(Schema)
                     , t.mview_name AS "tableName"    -- 表
                     , c.comments   AS "comment"      -- 表说明
                     , 'MATERIALIZED_VIEW' AS "tableType" -- 表类型 [TABLE("表"),VIEW("视图"),MATERIALIZED_VIEW("物化视图")]
                     , NULL         AS "rowNum"       -- 数据量
                     , NULL         AS "avgRowBytes"  -- 行平均占用空间(单位：Byte)
                     , NULL         AS "statisticDt"  -- 统计时间
                  FROM all_mviews t
                         LEFT JOIN all_tab_comments c
                                   ON t.owner = c.owner
                                  AND t.mview_name = c.table_name
                 WHERE 1 = 1
                   %s
                   %s
                   %s
                 ORDER BY t.owner, t.mview_name""".formatted(FILTER_SYSTEM_SCHEMA_CONDITION, searchDatabaseCondition, searchViewCondition);
    }
    
    @Override
    public String columnSql(String databaseName, String tableName) {
        String searchDatabaseCondition = StringUtils.isNotBlank(databaseName) ?
                "AND t.owner = '%s'".formatted(databaseName) :
                "";
        String searchTableCondition = StringUtils.isNotBlank(tableName) ?
                "AND t.table_name = '%s'".formatted(tableName) :
                "";
        return """
                SELECT t.owner           AS "databaseName"   -- 数据库(Schema)
                     , t.table_name      AS "tableName"      -- 表
                     , t.column_name     AS "columnName"     -- 字段
                     , c.comments        AS "comment"        -- 字段说明
                     , t.column_id       AS "sort"           -- 排序
                     , t.data_type       AS "dataType"       -- 数据类型
                     , t.data_length     AS "length"         -- 长度
                     , t.data_precision  AS "precision"      -- 精度
                     , t.data_scale      AS "scale"          -- 标度
                     , CASE WHEN t.nullable = 'Y' THEN 1 ELSE 0 END AS "notNull" -- 不可空
                     , NULL              AS "sampleNum"      -- 采样数据量
                     , NULL              AS "nullNum"        -- 采样空值数据量
                     , NULL              AS "distinctNum"    -- 采样基数
                     , NULL              AS "density"        -- 采样数据密度
                     , NULL              AS "minValue"       -- 采样最小值
                     , NULL              AS "maxValue"       -- 采样最大值
                     , NULL              AS "avgColumnBytes" -- 字段平均占用空间(单位：Byte)
                     , NULL              AS "statisticDt"    -- 统计时间
                  FROM all_tab_columns t
                         LEFT JOIN all_col_comments c
                                   ON t.owner = c.owner
                                  AND t.table_name = c.table_name
                                  AND t.column_name = c.column_name
                 WHERE 1 = 1
                   %s
                   %s
                   %s
                 ORDER BY t.owner, t.table_name, t.column_id, t.column_name""".formatted(FILTER_SYSTEM_SCHEMA_CONDITION, searchDatabaseCondition, searchTableCondition);
    }
    
    @Override
    public String primaryConstraintSql(String databaseName, String tableName) {
        String searchDatabaseCondition = StringUtils.isNotBlank(databaseName) ?
                "AND t.owner = '%s'".formatted(databaseName) :
                "";
        String searchTableCondition = StringUtils.isNotBlank(tableName) ?
                "AND t.table_name = '%s'".formatted(tableName) :
                "";
        return """
                SELECT t.owner              AS "databaseName"  -- 数据库(Schema)
                     , t.table_name         AS "tableName"     -- 表
                     , 'PRIMARY_CONSTRAINT' AS "dimensionType" -- 维度类型 [PRIMARY_CONSTRAINT("主键约束", 2),UNIQUE_CONSTRAINT("唯一键约束", 3),UNIQUE_INDEX("唯一索引", 4)]
                     , t.constraint_name    AS "dimensionName" -- 维度
                     , cc.column_name       AS "columnName"    -- 字段
                     , cc.position          AS "sort"          -- 排序
                  FROM all_constraints t
                         INNER JOIN all_cons_columns cc
                                    ON t.owner = cc.owner
                                   AND t.constraint_name = cc.constraint_name
                                   AND t.table_name = cc.table_name
                 WHERE t.constraint_type = 'P'
                   AND t.status = 'ENABLED'
                   %s
                   %s
                   %s
                 ORDER BY t.owner, t.table_name, t.constraint_name, cc.position""".formatted(FILTER_SYSTEM_SCHEMA_CONDITION, searchDatabaseCondition, searchTableCondition);
    }
    
    @Override
    public String uniqueConstraintSql(String databaseName, String tableName) {
        String searchDatabaseCondition = StringUtils.isNotBlank(databaseName) ?
                "AND t.owner = '%s'".formatted(databaseName) :
                "";
        String searchTableCondition = StringUtils.isNotBlank(tableName) ?
                "AND t.table_name = '%s'".formatted(tableName) :
                "";
        return """
                SELECT t.owner              AS "databaseName"  -- 数据库(Schema)
                     , t.table_name         AS "tableName"     -- 表
                     , 'UNIQUE_CONSTRAINT'  AS "dimensionType" -- 维度类型 [PRIMARY_CONSTRAINT("主键约束", 2),UNIQUE_CONSTRAINT("唯一键约束", 3),UNIQUE_INDEX("唯一索引", 4)]
                     , t.constraint_name    AS "dimensionName" -- 维度
                     , cc.column_name       AS "columnName"    -- 字段
                     , cc.position          AS "sort"          -- 排序
                  FROM all_constraints t
                         INNER JOIN all_cons_columns cc
                                    ON t.owner = cc.owner
                                   AND t.constraint_name = cc.constraint_name
                                   AND t.table_name = cc.table_name
                 WHERE t.constraint_type = 'U'
                   AND t.status = 'ENABLED'
                   %s
                   %s
                   %s
                 ORDER BY t.owner, t.table_name, t.constraint_name, cc.position""".formatted(FILTER_SYSTEM_SCHEMA_CONDITION, searchDatabaseCondition, searchTableCondition);
    }
    
    @Override
    public String uniqueIndexSql(String databaseName, String tableName) {
        String searchDatabaseCondition = StringUtils.isNotBlank(databaseName) ?
                "AND t.table_owner = '%s'".formatted(databaseName) :
                "";
        String searchTableCondition = StringUtils.isNotBlank(tableName) ?
                "AND t.table_name = '%s'".formatted(tableName) :
                "";
        return """
                SELECT t.table_owner    AS "databaseName"  -- 数据库(Schema)
                     , t.table_name     AS "tableName"     -- 表
                     , 'UNIQUE_INDEX'   AS "dimensionType" -- 维度类型 [PRIMARY_CONSTRAINT("主键约束", 2),UNIQUE_CONSTRAINT("唯一键约束", 3),UNIQUE_INDEX("唯一索引", 4)]
                     , t.index_name     AS "dimensionName" -- 维度
                     , c.column_name    AS "columnName"    -- 字段
                     , c.column_position AS "sort"         -- 排序
                  FROM all_indexes t
                         INNER JOIN all_ind_columns c
                                    ON t.owner = c.index_owner
                                   AND t.index_name = c.index_name
                                   AND t.table_owner = c.table_owner
                                   AND t.table_name = c.table_name
                 WHERE t.uniqueness = 'UNIQUE'
                   AND NOT EXISTS (
                       SELECT 1
                         FROM all_constraints con
                        WHERE con.owner = t.table_owner
                          AND con.table_name = t.table_name
                          AND con.constraint_name = t.index_name
                          AND con.constraint_type IN ('P', 'U')
                   )
                   %s
                   %s
                   %s
                 ORDER BY t.table_owner, t.table_name, t.index_name, c.column_position""".formatted(FILTER_SYSTEM_TABLE_OWNER_CONDITION, searchDatabaseCondition, searchTableCondition);
    }
    
    @Override
    public void transform(SourceColumn column) {
        String dataType = column.getDataType();
        String upperDataType = dataType == null ? "" : dataType.trim().toUpperCase(Locale.ROOT);
        String typeBase = normalizeBaseType(upperDataType);
        
        Long length = column.getLength();
        Long precision = column.getPrecision();
        Long scale = column.getScale();
        
        DorisDataType dorisDataType = null;
        Long dorisLength = null;
        Long dorisPrecision = null;
        Long dorisScale = null;
        
        if (typeBase.startsWith("INTERVAL")) {
            // Doris不支持INTERVAL类型，转换为字符串
            dorisDataType = DorisDataType.STRING;
        } else if (typeBase.startsWith("TIMESTAMP") || typeBase.startsWith("DATETIME")) {
            // 带时区类型在SeaTunnel查询中会CAST为TIMESTAMP，Doris侧统一使用DATETIME接收，时区信息会丢失
            dorisDataType = DorisDataType.DATETIME;
            if (scale == null) {
                dorisScale = 6L;
            } else {
                dorisScale = Math.min(Math.max(scale, 0), 6);
            }
        } else if (typeBase.startsWith("TIME")) {
            // Doris不支持TIME类型，转换为字符串
            dorisDataType = DorisDataType.STRING;
        } else {
            switch (typeBase) {
                // ============ 布尔/位类型 ============
                case "BIT", "BOOLEAN", "BOOL" -> {
                    dorisDataType = DorisDataType.BOOLEAN;
                }
                // ============ 整数类型 ============
                case "TINYINT", "BYTE" -> {
                    dorisDataType = DorisDataType.TINYINT;
                }
                case "SMALLINT" -> {
                    dorisDataType = DorisDataType.SMALLINT;
                }
                case "INT", "INTEGER", "PLS_INTEGER" -> {
                    dorisDataType = DorisDataType.INT;
                }
                case "BIGINT" -> {
                    dorisDataType = DorisDataType.BIGINT;
                }
                // ============ 浮点类型 ============
                case "REAL" -> {
                    // 与Oracle插件保持一致，REAL映射为DOUBLE
                    dorisDataType = DorisDataType.DOUBLE;
                }
                case "BINARY_FLOAT" -> {
                    dorisDataType = DorisDataType.FLOAT;
                }
                case "FLOAT", "DOUBLE", "DOUBLE PRECISION", "BINARY_DOUBLE" -> {
                    dorisDataType = DorisDataType.DOUBLE;
                }
                // ============ 精确数值类型 ============
                case "NUMBER", "NUMERIC" -> {
                    if (precision == null || precision <= 0) {
                        // 未指定精度的NUMBER类型，转换为字符串避免精度损失
                        dorisDataType = DorisDataType.VARCHAR;
                        dorisLength = 50L;
                    } else if (scale == null || scale == 0) {
                        dorisDataType = integerType(precision);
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
                    } else {
                        // scale小于0时，Doris按整数处理
                        dorisDataType = integerType(precision - scale);
                    }
                }
                case "DECIMAL", "DEC" -> {
                    if (precision == null || precision <= 0) {
                        // 未指定精度的DECIMAL类型，转换为字符串避免精度损失
                        dorisDataType = DorisDataType.VARCHAR;
                        dorisLength = 50L;
                    } else {
                        dorisDataType = DorisDataType.DECIMAL;
                        dorisPrecision = precision;
                        dorisScale = scale == null ? 0L : scale;
                    }
                }
                // ============ 日期时间类型 ============
                case "DATE" -> {
                    // 与Oracle插件保持一致，DATE统一映射为DATETIME
                    dorisDataType = DorisDataType.DATETIME;
                }
                // ============ 字符类型 ============
                case "CHAR", "CHARACTER", "NCHAR" -> {
                    dorisDataType = DorisDataType.CHAR;
                    if (length != null && length > 0) {
                        dorisLength = length * 4;
                    }
                }
                case "VARCHAR", "VARCHAR2", "NVARCHAR", "NVARCHAR2",
                     "CHARACTER VARYING", "NCHAR VARYING" -> {
                    dorisDataType = DorisDataType.VARCHAR;
                    if (length != null && length > 0) {
                        dorisLength = length * 4;
                    }
                }
                case "TEXT", "LONG", "LONG VARCHAR", "LONGVARCHAR", "CLOB", "NCLOB" -> {
                    dorisDataType = DorisDataType.STRING;
                }
                // ============ 二进制/大字段类型 ============
                case "BINARY", "VARBINARY", "LONGVARBINARY", "LONG VARBINARY",
                     "BINARY VARYING", "BIT VARYING", "RAW", "LONG RAW",
                     "IMAGE", "BLOB", "BFILE" -> {
                    dorisDataType = DorisDataType.STRING;
                }
                // ============ 其他类型 ============
                case "YEAR" -> {
                    dorisDataType = DorisDataType.SMALLINT;
                }
                case "ROWID", "UROWID", "XML", "XMLTYPE", "GEOMETRY", "GEOGRAPHY",
                     "ARRAY", "SARRAY", "CLASS", "TYPE", "REF" -> {
                    dorisDataType = DorisDataType.STRING;
                }
                default -> {
                    // 未识别的类型保持未映射，由上层记录错误
                }
            }
        }
        
        column.setTransDataType(dorisDataType);
        column.setTransLength(dorisLength);
        column.setTransPrecision(dorisPrecision);
        column.setTransScale(dorisScale);
        column.setTransSort(column.getSort());
    }
    
    /**
     * 根据精度选择整数类型
     */
    private DorisDataType integerType(Long precision) {
        if (precision == null || precision < 3) {
            return DorisDataType.TINYINT;
        } else if (precision < 5) {
            return DorisDataType.SMALLINT;
        } else if (precision < 10) {
            return DorisDataType.INT;
        } else if (precision < 19) {
            return DorisDataType.BIGINT;
        } else {
            return DorisDataType.LARGEINT;
        }
    }
    
    /**
     * 去除数据类型中的参数部分，例如：TIMESTAMP(6) -> TIMESTAMP
     */
    private String normalizeBaseType(String dataType) {
        if (StringUtils.isBlank(dataType)) {
            return "";
        }
        int index = dataType.indexOf('(');
        return index > 0 ? dataType.substring(0, index).trim() : dataType;
    }
    
    @Override
    public String selectColumnExpression(SourceColumn column) {
        String delimiter = identifierDelimiter();
        String expression = delimiter + column.getId().getColumnName() + delimiter;
        String dataType = column.getDataType() == null ? "" : column.getDataType().trim().toUpperCase(Locale.ROOT);
        boolean dateTimeType = dataType.startsWith("DATETIME") || dataType.startsWith("TIMESTAMP");
        if (dateTimeType && dataType.contains("TIME ZONE")) {
            expression = "CAST(" + expression + " AS TIMESTAMP)";
        }
        return expression + " AS " + delimiter + column.getTransColumnName() + delimiter;
    }
    
    @Override
    public String identifierDelimiter() {
        return "\"";
    }
    
    @Override
    public String timeTypeFormat(SourceTimeType incrementType) {
        if (SourceTimeType.YYYYMMDD.equals(incrementType)) {
            return "YYYYMMDD";
        } else if (SourceTimeType.YYYY_MM_DD.equals(incrementType)) {
            return "YYYY-MM-DD";
        } else if (SourceTimeType.YYYYMMDDHHMMSS.equals(incrementType)) {
            return "YYYYMMDDHH24MISS";
        } else if (SourceTimeType.YYYY_MM_DD_HH_MM_SS.equals(incrementType)) {
            return "YYYY-MM-DD HH24:MI:SS";
        } else if (SourceTimeType.YYYY_MM_DD_HH_MM_SS_S1.equals(incrementType)) {
            return "YYYY-MM-DD HH24:MI:SS.FF1";
        } else if (SourceTimeType.YYYY_MM_DD_HH_MM_SS_S2.equals(incrementType)) {
            return "YYYY-MM-DD HH24:MI:SS.FF2";
        } else if (SourceTimeType.YYYY_MM_DD_HH_MM_SS_S3.equals(incrementType)) {
            return "YYYY-MM-DD HH24:MI:SS.FF3";
        } else if (SourceTimeType.YYYY_MM_DD_HH_MM_SS_S4.equals(incrementType)) {
            return "YYYY-MM-DD HH24:MI:SS.FF4";
        } else if (SourceTimeType.YYYY_MM_DD_HH_MM_SS_S5.equals(incrementType)) {
            return "YYYY-MM-DD HH24:MI:SS.FF5";
        } else if (SourceTimeType.YYYY_MM_DD_HH_MM_SS_S6.equals(incrementType)) {
            return "YYYY-MM-DD HH24:MI:SS.FF6";
        }
        throw new RuntimeException("未配置时间格式");
    }
    
    @Override
    public String incrementCondition(List<SourceColumn> columns, String offsetBeforeDay) {
        String delimiter = identifierDelimiter();
        String dataType;
        String typeBase;
        SourceTimeType timeType;
        StringBuilder sb = new StringBuilder();
        
        for (int i = 0; i < columns.size(); i++) {
            if (i == 0) {
                sb.append(" ${collectAll} WHERE ");
            } else {
                sb.append(" OR ");
            }
            SourceColumn column = columns.get(i);
            dataType = column.getDataType() == null ? "" : column.getDataType()
                                                                            .trim()
                                                                            .toUpperCase(Locale.ROOT);
            typeBase = normalizeBaseType(dataType);
            String newColumnName = delimiter + column.getId().getColumnName() + delimiter;
            if (typeBase.startsWith("DATE") || typeBase.startsWith("TIMESTAMP") || typeBase.startsWith("DATETIME")) {
                // 日期时间类型：直接比较
                sb.append("%s >= TRUNC(SYSDATE) - %s".formatted(newColumnName, offsetBeforeDay));
            } else if (Strings.CI.equalsAny(typeBase, "CHAR", "CHARACTER", "NCHAR", "VARCHAR", "VARCHAR2", "NVARCHAR", "NVARCHAR2")) {
                // 字符串类型：按配置的时间格式转换后比较
                timeType = column.getTimeType();
                sb.append("%s >= TO_CHAR(TRUNC(SYSDATE) - %s, '%s')".formatted(newColumnName, offsetBeforeDay, timeTypeFormat(timeType)));
            } else {
                throw new RuntimeException("达梦增量字段不支持数据类型:" + column.getDataType());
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
