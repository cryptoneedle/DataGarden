package com.cryptoneedle.garden.core.ds;

import com.cryptoneedle.garden.common.enums.SourceConnectType;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.typesafe.config.Config;
import com.typesafe.config.ConfigFactory;
import com.typesafe.config.ConfigValue;
import com.typesafe.config.ConfigValueType;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * <p>description: DolphinScheduler-Seatunnel任务JDBC采集信息解析器 </p>
 *
 * @author CryptoNeedle
 * @date 2026-12-08
 */
@Slf4j
@Component
public class SeatunnelJdbcParser {
    
    private static final String IDENTIFIER = "(?:\"[^\"]+\"|`[^`]+`|\\[[^\\]]+\\]|[\\w$#]+)";
    private static final Pattern FROM_PATTERN = Pattern.compile(
            "\\bFROM\\s+(" + IDENTIFIER + "(?:\\s*\\.\\s*" + IDENTIFIER + "){0,2})",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern IDENTIFIER_PATTERN = Pattern.compile(
            "\"([^\"]+)\"|`([^`]+)`|\\[([^\\]]+)\\]|([\\w$#]+)");
    
    private static final Pattern ORACLE_SERVICE_PATTERN = Pattern.compile(
            "^jdbc:oracle:thin:@//([^:/]+)(?::(\\d+))?/(.+)$", Pattern.CASE_INSENSITIVE);
    private static final Pattern ORACLE_SID_PATTERN = Pattern.compile(
            "^jdbc:oracle:thin:@([^:/]+):(\\d+):(.+)$", Pattern.CASE_INSENSITIVE);
    private static final Pattern ORACLE_SERVICE_WITHOUT_SLASH_PATTERN = Pattern.compile(
            "^jdbc:oracle:thin:@([^:/]+):(\\d+)/(.+)$", Pattern.CASE_INSENSITIVE);
    
    private static final Pattern MYSQL_PATTERN = Pattern.compile(
            "^jdbc:mysql://([^:/]+)(?::(\\d+))?/([^?]*)(?:\\?.*)?$", Pattern.CASE_INSENSITIVE);
    private static final Pattern POSTGRESQL_PATTERN = Pattern.compile(
            "^jdbc:postgresql://([^:/]+)(?::(\\d+))?/([^?]*)(?:\\?.*)?$", Pattern.CASE_INSENSITIVE);
    private static final Pattern SQLSERVER_PATTERN = Pattern.compile(
            "^jdbc:(?:jtds:)?sqlserver://([^:;]+)(?::(\\d+))?(?:;(.*))?$", Pattern.CASE_INSENSITIVE);
    private static final Pattern SQLSERVER_DATABASE_PATTERN = Pattern.compile(
            "(?:^|;)databaseName=([^;]+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern DM_PATTERN = Pattern.compile(
            "^jdbc:dm://([^:/]+)(?::(\\d+))?/?([^?]*)(?:\\?(.*))?$", Pattern.CASE_INSENSITIVE);
    private static final Pattern DM_SCHEMA_PATTERN = Pattern.compile(
            "(?:^|&)schema=([^&]+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern GENERIC_PATTERN = Pattern.compile(
            "^jdbc:([a-zA-Z0-9]+)://([^:/;]+)(?::(\\d+))?/?([^?;]*)?(?:[?;].*)?$",
            Pattern.CASE_INSENSITIVE);
    
    private static final Pattern TNS_HOST_PATTERN = Pattern.compile("HOST\\s*=\\s*([^)\\s]+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern TNS_PORT_PATTERN = Pattern.compile("PORT\\s*=\\s*(\\d+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern TNS_SERVICE_PATTERN = Pattern.compile("SERVICE_NAME\\s*=\\s*([^)\\s]+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern TNS_SID_PATTERN = Pattern.compile("SID\\s*=\\s*([^)\\s]+)", Pattern.CASE_INSENSITIVE);
    
    private static final String DATABASE_TYPE_ORACLE = "ORACLE";
    private static final String DATABASE_TYPE_MYSQL = "MYSQL";
    private static final String DATABASE_TYPE_POSTGRESQL = "POSTGRESQL";
    private static final String DATABASE_TYPE_SQLSERVER = "SQLSERVER";
    private static final String DATABASE_TYPE_DM = "DM";
    
    private final ObjectMapper objectMapper;
    
    public SeatunnelJdbcParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }
    
    /**
     * 解析DolphinScheduler任务参数
     *
     * @param taskParams 任务参数JSON
     * @return 解析结果
     */
    public ParseResult parse(String taskParams) {
        if (StringUtils.isBlank(taskParams)) {
            return ParseResult.invalid("task_params为空");
        }
        
        String rawScript;
        try {
            JsonNode root = objectMapper.readTree(taskParams);
            rawScript = root.path("rawScript").asText(null);
        } catch (Exception e) {
            return ParseResult.invalid("task_params JSON解析失败: " + e.getMessage());
        }
        if (StringUtils.isBlank(rawScript)) {
            return ParseResult.invalid("rawScript为空");
        }
        
        Config script;
        try {
            script = ConfigFactory.parseString(rawScript);
        } catch (Exception e) {
            return ParseResult.invalid("rawScript HOCON解析失败: " + e.getMessage());
        }
        
        Config jdbc = findJdbcSource(script);
        if (jdbc == null) {
            return ParseResult.notJdbc();
        }
        
        try {
            return ParseResult.jdbc(buildJdbcConfig(script, jdbc));
        } catch (Exception e) {
            log.warn("[seatunnel] 解析JDBC配置失败: {}", e.getMessage());
            return ParseResult.invalid("JDBC配置解析失败: " + e.getMessage());
        }
    }
    
    private Config findJdbcSource(Config script) {
        if (!script.hasPath("source")) {
            return null;
        }
        
        Config source = script.getConfig("source");
        // 兼容 source { plugin_name = "Jdbc" ... }
        if (isJdbcPlugin(source)) {
            return source;
        }
        
        Config candidate = null;
        for (Map.Entry<String, ConfigValue> entry : source.root().entrySet()) {
            if (entry.getValue().valueType() != ConfigValueType.OBJECT) {
                continue;
            }
            Config child = source.getConfig(entry.getKey());
            if ("jdbc".equalsIgnoreCase(entry.getKey())) {
                return child;
            }
            if (candidate == null && isJdbcPlugin(child)) {
                candidate = child;
            }
        }
        return candidate;
    }
    
    private boolean isJdbcPlugin(Config config) {
        return "jdbc".equalsIgnoreCase(getString(config, "plugin_name"))
                || "jdbc".equalsIgnoreCase(getString(config, "type"));
    }
    
    private Config findDorisSink(Config script) {
        if (!script.hasPath("sink")) {
            return null;
        }
        
        Config sink = script.getConfig("sink");
        // 兼容 sink { plugin_name = "Doris" ... }
        if (isDorisPlugin(sink)) {
            return sink;
        }
        
        Config candidate = null;
        for (Map.Entry<String, ConfigValue> entry : sink.root().entrySet()) {
            if (entry.getValue().valueType() != ConfigValueType.OBJECT) {
                continue;
            }
            Config child = sink.getConfig(entry.getKey());
            if ("doris".equalsIgnoreCase(entry.getKey())) {
                return child;
            }
            if (candidate == null && isDorisPlugin(child)) {
                candidate = child;
            }
        }
        return candidate;
    }
    
    private boolean isDorisPlugin(Config config) {
        return "doris".equalsIgnoreCase(getString(config, "plugin_name"))
                || "doris".equalsIgnoreCase(getString(config, "type"));
    }
    
    private JdbcConfig buildJdbcConfig(Config script, Config jdbc) {
        String url = getString(jdbc, "url");
        if (StringUtils.isBlank(url)) {
            throw new IllegalArgumentException("未找到JDBC URL");
        }
        
        String driver = getString(jdbc, "driver");
        String username = firstNotBlank(getString(jdbc, "user"), getString(jdbc, "username"));
        String password = getStringRaw(jdbc, "password");
        String query = getString(jdbc, "query");
        String tablePath = getTablePath(jdbc);
        Config dorisSink = findDorisSink(script);
        String dorisTable = dorisSink != null ? getString(dorisSink, "table") : null;
        
        JdbcUrl jdbcUrl = parseJdbcUrl(url, driver);
        TableRef tableRef = StringUtils.isNotBlank(query)
                ? parseSqlTable(query)
                : parseTablePath(tablePath);
        
        String databaseName = tableRef != null ? tableRef.database() : null;
        if (StringUtils.isBlank(databaseName)) {
            if (DATABASE_TYPE_ORACLE.equals(jdbcUrl.databaseType())) {
                // Oracle 未限定表名时，默认使用当前用户
                databaseName = username;
            } else if (DATABASE_TYPE_DM.equals(jdbcUrl.databaseType())) {
                // 达梦未限定表名时，优先使用URL中指定的schema，其次使用当前用户
                databaseName = firstNotBlank(jdbcUrl.route(), username);
            } else if (DATABASE_TYPE_MYSQL.equals(jdbcUrl.databaseType())) {
                databaseName = jdbcUrl.route();
            }
        }
        
        String route = jdbcUrl.route();
        if (StringUtils.isBlank(route) && tableRef != null) {
            route = firstNotBlank(tableRef.catalog(), tableRef.database());
        }
        if (StringUtils.isBlank(route)) {
            route = databaseName;
        }
        
        return new JdbcConfig(
                jdbcUrl.host(),
                jdbcUrl.port(),
                jdbcUrl.databaseType(),
                jdbcUrl.connectType(),
                route,
                username,
                password,
                databaseName,
                tableRef != null ? tableRef.table() : null,
                dorisTable
        );
    }
    
    private String getTablePath(Config jdbc) {
        String tablePath = getString(jdbc, "table_path");
        if (StringUtils.isNotBlank(tablePath)) {
            return tablePath;
        }
        if (!jdbc.hasPath("table")) {
            return null;
        }
        
        ConfigValue value = jdbc.getValue("table");
        if (value.valueType() == ConfigValueType.LIST) {
            List<String> tables = jdbc.getStringList("table");
            return tables.isEmpty() ? null : tables.getFirst();
        }
        return getString(jdbc, "table");
    }
    
    private TableRef parseSqlTable(String sql) {
        Matcher matcher = FROM_PATTERN.matcher(sql);
        if (!matcher.find()) {
            return null;
        }
        return toTableRef(parseIdentifiers(matcher.group(1)));
    }
    
    private TableRef parseTablePath(String tablePath) {
        if (StringUtils.isBlank(tablePath)) {
            return null;
        }
        return toTableRef(parseIdentifiers(tablePath));
    }
    
    private List<String> parseIdentifiers(String text) {
        List<String> parts = new ArrayList<>();
        Matcher matcher = IDENTIFIER_PATTERN.matcher(text);
        while (matcher.find()) {
            for (int i = 1; i <= 4; i++) {
                if (matcher.group(i) != null) {
                    parts.add(matcher.group(i));
                    break;
                }
            }
        }
        return parts;
    }
    
    private TableRef toTableRef(List<String> parts) {
        if (parts.size() >= 3) {
            int size = parts.size();
            return new TableRef(parts.get(size - 3), parts.get(size - 2), parts.get(size - 1));
        }
        if (parts.size() == 2) {
            return new TableRef(null, parts.get(0), parts.get(1));
        }
        if (parts.size() == 1) {
            return new TableRef(null, null, parts.get(0));
        }
        return null;
    }
    
    private JdbcUrl parseJdbcUrl(String url, String driver) {
        String lowerUrl = url.toLowerCase(Locale.ROOT);
        JdbcUrl jdbcUrl;
        if (lowerUrl.startsWith("jdbc:oracle:")) {
            jdbcUrl = parseOracleUrl(url);
        } else if (lowerUrl.startsWith("jdbc:mysql://")) {
            jdbcUrl = parseSimpleUrl(url, MYSQL_PATTERN, 3306, DATABASE_TYPE_MYSQL);
        } else if (lowerUrl.startsWith("jdbc:postgresql://")) {
            jdbcUrl = parseSimpleUrl(url, POSTGRESQL_PATTERN, 5432, DATABASE_TYPE_POSTGRESQL);
        } else if (lowerUrl.startsWith("jdbc:sqlserver://") || lowerUrl.startsWith("jdbc:jtds:sqlserver://")) {
            jdbcUrl = parseSqlServerUrl(url);
        } else if (lowerUrl.startsWith("jdbc:dm://")) {
            jdbcUrl = parseDmUrl(url);
        } else {
            jdbcUrl = parseGenericUrl(url);
        }
        
        if (StringUtils.isBlank(jdbcUrl.databaseType())) {
            jdbcUrl = new JdbcUrl(jdbcUrl.host(), jdbcUrl.port(), jdbcUrl.route(),
                    inferDatabaseType(driver), jdbcUrl.connectType());
        }
        if (StringUtils.isBlank(jdbcUrl.connectType())) {
            jdbcUrl = new JdbcUrl(jdbcUrl.host(), jdbcUrl.port(), jdbcUrl.route(),
                    jdbcUrl.databaseType(), SourceConnectType.DIRECT.name());
        }
        return jdbcUrl;
    }
    
    private JdbcUrl parseOracleUrl(String url) {
        Matcher serviceMatcher = ORACLE_SERVICE_PATTERN.matcher(url);
        if (serviceMatcher.find()) {
            return new JdbcUrl(serviceMatcher.group(1), toPort(serviceMatcher.group(2), 1521),
                    serviceMatcher.group(3), DATABASE_TYPE_ORACLE, SourceConnectType.SERVICE_NAME.name());
        }
        
        Matcher sidMatcher = ORACLE_SID_PATTERN.matcher(url);
        if (sidMatcher.find()) {
            return new JdbcUrl(sidMatcher.group(1), toPort(sidMatcher.group(2), 1521),
                    sidMatcher.group(3), DATABASE_TYPE_ORACLE, SourceConnectType.SID.name());
        }
        
        Matcher serviceWithoutSlashMatcher = ORACLE_SERVICE_WITHOUT_SLASH_PATTERN.matcher(url);
        if (serviceWithoutSlashMatcher.find()) {
            return new JdbcUrl(serviceWithoutSlashMatcher.group(1), toPort(serviceWithoutSlashMatcher.group(2), 1521),
                    serviceWithoutSlashMatcher.group(3), DATABASE_TYPE_ORACLE, SourceConnectType.SERVICE_NAME.name());
        }
        
        // TNS描述符
        String host = findFirst(TNS_HOST_PATTERN, url);
        Integer port = toPort(findFirst(TNS_PORT_PATTERN, url), 1521);
        String serviceName = findFirst(TNS_SERVICE_PATTERN, url);
        String sid = findFirst(TNS_SID_PATTERN, url);
        String route = StringUtils.isNotBlank(serviceName) ? serviceName : sid;
        String connectType = StringUtils.isNotBlank(serviceName)
                ? SourceConnectType.SERVICE_NAME.name()
                : SourceConnectType.SID.name();
        return new JdbcUrl(host, port, route, DATABASE_TYPE_ORACLE, connectType);
    }
    
    private JdbcUrl parseSimpleUrl(String url, Pattern pattern, int defaultPort, String databaseType) {
        Matcher matcher = pattern.matcher(url);
        if (matcher.find()) {
            return new JdbcUrl(matcher.group(1), toPort(matcher.group(2), defaultPort),
                    StringUtils.trimToNull(matcher.group(3)), databaseType, SourceConnectType.DIRECT.name());
        }
        return new JdbcUrl(null, null, null, databaseType, SourceConnectType.DIRECT.name());
    }
    
    private JdbcUrl parseSqlServerUrl(String url) {
        Matcher matcher = SQLSERVER_PATTERN.matcher(url);
        if (!matcher.find()) {
            return new JdbcUrl(null, null, null, DATABASE_TYPE_SQLSERVER, SourceConnectType.DIRECT.name());
        }
        
        String route = null;
        String properties = matcher.group(3);
        if (StringUtils.isNotBlank(properties)) {
            Matcher databaseMatcher = SQLSERVER_DATABASE_PATTERN.matcher(properties);
            if (databaseMatcher.find()) {
                route = databaseMatcher.group(1);
            }
        }
        return new JdbcUrl(matcher.group(1), toPort(matcher.group(2), 1433),
                route, DATABASE_TYPE_SQLSERVER, SourceConnectType.DIRECT.name());
    }
    
    private JdbcUrl parseDmUrl(String url) {
        Matcher matcher = DM_PATTERN.matcher(url);
        if (!matcher.find()) {
            return new JdbcUrl(null, null, null, DATABASE_TYPE_DM, SourceConnectType.DIRECT.name());
        }
        
        String route = StringUtils.trimToNull(matcher.group(3));
        String query = matcher.group(4);
        if (StringUtils.isNotBlank(query)) {
            Matcher schemaMatcher = DM_SCHEMA_PATTERN.matcher(query);
            if (schemaMatcher.find()) {
                route = schemaMatcher.group(1);
            }
        }
        return new JdbcUrl(matcher.group(1), toPort(matcher.group(2), 5236),
                route, DATABASE_TYPE_DM, SourceConnectType.DIRECT.name());
    }
    
    private JdbcUrl parseGenericUrl(String url) {
        Matcher matcher = GENERIC_PATTERN.matcher(url);
        if (!matcher.find()) {
            return new JdbcUrl(null, null, null, null, SourceConnectType.DIRECT.name());
        }
        return new JdbcUrl(matcher.group(2), toPort(matcher.group(3), null),
                StringUtils.trimToNull(matcher.group(4)), matcher.group(1).toUpperCase(Locale.ROOT),
                SourceConnectType.DIRECT.name());
    }
    
    private String inferDatabaseType(String driver) {
        if (StringUtils.isBlank(driver)) {
            return null;
        }
        String lowerDriver = driver.toLowerCase(Locale.ROOT);
        if (lowerDriver.contains("oracle")) {
            return DATABASE_TYPE_ORACLE;
        }
        if (lowerDriver.contains("mysql")) {
            return DATABASE_TYPE_MYSQL;
        }
        if (lowerDriver.contains("postgresql")) {
            return DATABASE_TYPE_POSTGRESQL;
        }
        if (lowerDriver.contains("sqlserver") || lowerDriver.contains("jtds")) {
            return DATABASE_TYPE_SQLSERVER;
        }
        if (lowerDriver.contains("dm.jdbc") || lowerDriver.contains("dameng")) {
            return DATABASE_TYPE_DM;
        }
        return null;
    }
    
    private String getString(Config config, String path) {
        return StringUtils.trimToNull(getStringRaw(config, path));
    }
    
    private String getStringRaw(Config config, String path) {
        if (config == null || !config.hasPath(path)) {
            return null;
        }
        try {
            return config.getString(path);
        } catch (Exception e) {
            log.debug("[seatunnel] 读取配置失败: {}", path, e);
            return null;
        }
    }
    
    private String findFirst(Pattern pattern, String text) {
        Matcher matcher = pattern.matcher(text);
        return matcher.find() ? matcher.group(1) : null;
    }
    
    private Integer toPort(String port, Integer defaultPort) {
        if (StringUtils.isBlank(port)) {
            return defaultPort;
        }
        try {
            return Integer.valueOf(port);
        } catch (NumberFormatException e) {
            return defaultPort;
        }
    }
    
    private String firstNotBlank(String... values) {
        for (String value : values) {
            if (StringUtils.isNotBlank(value)) {
                return value;
            }
        }
        return null;
    }
    
    public enum Status {
        JDBC,
        NOT_JDBC,
        INVALID
    }
    
    public record JdbcConfig(String host,
                             Integer port,
                             String databaseType,
                             String connectType,
                             String route,
                             String username,
                             String password,
                             String databaseName,
                             String tableName,
                             String dorisTable) {
    }
    
    public record ParseResult(Status status, JdbcConfig config, String message) {
        
        public static ParseResult jdbc(JdbcConfig config) {
            return new ParseResult(Status.JDBC, config, null);
        }
        
        public static ParseResult notJdbc() {
            return new ParseResult(Status.NOT_JDBC, null, null);
        }
        
        public static ParseResult invalid(String message) {
            return new ParseResult(Status.INVALID, null, message);
        }
    }
    
    private record JdbcUrl(String host, Integer port, String route, String databaseType, String connectType) {
    }
    
    private record TableRef(String catalog, String database, String table) {
    }
}
