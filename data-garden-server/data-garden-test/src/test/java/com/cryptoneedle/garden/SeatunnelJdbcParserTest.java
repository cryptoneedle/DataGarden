package com.cryptoneedle.garden;

import com.cryptoneedle.garden.core.ds.SeatunnelJdbcParser;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * <p>description: Seatunnel-JDBC解析器测试 </p>
 *
 * @author CryptoNeedle
 * @date 2026-12-08
 */
class SeatunnelJdbcParserTest {
    
    private final ObjectMapper objectMapper = new ObjectMapper();
    private SeatunnelJdbcParser parser;
    
    @BeforeEach
    void setUp() {
        parser = new SeatunnelJdbcParser(objectMapper);
    }
    
    @Test
    @DisplayName("Oracle SID：提取连接信息、database和table")
    void parseOracleSid() throws Exception {
        String script = """
                env {
                  job.mode = "BATCH"
                }
                
                source {
                  Jdbc {
                    result_table_name = "source_data"
                    url = "jdbc:oracle:thin:@10.212.30.71:1521:prd"
                    driver = oracle.jdbc.driver.OracleDriver
                    user = "HU_SJH"
                    password = "HU1126SJH"
                    connection_check_timeout_sec = 100000
                    fetch_size = 5000
                    query = \"\"\"SELECT "PRDCT_RTG_NAME" AS "prdct_rtg_name","EQ_NAME" AS "eq_name" FROM "TOTALPLANT"."IP_PRDCT_RTG"\"\"\"
                    properties {
                      maxPoolSize = 5
                    }
                  }
                }
                
                sink {
                  Doris {
                    source_table_name = "source_data"
                    table = "ods_mes_ip_prdct_rtg_e"
                  }
                }
                """;
        
        SeatunnelJdbcParser.ParseResult result = parser.parse(taskParams(script));
        
        assertEquals(SeatunnelJdbcParser.Status.JDBC, result.status());
        SeatunnelJdbcParser.JdbcConfig config = result.config();
        assertNotNull(config);
        assertEquals("10.212.30.71", config.host());
        assertEquals(1521, config.port().intValue());
        assertEquals("ORACLE", config.databaseType());
        assertEquals("SID", config.connectType());
        assertEquals("prd", config.route());
        assertEquals("HU_SJH", config.username());
        assertEquals("HU1126SJH", config.password());
        assertEquals("TOTALPLANT", config.databaseName());
        assertEquals("IP_PRDCT_RTG", config.tableName());
        assertEquals("ods_mes_ip_prdct_rtg_e", config.dorisTable());
    }
    
    @Test
    @DisplayName("Oracle Service Name：识别SERVICE_NAME连接类型")
    void parseOracleServiceName() throws Exception {
        String script = """
                source {
                  JDBC {
                    url = "jdbc:oracle:thin:@//10.212.30.71:1521/ORCLPDB1"
                    driver = "oracle.jdbc.OracleDriver"
                    user = "APP"
                    password = "pwd"
                    query = \"\"\"SELECT * FROM "APP"."USER_T"\"\"\"
                  }
                }
                """;
        
        SeatunnelJdbcParser.ParseResult result = parser.parse(taskParams(script));
        
        assertEquals(SeatunnelJdbcParser.Status.JDBC, result.status());
        SeatunnelJdbcParser.JdbcConfig config = result.config();
        assertEquals("SERVICE_NAME", config.connectType());
        assertEquals("ORCLPDB1", config.route());
        assertEquals("APP", config.databaseName());
        assertEquals("USER_T", config.tableName());
    }
    
    @Test
    @DisplayName("MySQL：URL无库名时从SQL限定名补全route和database")
    void parseMysqlWithoutDatabaseInUrl() throws Exception {
        String script = """
                source {
                  JDBC {
                    url = "jdbc:mysql://10.212.9.17:3306/?useSSL=false"
                    driver = "com.mysql.cj.jdbc.Driver"
                    user = "dl_ingest"
                    password = "pwd"
                    query = \"\"\"SELECT * FROM hap_hse_hhht.hse_work_ticket\"\"\"
                  }
                }
                """;
        
        SeatunnelJdbcParser.ParseResult result = parser.parse(taskParams(script));
        
        assertEquals(SeatunnelJdbcParser.Status.JDBC, result.status());
        SeatunnelJdbcParser.JdbcConfig config = result.config();
        assertEquals("MYSQL", config.databaseType());
        assertEquals("DIRECT", config.connectType());
        assertEquals(3306, config.port().intValue());
        assertEquals("hap_hse_hhht", config.route());
        assertEquals("hap_hse_hhht", config.databaseName());
        assertEquals("hse_work_ticket", config.tableName());
    }
    
