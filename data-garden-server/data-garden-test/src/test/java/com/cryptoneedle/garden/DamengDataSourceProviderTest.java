package com.cryptoneedle.garden;

import com.cryptoneedle.garden.common.enums.DorisDataType;
import com.cryptoneedle.garden.common.enums.SourceTimeType;
import com.cryptoneedle.garden.common.key.source.SourceCatalogKey;
import com.cryptoneedle.garden.common.key.source.SourceColumnKey;
import com.cryptoneedle.garden.infrastructure.entity.source.SourceCatalog;
import com.cryptoneedle.garden.infrastructure.entity.source.SourceColumn;
import com.cryptoneedle.garden.plugins.dameng.DamengDataSourceProvider;
import com.cryptoneedle.garden.spi.DataSourceSpiLoader;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * <p>description: 达梦数据源插件测试 </p>
 *
 * @author CryptoNeedle
 * @date 2026-12-09
 */
class DamengDataSourceProviderTest {
    
    private final DamengDataSourceProvider provider = new DamengDataSourceProvider();
    
    @Test
    @DisplayName("SPI加载达梦插件")
    void spiLoadsDameng() {
        assertTrue(DataSourceSpiLoader.isSupported("DM"));
    }
    
    @Test
    @DisplayName("构建带Schema的JDBC连接")
    void buildJdbcUrlWithSchema() {
        SourceCatalog catalog = SourceCatalog.builder()
                                             .id(SourceCatalogKey.builder().catalogName("dm_test").build())
                                             .host("10.0.0.1")
                                             .port(5236)
                                             .route("TEST")
                                             .build();
        
        assertEquals("jdbc:dm://10.0.0.1:5236/TEST?connectTimeout=30000&socketTimeout=120000",
                provider.buildJdbcUrl(catalog));
    }
    
    @Test
    @DisplayName("构建不带Schema的JDBC连接")
    void buildJdbcUrlWithoutSchema() {
        SourceCatalog catalog = SourceCatalog.builder()
                                             .id(SourceCatalogKey.builder().catalogName("dm_test").build())
                                             .host("10.0.0.1")
                                             .port(5236)
                                             .route("")
                                             .build();
        
        assertEquals("jdbc:dm://10.0.0.1:5236?connectTimeout=30000&socketTimeout=120000",
                provider.buildJdbcUrl(catalog));
    }
    
    @Test
    @DisplayName("NUMBER：按精度映射为DECIMAL")
    void transformNumberWithScale() {
        SourceColumn column = column("AMOUNT", "NUMBER", null, 10L, 2L);
        
        provider.transform(column);
        
        assertEquals(DorisDataType.DECIMAL, column.getTransDataType());
        assertEquals(10L, column.getTransPrecision().longValue());
        assertEquals(2L, column.getTransScale().longValue());
    }
    
    @Test
    @DisplayName("NUMBER：整数精度映射为LARGEINT")
    void transformNumberInteger() {
        SourceColumn column = column("ID", "NUMBER", null, 38L, 0L);
        
        provider.transform(column);
        
        assertEquals(DorisDataType.LARGEINT, column.getTransDataType());
    }
    
    @Test
    @DisplayName("NUMBER：未指定精度映射为VARCHAR")
    void transformNumberWithoutPrecision() {
        SourceColumn column = column("VALUE", "NUMBER", null, null, null);
        
        provider.transform(column);
        
        assertEquals(DorisDataType.VARCHAR, column.getTransDataType());
        assertEquals(50L, column.getTransLength().longValue());
    }
    
    @Test
    @DisplayName("VARCHAR2：映射为VARCHAR")
    void transformVarchar2() {
        SourceColumn column = column("NAME", "VARCHAR2", 100L, null, null);
        
        provider.transform(column);
        
        assertEquals(DorisDataType.VARCHAR, column.getTransDataType());
        assertEquals(400L, column.getTransLength().longValue());
    }
    
