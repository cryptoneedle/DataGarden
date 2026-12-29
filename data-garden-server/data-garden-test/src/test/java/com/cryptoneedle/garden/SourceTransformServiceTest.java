package com.cryptoneedle.garden;

import com.cryptoneedle.garden.common.key.source.SourceCatalogKey;
import com.cryptoneedle.garden.common.key.source.SourceTableKey;
import com.cryptoneedle.garden.core.crud.SaveService;
import com.cryptoneedle.garden.core.crud.SelectService;
import com.cryptoneedle.garden.core.crud.config.SelectConfigService;
import com.cryptoneedle.garden.core.crud.source.SaveSourceService;
import com.cryptoneedle.garden.core.crud.source.SelectSourceService;
import com.cryptoneedle.garden.core.source.SourceTransformService;
import com.cryptoneedle.garden.infrastructure.entity.source.SourceCatalog;
import com.cryptoneedle.garden.infrastructure.entity.source.SourceTable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * <p>description: 数据源转换服务测试 </p>
 *
 * @author CryptoNeedle
 * @date 2026-12-28
 */
class SourceTransformServiceTest {
    
    private SelectSourceService selectSource;
    private SaveSourceService saveSource;
    private SelectConfigService selectConfig;
    private SourceTransformService service;
    
    @BeforeEach
    void setUp() {
        SourceTransformService self = mock(SourceTransformService.class);
        selectSource = mock(SelectSourceService.class);
        saveSource = mock(SaveSourceService.class);
        selectConfig = mock(SelectConfigService.class);
        SelectService selectService = new SelectService(selectConfig, selectSource,
                                                        null, null, null, null, null, null, null, null, null);
        SaveService saveService = new SaveService(null, saveSource,
                                                  null, null, null, null, null, null, null, null, null);
        service = new SourceTransformService(self, null, selectService, saveService, null, null);
    }
    
    @Test
    @DisplayName("生成ODS表名时使用doris_table_suffix_ods配置")
    void transTableUsesOdsSuffix() {
        SourceCatalog catalog = SourceCatalog.builder()
                                             .id(new SourceCatalogKey("catalog"))
                                             .databaseType("MYSQL")
                                             .build();
        SourceTable table = SourceTable.builder()
                                       .id(new SourceTableKey("catalog", "db", "T_ONE"))
                                       .systemCode("PRD")
                                       .transTableLocked(false)
                                       .transCommentLocked(true)
                                       .build();
        SourceTable lockedTable = SourceTable.builder()
                                             .id(new SourceTableKey("catalog", "db", "T_TWO"))
                                             .systemCode("PRD")
                                             .transTableName("custom_locked_name")
                                             .transTableLocked(true)
                                             .transCommentLocked(true)
                                             .build();
        List<SourceTable> tables = new ArrayList<>(List.of(table, lockedTable));
        when(selectConfig.dorisTablePrefixOds()).thenReturn("ODS");
        when(selectConfig.dorisTableSuffixOds()).thenReturn("custom");
        when(selectSource.tables("catalog")).thenReturn(tables);
        
        service.transTable(catalog, null, null);
        
        assertEquals("ods_prd_t_one_custom", table.getTransTableName());
        assertEquals("custom_locked_name", lockedTable.getTransTableName());
        verify(saveSource).tables(anyList());
    }
}