    @Test
    @DisplayName("MySQL：table_path写法不依赖query")
    void parseMysqlTablePath() throws Exception {
        String script = """
                source {
                  JDBC {
                    plugin_output = "source_data"
                    url = "jdbc:mysql://10.212.9.17:3306/hap_cbs_hhht?useUnicode=true"
                    driver = "com.mysql.cj.jdbc.Driver"
                    user = "dl_ingest"
                    password = "pwd"
                    table_path = "hap_cbs_hhht.cbs_personinfoacc"
                  }
                }
                """;
        
        SeatunnelJdbcParser.ParseResult result = parser.parse(taskParams(script));
        
        assertEquals(SeatunnelJdbcParser.Status.JDBC, result.status());
        SeatunnelJdbcParser.JdbcConfig config = result.config();
        assertEquals("hap_cbs_hhht", config.route());
        assertEquals("hap_cbs_hhht", config.databaseName());
        assertEquals("cbs_personinfoacc", config.tableName());
    }
    
    @Test
    @DisplayName("达梦：识别schema参数和表名")
    void parseDm() throws Exception {
        String script = """
                source {
                  Jdbc {
                    url = "jdbc:dm://10.212.0.44:5236?schema=ZHGLJCSJ_DJX"
                    driver = "dm.jdbc.driver.DmDriver"
                    user = "SYSDBA"
                    password = "pwd"
                    query = \"\"\"SELECT * FROM "ZHGLJCSJ_DJX"."T_USER" \"\"\"
                  }
                }
                """;
        
        SeatunnelJdbcParser.ParseResult result = parser.parse(taskParams(script));
        
        assertEquals(SeatunnelJdbcParser.Status.JDBC, result.status());
        SeatunnelJdbcParser.JdbcConfig config = result.config();
        assertEquals("DM", config.databaseType());
        assertEquals(5236, config.port().intValue());
        assertEquals("ZHGLJCSJ_DJX", config.route());
        assertEquals("ZHGLJCSJ_DJX", config.databaseName());
        assertEquals("T_USER", config.tableName());
    }
    
    @Test
    @DisplayName("达梦：URL带schema且表名未限定schema")
    void parseDmWithQuerySchemaAndUnqualifiedTable() throws Exception {
        String script = """
                source {
                  Jdbc {
                    url = "jdbc:dm://10.212.0.44:5236?schema=ZHGLJCSJ_DJX"
                    driver = "dm.jdbc.driver.DmDriver"
                    user = "SYSDBA"
                    password = "pwd"
                    query = \"\"\"SELECT * FROM T_USER\"\"\"
                  }
                }
                """;
        
        SeatunnelJdbcParser.ParseResult result = parser.parse(taskParams(script));
        
        assertEquals(SeatunnelJdbcParser.Status.JDBC, result.status());
        SeatunnelJdbcParser.JdbcConfig config = result.config();
        assertEquals("DM", config.databaseType());
        assertEquals("ZHGLJCSJ_DJX", config.route());
        assertEquals("ZHGLJCSJ_DJX", config.databaseName());
        assertEquals("T_USER", config.tableName());
    }
    
    @Test
    @DisplayName("达梦：URL路径带schema且表名未限定schema")
    void parseDmWithPathSchemaAndUnqualifiedTable() throws Exception {
        String script = """
                source {
                  Jdbc {
                    url = "jdbc:dm://10.212.0.44:5236/ZHGLJCSJ_DJX?connectTimeout=30000"
                    driver = "dm.jdbc.driver.DmDriver"
                    user = "SYSDBA"
                    password = "pwd"
                    query = \"\"\"SELECT * FROM T_USER\"\"\"
                  }
                }
                """;
        
        SeatunnelJdbcParser.ParseResult result = parser.parse(taskParams(script));
        
        assertEquals(SeatunnelJdbcParser.Status.JDBC, result.status());
        SeatunnelJdbcParser.JdbcConfig config = result.config();
        assertEquals("DM", config.databaseType());
        assertEquals("ZHGLJCSJ_DJX", config.route());
        assertEquals("ZHGLJCSJ_DJX", config.databaseName());
        assertEquals("T_USER", config.tableName());
    }
    
    @Test
    @DisplayName("达梦：URL无schema时从SQL限定名补全")
    void parseDmWithoutSchemaAndQualifiedTable() throws Exception {
        String script = """
                source {
                  Jdbc {
                    url = "jdbc:dm://10.212.0.44:5236"
                    driver = "dm.jdbc.driver.DmDriver"
                    user = "SYSDBA"
                    password = "pwd"
                    query = \"\"\"SELECT * FROM "ZHGLJCSJ_DJX"."T_USER" \"\"\"
                  }
                }
                """;
        
        SeatunnelJdbcParser.ParseResult result = parser.parse(taskParams(script));
        
        assertEquals(SeatunnelJdbcParser.Status.JDBC, result.status());
        SeatunnelJdbcParser.JdbcConfig config = result.config();
        assertEquals("DM", config.databaseType());
        assertEquals("ZHGLJCSJ_DJX", config.route());
        assertEquals("ZHGLJCSJ_DJX", config.databaseName());
        assertEquals("T_USER", config.tableName());
    }
    
