package com.cryptoneedle.garden.core.crud.config;

import com.cryptoneedle.garden.common.exception.EntityNotFoundException;
import com.cryptoneedle.garden.common.key.config.ConfigPropertyKey;
import com.cryptoneedle.garden.common.key.config.ConfigSshKey;
import com.cryptoneedle.garden.infrastructure.entity.config.ConfigProperty;
import com.cryptoneedle.garden.infrastructure.entity.config.ConfigSsh;
import com.cryptoneedle.garden.infrastructure.repository.config.ConfigPropertyRepository;
import com.cryptoneedle.garden.infrastructure.repository.config.ConfigSshRepository;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * <p>description: 查询属性配置服务 </p>
 *
 * @author CryptoNeedle
 * @date 2025-11-21
 */
@Service
@Transactional(readOnly = true, rollbackFor = Exception.class, transactionManager = "primaryTransactionManager")
public class SelectConfigService {
    
    private final ConfigPropertyRepository configPropertyRepository;
    private final ConfigSshRepository configSshRepository;
    
    public SelectConfigService(ConfigPropertyRepository configPropertyRepository,
                               ConfigSshRepository configSshRepository) {
        this.configPropertyRepository = configPropertyRepository;
        this.configSshRepository = configSshRepository;
    }
    
    /**
     * ConfigProperty
     */
    public ConfigProperty property(ConfigPropertyKey id) {
        return configPropertyRepository.findById(id).orElse(null);
    }
    
    public ConfigProperty property(String propertyName) {
        return property(ConfigPropertyKey.builder().propertyName(propertyName).build());
    }
    
    public ConfigProperty propertyCheck(ConfigPropertyKey id) throws EntityNotFoundException {
        return configPropertyRepository.findById(id)
                                       .orElseThrow(() -> new EntityNotFoundException("ConfigProperty", id.toString()));
    }
    
    public List<ConfigProperty> properties() {
        return configPropertyRepository.properties();
    }
    
    private String propertyValue(String propertyName) {
        ConfigProperty property = property(propertyName);
        return property == null ? null : property.getValue();
    }
    
    public String dorisSchemaOds() {
        return property("doris_schema_ods").getValue();
    }
    
    public String dorisSchemaDwd() {
        return property("doris_schema_dwd").getValue();
    }
    
    public String dorisSchemaDws() {
        return property("doris_schema_dws").getValue();
    }
    
    public String dorisSchemaAds() {
        return property("doris_schema_ads").getValue();
    }
    
    public String dorisSchemaStandard() {
        return property("doris_schema_standard").getValue();
    }
    
    public String dorisSchemaMapping() {
        return property("doris_schema_mapping").getValue();
    }
    
    public String dorisTablePrefixOds() {
        return property("doris_table_prefix_ods").getValue();
    }
    
    public String dorisTableSuffixOds() {
        String value = propertyValue("doris_table_suffix_ods");
        if (StringUtils.isBlank(value)) {
            return "e";
        }
        String suffix = StringUtils.stripStart(value.trim(), "_");
        return StringUtils.isBlank(suffix) ? "e" : suffix;
    }
    
    public String dorisTablePrefixDwd() {
        return property("doris_table_prefix_dwd").getValue();
    }
    
    public String dorisTablePrefixDws() {
        return property("doris_table_prefix_dws").getValue();
    }
    
    public String dorisTablePrefixAds() {
        return property("doris_table_prefix_ads").getValue();
    }
    
    public String dorisTablePrefixStandard() {
        return property("doris_table_prefix_standard").getValue();
    }
    
    public String dorisTablePrefixMapping() {
        return property("doris_table_prefix_mapping").getValue();
    }
    
    public String dorisCatalogDriverUrl(String databaseType) {
        return property("doris_catalog_driver_url_" + StringUtils.lowerCase(databaseType)).getValue();
    }
    
    public String dorisCatalogDriverClass(String databaseType) {
        return property("doris_catalog_driver_class_" + StringUtils.lowerCase(databaseType)).getValue();
    }
    
    public String dorisCatalogConnectionPoolMinSize() {
        return property("doris_catalog_connection_pool_min_size").getValue();
    }
    
    public String dorisCatalogConnectionPoolMaxSize() {
        return property("doris_catalog_connection_pool_max_size").getValue();
    }
    
    public String dorisCatalogConnectionPoolMaxWaitTime() {
        return property("doris_catalog_connection_pool_max_wait_time").getValue();
    }
    
