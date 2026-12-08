package com.cryptoneedle.garden.api.config;

import com.alibaba.druid.pool.DruidDataSource;
import com.cryptoneedle.garden.common.constants.CommonConstant;
import com.cryptoneedle.garden.core.crud.config.SelectConfigService;
import com.cryptoneedle.garden.infrastructure.entity.config.ConfigSsh;
import com.cryptoneedle.garden.spi.SshUtil;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;

/**
 * <p>description: 配置 DolphinScheduler 数据源 </p>
 *
 * @author CryptoNeedle
 * @date 2025-12-18
 */
@Slf4j
@Getter
@Setter
@Configuration
@ConditionalOnBooleanProperty(name = "dolphin-scheduler.enabled")
@ConfigurationProperties(prefix = "dolphin-scheduler")
public class DatasourceDolphinSchedulerConfig {
    
    private Boolean enabled;
    private String host;
    private Integer port;
    private String username;
    private String password;
    private String database = "dolphinscheduler";
    // 数据库类型：mysql 或 postgresql
    private String databaseType = "mysql";
    // SSH 隧道开关和主机名（SSH 详细信息从数据库获取）
    private String sshEnabled;
    private String sshHost;
    
    @Bean(name = "dolphinSchedulerDataSource")
    public DataSource dolphinSchedulerDataSource(SelectConfigService selectConfigService) {
        DruidDataSource dataSource = new DruidDataSource();
        
        // 根据数据库类型构建 JDBC URL 和驱动
        String jdbcUrl;
        String driverClassName;
        
        // 判断是否启用 SSH 隧道
        boolean useSsh = BooleanUtils.toBoolean(sshEnabled);
        ConfigSsh configSsh = null;
        
        if (useSsh && StringUtils.isNotBlank(sshHost)) {
            // 从数据库获取 SSH 配置
            configSsh = selectConfigService.ssh(sshHost);
            if (configSsh == null) {
                log.warn("未找到 SSH 配置: {}, 将使用直接连接", sshHost);
                useSsh = false;
            } else {
                log.info("使用 SSH 隧道: {} -> {}:{}", sshHost, host, port);
            }
        }
        
        if ("postgresql".equalsIgnoreCase(databaseType)) {
            driverClassName = "org.postgresql.Driver";
            if (useSsh && configSsh != null) {
                // 使用 SSH 隧道
                Integer forwardPort = SshUtil.getForwardPort(configSsh, host, port);
                jdbcUrl = "jdbc:postgresql://%s:%s/%s".formatted(CommonConstant.LOCAL_HOST, forwardPort, database);
            } else {
                // 直接连接
                jdbcUrl = "jdbc:postgresql://%s:%s/%s".formatted(host, port, database);
            }
        } else {
            // 默认使用 MySQL
            driverClassName = "com.mysql.cj.jdbc.Driver";
            if (useSsh && configSsh != null) {
                // 使用 SSH 隧道
                Integer forwardPort = SshUtil.getForwardPort(configSsh, host, port);
                jdbcUrl = "jdbc:mysql://%s:%s/%s?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true".formatted(CommonConstant.LOCAL_HOST, forwardPort, database);
            } else {
                // 直接连接
                jdbcUrl = "jdbc:mysql://%s:%s/%s?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true".formatted(host, port, database);
            }
        }
        
        dataSource.setUrl(jdbcUrl);
        dataSource.setUsername(username);
        dataSource.setPassword(password);
        dataSource.setDriverClassName(driverClassName);
        
        return dataSource;
    }
    
    @Bean(name = "dolphinSchedulerJdbcTemplate")
    public JdbcTemplate dolphinSchedulerJdbcTemplate(@Qualifier("dolphinSchedulerDataSource") DataSource dolphinSchedulerDataSource) {
        return new JdbcTemplate(dolphinSchedulerDataSource);
    }
}