    @Test
    @DisplayName("SQLServer：识别databaseName参数")
    void parseSqlserver() throws Exception {
        String script = """
                source {
                  Jdbc {
                    url = "jdbc:sqlserver://10.212.30.23:1433;databaseName=AM_log;encrypt=true;trustServerCertificate=true;"
                    driver = "com.microsoft.sqlserver.jdbc.SQLServerDriver"
                    user = "sa"
                    password = "pwd"
                    query = \"\"\"SELECT * FROM dbo.AM_LOG_T\"\"\"
                  }
                }
                """;
        
        SeatunnelJdbcParser.ParseResult result = parser.parse(taskParams(script));
        
        assertEquals(SeatunnelJdbcParser.Status.JDBC, result.status());
        SeatunnelJdbcParser.JdbcConfig config = result.config();
        assertEquals("SQLSERVER", config.databaseType());
        assertEquals(1433, config.port().intValue());
        assertEquals("AM_log", config.route());
        assertEquals("dbo", config.databaseName());
        assertEquals("AM_LOG_T", config.tableName());
    }
    
    @Test
    @DisplayName("非JDBC的Seatunnel任务返回NOT_JDBC")
    void parseNonJdbc() throws Exception {
        String script = """
                source {
                  Http {
                    url = "https://example.com/api"
                    method = "POST"
                  }
                }
                """;
        
        SeatunnelJdbcParser.ParseResult result = parser.parse(taskParams(script));
        
        assertEquals(SeatunnelJdbcParser.Status.NOT_JDBC, result.status());
        assertNull(result.config());
    }
    
    @Test
    @DisplayName("兼容source直接配置plugin_name=Jdbc")
    void parsePluginNameJdbc() throws Exception {
        String script = """
                source {
                  plugin_name = "Jdbc"
                  url = "jdbc:postgresql://10.0.0.1:5432/demo"
                  driver = "org.postgresql.Driver"
                  user = "postgres"
                  password = "pwd"
                  query = \"\"\"SELECT * FROM public.demo_table\"\"\"
                }
                """;
        
        SeatunnelJdbcParser.ParseResult result = parser.parse(taskParams(script));
        
        assertEquals(SeatunnelJdbcParser.Status.JDBC, result.status());
        SeatunnelJdbcParser.JdbcConfig config = result.config();
        assertEquals("POSTGRESQL", config.databaseType());
        assertEquals("demo", config.route());
        assertEquals("public", config.databaseName());
        assertEquals("demo_table", config.tableName());
    }
    
    @Test
    @DisplayName("非Doris sink不写入dorisTable")
    void parseNonDorisSink() throws Exception {
        String script = """
                source {
                  Jdbc {
                    url = "jdbc:mysql://10.0.0.1:3306/demo"
                    driver = "com.mysql.cj.jdbc.Driver"
                    user = "root"
                    password = "pwd"
                    query = \"\"\"SELECT * FROM demo.demo_table\"\"\"
                  }
                }
                
                sink {
                  Console {
                    source_table_name = "source_data"
                  }
                }
                """;
        
        SeatunnelJdbcParser.ParseResult result = parser.parse(taskParams(script));
        
        assertEquals(SeatunnelJdbcParser.Status.JDBC, result.status());
        assertNull(result.config().dorisTable());
    }
    
    @Test
    @DisplayName("兼容sink直接配置plugin_name=Doris")
    void parsePluginNameDoris() throws Exception {
        String script = """
                source {
                  Jdbc {
                    url = "jdbc:mysql://10.0.0.1:3306/demo"
                    driver = "com.mysql.cj.jdbc.Driver"
                    user = "root"
                    password = "pwd"
                    query = \"\"\"SELECT * FROM demo.demo_table\"\"\"
                  }
                }
                
                sink {
                  plugin_name = "Doris"
                  table = "ods_demo_table_e"
                }
                """;
        
        SeatunnelJdbcParser.ParseResult result = parser.parse(taskParams(script));
        
        assertEquals(SeatunnelJdbcParser.Status.JDBC, result.status());
        assertEquals("ods_demo_table_e", result.config().dorisTable());
    }
    
    @Test
    @DisplayName("非法JSON返回INVALID")
    void parseInvalidJson() {
        SeatunnelJdbcParser.ParseResult result = parser.parse("{not-json");
        
        assertEquals(SeatunnelJdbcParser.Status.INVALID, result.status());
        assertNull(result.config());
    }
    
    @Test
    @DisplayName("非法HOCON返回INVALID")
    void parseInvalidHocon() throws Exception {
        SeatunnelJdbcParser.ParseResult result = parser.parse(taskParams("source { Jdbc { url = \"jdbc:mysql://host:3306/db\" "));
        
        assertEquals(SeatunnelJdbcParser.Status.INVALID, result.status());
        assertNull(result.config());
    }
    
    private String taskParams(String rawScript) throws Exception {
        return objectMapper.writeValueAsString(Map.of("rawScript", rawScript));
    }
}