    public String dorisCatalogConnectionPoolMaxLifeTime() {
        return property("doris_catalog_connection_pool_max_life_time").getValue();
    }
    
    public String dorisCatalogConnectionPoolKeepAlive() {
        return property("doris_catalog_connection_pool_keep_alive").getValue();
    }
    
    public String dorisConfigReplicationNum() {
        return property("doris_config_replication_num").getValue();
    }
    
    public String dorisDatasourceFeHost() {
        return property("doris_datasource_fe_host").getValue();
    }
    
    public String dorisDatasourceFePort() {
        return property("doris_datasource_fe_port").getValue();
    }
    
    public String dorisDatasourceFeStreamLoadPort() {
        return property("doris_datasource_fe_stream_load_port").getValue();
    }
    
    public String dorisDatasourceUsername() {
        return property("doris_datasource_username").getValue();
    }
    
    public String dorisDatasourcePassword() {
        return property("doris_datasource_password").getValue();
    }
    
    /**
     * ConfigSsh
     */
    public ConfigSsh ssh(ConfigSshKey id) {
        return configSshRepository.findById(id).orElse(null);
    }
    
    public ConfigSsh ssh(String host) {
        return ssh(ConfigSshKey.builder().host(host).build());
    }
    
    public ConfigSsh sshCheck(ConfigSshKey id) throws EntityNotFoundException {
        return configSshRepository.findById(id)
                                  .orElseThrow(() -> new EntityNotFoundException("ConfigSsh", id.toString()));
    }
    
    public List<ConfigSsh> sshs() {
        return configSshRepository.sshs();
    }
    
    public String dolphinSchedulerHost() {
        return property("dolphin_scheduler_web_host").getValue();
    }
    
    public Integer dolphinSchedulerPort() {
        return Integer.valueOf(property("dolphin_scheduler_web_port").getValue());
    }
    
    public Long dolphinSchedulerProjectFull() {
        return Long.valueOf(property("dolphin_scheduler_project_full").getValue());
    }
    
    public Long dolphinSchedulerProjectIncrement() {
        return Long.valueOf(property("dolphin_scheduler_project_increment").getValue());
    }
    
    public String dolphinSchedulerToken() {
        return property("dolphin_scheduler_token").getValue();
    }
    
    public Boolean dolphinSchedulerUseHttps() {
        return BooleanUtils.toBoolean(property("dolphin_scheduler_use_https").getValue());
    }
    
    public String dolphinSchedulerTenantCode() {
        return property("dolphin_scheduler_tenant_code").getValue();
    }
    
    public Integer dolphinSchedulerWorkflowTaskNum() {
        return Integer.valueOf(property("dolphin_scheduler_workflow_task_num").getValue());
    }
    
    public String dolphinSchedulerDbHost() {
        String value = propertyValue("dolphin_scheduler_db_host");
        return StringUtils.isBlank(value) ? null : value.trim();
    }
    
    public Integer dolphinSchedulerDbPort() {
        String value = propertyValue("dolphin_scheduler_db_port");
        if (StringUtils.isBlank(value)) {
            return null;
        }
        try {
            return Integer.valueOf(value.trim());
        } catch (NumberFormatException e) {
            throw new IllegalStateException("配置项 dolphin_scheduler_db_port 不是合法端口: " + value, e);
        }
    }
    
    public String dolphinSchedulerDbType() {
        String value = propertyValue("dolphin_scheduler_db_type");
        return StringUtils.isBlank(value) ? null : value.trim();
    }
    
    public String dolphinSchedulerDbDatabase() {
        String value = propertyValue("dolphin_scheduler_db_database");
        return StringUtils.isBlank(value) ? null : value.trim();
    }
    
    public String dolphinSchedulerDbSchema() {
        String value = propertyValue("dolphin_scheduler_db_schema");
        return StringUtils.isBlank(value) ? null : value.trim();
    }
    
    public String dolphinSchedulerDbSsh() {
        String value = propertyValue("dolphin_scheduler_db_ssh");
        return StringUtils.isBlank(value) ? null : value.trim();
    }
    
    public String dolphinSchedulerDbUsername() {
        String value = propertyValue("dolphin_scheduler_db_username");
        return StringUtils.isBlank(value) ? null : value.trim();
    }
    
    public String dolphinSchedulerDbPassword() {
        return propertyValue("dolphin_scheduler_db_password");
    }
    
    public String dolphinSchedulerVersion() {
        String value = propertyValue("dolphin_scheduler_version");
        return StringUtils.isBlank(value) ? null : value.trim();
    }
}