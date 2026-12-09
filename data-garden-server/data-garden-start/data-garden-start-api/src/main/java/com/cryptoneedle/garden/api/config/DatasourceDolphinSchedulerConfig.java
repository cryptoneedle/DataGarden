package com.cryptoneedle.garden.api.config;

import com.alibaba.druid.pool.DruidDataSource;
import com.cryptoneedle.garden.common.constants.CommonConstant;
import com.cryptoneedle.garden.core.crud.config.SelectConfigService;
import com.cryptoneedle.garden.infrastructure.entity.config.ConfigSsh;
import com.cryptoneedle.garden.spi.SshUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;

/**
 * <p>description: 配置 DolphinScheduler 数据源 </p>
 * <p>
 * 连接参数只从 config_property 读取，明文密码直接使用。
 * 当 dolphin_scheduler_db_ssh 不为空时，通过 config_ssh 中的服务器建立 SSH 转发。
 *
 * @author CryptoNeedle
 * @date 2025-12-18
 */
@Slf4j
@Configuration
@ConditionalOnBooleanProperty(name = "dolphin-scheduler.enabled")
public class DatasourceDolphinSchedulerConfig {
    
    @Bean(name = "dolphinSchedulerDataSource")
    public DataSource dolphinSchedulerDataSource(SelectConfigService selectConfigService) {
        String host = required(selectConfigService.dolphinSchedulerDbHost(), "dolphin_scheduler_db_host");
        Integer port = required(selectConfigService.dolphinSchedulerDbPort(), "dolphin_scheduler_db_port");
        String databaseType = required(selectConfigService.dolphinSchedulerDbType(), "dolphin_scheduler_db_type");
        String database = required(selectConfigService.dolphinSchedulerDbDatabase(), "dolphin_scheduler_db_database");
        String username = required(selectConfigService.dolphinSchedulerDbUsername(), "dolphin_scheduler_db_username");
        String password = required(selectConfigService.dolphinSchedulerDbPassword(), "dolphin_scheduler_db_password");
        
        String connectHost = host;
        Integer connectPort = port;
        String sshHost = selectConfigService.dolphinSchedulerDbSsh();
        if (StringUtils.isNotBlank(sshHost)) {
            ConfigSsh configSsh = selectConfigService.ssh(sshHost);
            if (configSsh == null) {
                throw new IllegalStateException("未找到 SSH 配置: " + sshHost);
            }
            connectPort = SshUtil.getForwardPort(configSsh, host, port);
            connectHost = CommonConstant.LOCAL_HOST;
            log.info("DolphinScheduler 使用 SSH 转发: {}:{} -> {}:{} (via {})", connectHost, connectPort, host, port, sshHost);
        }
        
        String jdbcUrl;
        String driverClassName;
        if ("postgresql".equalsIgnoreCase(databaseType) || "postgres".equalsIgnoreCase(databaseType)) {
            driverClassName = "org.postgresql.Driver";
            String schema = StringUtils.defaultIfBlank(selectConfigService.dolphinSchedulerDbSchema(), "public");
            validateSchema(schema);
            jdbcUrl = "jdbc:postgresql://%s:%s/%s?currentSchema=%s".formatted(connectHost, connectPort, database, schema);
        } else if ("mysql".equalsIgnoreCase(databaseType)) {
            driverClassName = "com.mysql.cj.jdbc.Driver";
            jdbcUrl = "jdbc:mysql://%s:%s/%s?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true".formatted(connectHost, connectPort, database);
        } else {
            throw new IllegalStateException("不支持的 DolphinScheduler 数据库类型: " + databaseType);
        }
        
        DruidDataSource dataSource = new DruidDataSource();
        dataSource.setUrl(jdbcUrl);
        dataSource.setUsername(username);
        dataSource.setPassword(password);
        dataSource.setDriverClassName(driverClassName);
        
        log.info("DolphinScheduler 数据源: type={}, host={}, port={}, database={}, ssh={}", databaseType, host, port, database, StringUtils.isNotBlank(sshHost));
        return dataSource;
    }
    
    @Bean(name = "dolphinSchedulerJdbcTemplate")
    public JdbcTemplate dolphinSchedulerJdbcTemplate(@Qualifier("dolphinSchedulerDataSource") DataSource dolphinSchedulerDataSource) {
        return new JdbcTemplate(dolphinSchedulerDataSource);
    }
    
    private String required(String value, String propertyName) {
        if (StringUtils.isBlank(value)) {
            throw new IllegalStateException("缺少配置项: " + propertyName);
        }
        return value.trim();
    }
    
    private Integer required(Integer value, String propertyName) {
        if (value == null) {
            throw new IllegalStateException("缺少配置项: " + propertyName);
        }
        return value;
    }
    
    private void validateSchema(String schema) {
        if (!schema.matches("[A-Za-z_][A-Za-z0-9_]*")) {
            throw new IllegalStateException("非法的 DolphinScheduler schema: " + schema);
        }
    }
}