    @Test
    @DisplayName("CHAR：映射为CHAR")
    void transformChar() {
        SourceColumn column = column("CODE", "CHAR", 10L, null, null);
        
        provider.transform(column);
        
        assertEquals(DorisDataType.CHAR, column.getTransDataType());
        assertEquals(40L, column.getTransLength().longValue());
    }
    
    @Test
    @DisplayName("DECIMAL：映射为DECIMAL")
    void transformDecimal() {
        SourceColumn column = column("AMOUNT", "DECIMAL", null, 10L, 2L);
        
        provider.transform(column);
        
        assertEquals(DorisDataType.DECIMAL, column.getTransDataType());
        assertEquals(10L, column.getTransPrecision().longValue());
        assertEquals(2L, column.getTransScale().longValue());
    }
    
    @Test
    @DisplayName("REAL：映射为DOUBLE")
    void transformReal() {
        SourceColumn column = column("RATE", "REAL", null, null, null);
        
        provider.transform(column);
        
        assertEquals(DorisDataType.DOUBLE, column.getTransDataType());
    }
    
    @Test
    @DisplayName("TIMESTAMP：映射为DATETIME(6)")
    void transformTimestamp() {
        SourceColumn column = column("CREATE_TIME", "TIMESTAMP", null, null, null);
        
        provider.transform(column);
        
        assertEquals(DorisDataType.DATETIME, column.getTransDataType());
        assertEquals(6L, column.getTransScale().longValue());
    }
    
    @Test
    @DisplayName("DATE：映射为DATETIME")
    void transformDate() {
        SourceColumn column = column("BIZ_DATE", "DATE", null, null, null);
        
        provider.transform(column);
        
        assertEquals(DorisDataType.DATETIME, column.getTransDataType());
    }
    
    @Test
    @DisplayName("BIT：映射为BOOLEAN")
    void transformBit() {
        SourceColumn column = column("ENABLED", "BIT", null, null, null);
        
        provider.transform(column);
        
        assertEquals(DorisDataType.BOOLEAN, column.getTransDataType());
    }
    
    @Test
    @DisplayName("CLOB：映射为STRING")
    void transformClob() {
        SourceColumn column = column("CONTENT", "CLOB", null, null, null);
        
        provider.transform(column);
        
        assertEquals(DorisDataType.STRING, column.getTransDataType());
    }
    
    @Test
    @DisplayName("DATETIME WITH TIME ZONE：映射为DATETIME")
    void transformDatetimeWithTimeZone() {
        SourceColumn column = column("CREATE_TIME", "DATETIME WITH TIME ZONE", null, null, 3L);
        
        provider.transform(column);
        
        assertEquals(DorisDataType.DATETIME, column.getTransDataType());
        assertEquals(3L, column.getTransScale().longValue());
    }
    
    @Test
    @DisplayName("带时区的TIMESTAMP：映射为DATETIME")
    void transformTimestampWithTimeZone() {
        SourceColumn column = column("CREATE_TIME", "TIMESTAMP WITH TIME ZONE", null, null, null);
        
        provider.transform(column);
        
        assertEquals(DorisDataType.DATETIME, column.getTransDataType());
        assertEquals(6L, column.getTransScale().longValue());
    }
    
    @Test
    @DisplayName("未知类型：保持未映射")
    void transformUnknownType() {
        SourceColumn column = column("UNKNOWN", "UNKNOWN_TYPE", null, null, null);
        
        provider.transform(column);
        
        assertNull(column.getTransDataType());
    }
    
    @Test
    @DisplayName("增量条件：日期字段")
    void incrementConditionDate() {
        SourceColumn column = column("CREATE_TIME", "DATE", null, null, null);
        
        assertEquals(" ${collectAll} WHERE \"CREATE_TIME\" >= TRUNC(SYSDATE) - 7",
                provider.incrementCondition(List.of(column), "7"));
    }
    
