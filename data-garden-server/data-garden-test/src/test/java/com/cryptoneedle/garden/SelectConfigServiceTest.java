package com.cryptoneedle.garden;

import com.cryptoneedle.garden.common.key.config.ConfigPropertyKey;
import com.cryptoneedle.garden.core.crud.config.SelectConfigService;
import com.cryptoneedle.garden.infrastructure.entity.config.ConfigProperty;
import com.cryptoneedle.garden.infrastructure.repository.config.ConfigPropertyRepository;
import com.cryptoneedle.garden.infrastructure.repository.config.ConfigSshRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * <p>description: 配置属性查询服务测试 </p>
 *
 * @author CryptoNeedle
 * @date 2026-12-28
 */
class SelectConfigServiceTest {
    
    private ConfigPropertyRepository configPropertyRepository;
    private SelectConfigService service;
    
    @BeforeEach
    void setUp() {
        configPropertyRepository = mock(ConfigPropertyRepository.class);
        service = new SelectConfigService(configPropertyRepository, mock(ConfigSshRepository.class));
    }
    
    @Test
    @DisplayName("ODS表后缀配置读取并兼容前导下划线")
    void dorisTableSuffixOds() {
        mockProperty("e");
        assertEquals("e", service.dorisTableSuffixOds());
        
        mockProperty("_ods");
        assertEquals("ods", service.dorisTableSuffixOds());
        
        mockProperty(" ext ");
        assertEquals("ext", service.dorisTableSuffixOds());
    }
    
    @Test
    @DisplayName("ODS表后缀配置缺失或为空时回退为e")
    void dorisTableSuffixOdsFallback() {
        when(configPropertyRepository.findById(propertyKey("doris_table_suffix_ods"))).thenReturn(Optional.empty());
        assertEquals("e", service.dorisTableSuffixOds());
        
        mockProperty(null);
        assertEquals("e", service.dorisTableSuffixOds());
        
        mockProperty("   ");
        assertEquals("e", service.dorisTableSuffixOds());
        
        mockProperty("_");
        assertEquals("e", service.dorisTableSuffixOds());
    }
    
    private void mockProperty(String value) {
        ConfigPropertyKey key = propertyKey("doris_table_suffix_ods");
        when(configPropertyRepository.findById(key)).thenReturn(Optional.of(ConfigProperty.builder()
                                                                                         .id(key)
                                                                                         .value(value)
                                                                                         .build()));
    }
    
    private ConfigPropertyKey propertyKey(String propertyName) {
        return ConfigPropertyKey.builder().propertyName(propertyName).build();
    }
}