    @Test
    @DisplayName("增量条件：字符串日期字段")
    void incrementConditionString() {
        SourceColumn column = column("CREATE_TIME", "VARCHAR2", 20L, null, null)
                .setTimeType(SourceTimeType.YYYY_MM_DD_HH_MM_SS);
        
        assertEquals(" ${collectAll} WHERE \"CREATE_TIME\" >= TO_CHAR(TRUNC(SYSDATE) - 7, 'YYYY-MM-DD HH24:MI:SS')",
                provider.incrementCondition(List.of(column), "7"));
    }
    
    @Test
    @DisplayName("SeaTunnel查询：DATETIME WITH TIME ZONE使用CAST转TIMESTAMP")
    void selectColumnExpressionDateTimeWithTimeZone() {
        SourceColumn column = column("CREATE_TIME", "DATETIME WITH TIME ZONE", null, null, null)
                .setTransColumnName("create_time");
        
        assertEquals("CAST(\"CREATE_TIME\" AS TIMESTAMP) AS \"create_time\"",
                provider.selectColumnExpression(column));
    }
    
    @Test
    @DisplayName("SeaTunnel查询：TIMESTAMP WITH TIME ZONE使用CAST转TIMESTAMP")
    void selectColumnExpressionTimestampWithTimeZone() {
        SourceColumn column = column("CREATE_TIME", "TIMESTAMP WITH TIME ZONE", null, null, null)
                .setTransColumnName("create_time");
        
        assertEquals("CAST(\"CREATE_TIME\" AS TIMESTAMP) AS \"create_time\"",
                provider.selectColumnExpression(column));
    }
    
    @Test
    @DisplayName("SeaTunnel查询：TIMESTAMP WITH LOCAL TIME ZONE使用CAST转TIMESTAMP")
    void selectColumnExpressionTimestampWithLocalTimeZone() {
        SourceColumn column = column("CREATE_TIME", "TIMESTAMP WITH LOCAL TIME ZONE", null, null, null)
                .setTransColumnName("create_time");
        
        assertEquals("CAST(\"CREATE_TIME\" AS TIMESTAMP) AS \"create_time\"",
                provider.selectColumnExpression(column));
    }
    
    @Test
    @DisplayName("SeaTunnel查询：时区类型忽略大小写和首尾空格")
    void selectColumnExpressionDateTimeWithTimeZoneIgnoreCase() {
        SourceColumn column = column("CREATE_TIME", " datetime with time zone ", null, null, null)
                .setTransColumnName("create_time");
        
        assertEquals("CAST(\"CREATE_TIME\" AS TIMESTAMP) AS \"create_time\"",
                provider.selectColumnExpression(column));
    }
    
    @Test
    @DisplayName("SeaTunnel查询：普通类型保持原样")
    void selectColumnExpressionNormalType() {
        SourceColumn column = column("USER_NAME", "VARCHAR2", 100L, null, null)
                .setTransColumnName("user_name");
        
        assertEquals("\"USER_NAME\" AS \"user_name\"",
                provider.selectColumnExpression(column));
    }
    
    @Test
    @DisplayName("SeaTunnel查询：数据类型为空保持原样")
    void selectColumnExpressionNullType() {
        SourceColumn column = column("USER_NAME", null, 100L, null, null)
                .setTransColumnName("user_name");
        
        assertEquals("\"USER_NAME\" AS \"user_name\"",
                provider.selectColumnExpression(column));
    }
    
    private SourceColumn column(String columnName, String dataType, Long length, Long precision, Long scale) {
        return new SourceColumn()
                .setId(SourceColumnKey.builder()
                                      .catalogName("dm_test")
                                      .databaseName("TEST")
                                      .tableName("T_USER")
                                      .columnName(columnName)
                                      .build())
                .setDataType(dataType)
                .setLength(length)
                .setPrecision(precision)
                .setScale(scale)
                .setSort(1L);
    }
}
