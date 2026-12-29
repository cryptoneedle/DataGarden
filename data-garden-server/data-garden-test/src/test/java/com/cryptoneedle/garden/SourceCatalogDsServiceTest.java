package com.cryptoneedle.garden;

import com.cryptoneedle.garden.common.enums.SourceCatalogOriginType;
import com.cryptoneedle.garden.common.exception.EntityNotFoundException;
import com.cryptoneedle.garden.common.key.doris.DorisColumnKey;
import com.cryptoneedle.garden.common.key.doris.DorisTableKey;
import com.cryptoneedle.garden.common.key.ds.DsProjectKey;
import com.cryptoneedle.garden.common.key.ds.DsTaskKey;
import com.cryptoneedle.garden.common.key.ds.DsWorkflowKey;
import com.cryptoneedle.garden.common.key.source.SourceCatalogKey;
import com.cryptoneedle.garden.common.key.source.SourceColumnKey;
import com.cryptoneedle.garden.common.key.source.SourceDatabaseKey;
import com.cryptoneedle.garden.common.key.source.SourceTableKey;
import com.cryptoneedle.garden.core.crud.config.SelectConfigService;
import com.cryptoneedle.garden.core.crud.doris.SelectDorisService;
import com.cryptoneedle.garden.core.crud.ds.SelectDsService;
import com.cryptoneedle.garden.core.crud.source.SaveSourceService;
import com.cryptoneedle.garden.core.crud.source.SelectSourceService;
import com.cryptoneedle.garden.core.source.SourceCatalogDsService;
import com.cryptoneedle.garden.infrastructure.entity.doris.DorisColumn;
import com.cryptoneedle.garden.infrastructure.entity.doris.DorisTable;
import com.cryptoneedle.garden.infrastructure.entity.ds.DsProject;
import com.cryptoneedle.garden.infrastructure.entity.ds.DsSeatunnelJdbc;
import com.cryptoneedle.garden.infrastructure.entity.ds.DsTask;
import com.cryptoneedle.garden.infrastructure.entity.ds.DsWorkflow;
import com.cryptoneedle.garden.infrastructure.entity.source.SourceCatalog;
import com.cryptoneedle.garden.infrastructure.entity.source.SourceColumn;
import com.cryptoneedle.garden.infrastructure.entity.source.SourceDatabase;
import com.cryptoneedle.garden.infrastructure.entity.source.SourceTable;
import com.cryptoneedle.garden.infrastructure.vo.source.SourceCatalogDsEnableVo;
import com.cryptoneedle.garden.infrastructure.vo.source.SourceCatalogDsTransTableNameVo;
import com.cryptoneedle.garden.infrastructure.vo.source.SourceCatalogDsVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * <p>description: DS数据源目录服务测试 </p>
 *
 * @author CryptoNeedle
 * @date 2026-12-09
 */
class SourceCatalogDsServiceTest {
    
    private SelectDsService selectDs;
    private SelectSourceService selectSource;
    private SaveSourceService saveSource;
    private SelectDorisService selectDoris;
    private SelectConfigService selectConfig;
    private SourceCatalogDsService service;
    
    @BeforeEach
    void setUp() {
        selectDs = mock(SelectDsService.class);
        selectSource = mock(SelectSourceService.class);
        saveSource = mock(SaveSourceService.class);
        selectDoris = mock(SelectDorisService.class);
        selectConfig = mock(SelectConfigService.class);
        service = new SourceCatalogDsService(selectDs, selectSource, saveSource, selectDoris, selectConfig);
        when(selectSource.databases(anyString())).thenReturn(List.of());
        when(selectSource.tables(anyString())).thenReturn(List.of());
        when(selectSource.columns(anyString())).thenReturn(List.of());
        when(selectConfig.dorisSchemaOds()).thenReturn("ods");
        when(selectDoris.tables("ods")).thenReturn(List.of());
        when(selectDoris.columns("ods")).thenReturn(List.of());
        when(selectDs.projects()).thenReturn(List.of(project(1L, "项目A")));
        when(selectDs.workflows()).thenReturn(List.of(workflow(1L, 2L, "工作流A")));
        when(selectDs.tasks()).thenReturn(List.of(task(1L, 2L, 3L, "任务A"), task(1L, 2L, 4L, "任务B")));
    }
    
    @Test
    @DisplayName("扫描按catalog_name分组并展示doris_table")
    void scanGroupedByCatalogName() {
        DsSeatunnelJdbc first = row("10.0.0.1:1521:ORACLE:SID:user", "PRD", "T_ONE", "ods_t_one_e");
        DsSeatunnelJdbc second = row("10.0.0.1:1521:ORACLE:SID:user", "PRD", "T_TWO", "ods_t_two_e");
        when(selectDs.seatunnelJdbcs()).thenReturn(List.of(first, second));
        when(selectSource.catalog(any(SourceCatalogKey.class))).thenReturn(null);
        
        List<SourceCatalogDsVo> result = service.scan();
        
        assertEquals(1, result.size());
        SourceCatalogDsVo vo = result.getFirst();
        assertEquals("10.0.0.1:1521:ORACLE:SID:user", vo.getCatalogName());
        assertEquals(SourceCatalogOriginType.SEATUNNEL, vo.getOriginType());
        assertFalse(vo.getConfigured());
        assertEquals(2, vo.getTables().size());
        assertEquals("ods_t_one_e", vo.getTables().getFirst().getDorisTable());
        assertEquals("项目A", vo.getTables().getFirst().getProjectName());
        assertEquals("工作流A", vo.getTables().getFirst().getWorkflowName());
        assertEquals("任务A", vo.getTables().getFirst().getTaskName());
        assertEquals(1, vo.getDatabases().size());
    }
    
    @Test
    @DisplayName("同一源表被多个DS任务引用时按任务展示")
    void sameTableFromDifferentTasks() {
        String catalogName = "10.0.0.1:1521:ORACLE:SID:user";
        DsSeatunnelJdbc first = row(catalogName, "PRD", "T_ONE", "ods_t_one_e", 3L);
        DsSeatunnelJdbc second = row(catalogName, "PRD", "T_ONE", "ods_t_one_e", 4L);
        when(selectDs.seatunnelJdbcs()).thenReturn(List.of(first, second));
        when(selectSource.catalog(any(SourceCatalogKey.class))).thenReturn(null);
        
        List<SourceCatalogDsVo> result = service.scan();
        
        SourceCatalogDsVo vo = result.getFirst();
        assertEquals(2, vo.getTables().size());
        assertEquals("任务A", vo.getTables().getFirst().getTaskName());
        assertEquals("任务B", vo.getTables().get(1).getTaskName());
    }
    
    @Test
    @DisplayName("开启DS关联且已存在的数据库和表")
    void enableExistingDatabaseAndTable() throws EntityNotFoundException {
        String catalogName = "10.0.0.1:1521:ORACLE:SID:user";
        SourceCatalog catalog = SourceCatalog.builder()
                                             .id(SourceCatalogKey.builder().catalogName(catalogName).build())
                                             .originType(SourceCatalogOriginType.MANUAL)
                                             .build();
        SourceDatabase database = SourceDatabase.builder()
                                                .id(SourceDatabaseKey.builder()
                                                                      .catalogName(catalogName)
                                                                      .databaseName("PRD")
                                                                      .build())
                                                .enabled(false)
                                                .build();
        SourceTable table = SourceTable.builder()
                                       .id(SourceTableKey.builder()
                                                         .catalogName(catalogName)
                                                         .databaseName("PRD")
                                                         .tableName("T_ONE")
                                                         .build())
                                       .enabled(false)
                                       .build();
        when(selectSource.catalogCheck(any())).thenReturn(catalog);
        when(selectDs.seatunnelJdbcs(catalogName)).thenReturn(List.of(row(catalogName, "PRD", "T_ONE", "ods_t_one_e")));
        when(selectSource.databases(catalogName)).thenReturn(List.of(database));
        when(selectSource.tables(catalogName)).thenReturn(List.of(table));
        
        SourceCatalogDsEnableVo result = service.enable(catalogName);
        
        assertEquals(1, result.getDatabaseTotal());
        assertEquals(1, result.getDatabaseEnabled());
        assertEquals(1, result.getTableTotal());
        assertEquals(1, result.getTableEnabled());
        assertTrue(result.getMissingDatabases().isEmpty());
        assertTrue(result.getMissingTables().isEmpty());
        assertTrue(database.getEnabled());
        assertTrue(table.getEnabled());
        verify(saveSource).databases(List.of(database));
        verify(saveSource).tables(List.of(table));
        verify(saveSource).updateTransCommentFromDoris("ods");
    }
    
    @Test
    @DisplayName("开启时按Doris元数据同步转换表注释和转换列注释")
    void syncTransCommentsFromDoris() throws EntityNotFoundException {
        String catalogName = "10.0.0.1:1521:ORACLE:SID:user";
        SourceCatalog catalog = SourceCatalog.builder()
                                             .id(SourceCatalogKey.builder().catalogName(catalogName).build())
                                             .originType(SourceCatalogOriginType.MANUAL)
                                             .build();
        SourceTable table = SourceTable.builder()
                                       .id(SourceTableKey.builder()
                                                         .catalogName(catalogName)
                                                         .databaseName("PRD")
                                                         .tableName("T_ONE")
                                                         .build())
                                       .enabled(true)
                                       .transTableName("ods_prd_t_one_e")
                                       .build();
        SourceColumn column = SourceColumn.builder()
                                          .id(SourceColumnKey.builder()
                                                             .catalogName(catalogName)
                                                             .databaseName("PRD")
                                                             .tableName("T_ONE")
                                                             .columnName("ID")
                                                             .build())
                                          .transColumnName("id")
                                          .build();
        when(selectSource.catalogCheck(any())).thenReturn(catalog);
        when(selectDs.seatunnelJdbcs(catalogName)).thenReturn(List.of(row(catalogName, "PRD", "T_ONE", "ods_t_one_e")));
        when(selectSource.tables(catalogName)).thenReturn(List.of(table));
        when(selectSource.columns(catalogName)).thenReturn(List.of(column));
        when(selectDoris.tables("ods")).thenReturn(List.of(DorisTable.builder()
                                                                      .id(DorisTableKey.builder()
                                                                                       .databaseName("ods")
                                                                                       .tableName("ods_prd_t_one_e")
                                                                                       .build())
                                                                      .comment("Doris表注释")
                                                                      .build()));
        when(selectDoris.columns("ods")).thenReturn(List.of(DorisColumn.builder()
                                                                       .id(DorisColumnKey.builder()
                                                                                         .databaseName("ods")
                                                                                         .tableName("ods_prd_t_one_e")
                                                                                         .columnName("id")
                                                                                         .build())
                                                                       .comment("Doris列注释")
                                                                       .build()));
        
        service.enable(catalogName);
        
        assertEquals("Doris表注释", table.getTransComment());
        assertEquals("Doris列注释", column.getTransComment());
        verify(saveSource).tables(List.of(table));
        verify(saveSource).columns(List.of(column));
    }
    
    @Test
    @DisplayName("一键对齐转换表名，空值填充并同步字段")
    void alignTransTableName() throws EntityNotFoundException {
        String catalogName = "10.0.0.1:1521:ORACLE:SID:user";
        SourceCatalog catalog = SourceCatalog.builder()
                                             .id(SourceCatalogKey.builder().catalogName(catalogName).build())
                                             .originType(SourceCatalogOriginType.MANUAL)
                                             .build();
        SourceTable blankTable = SourceTable.builder()
                                            .id(SourceTableKey.builder()
                                                              .catalogName(catalogName)
                                                              .databaseName("PRD")
                                                              .tableName("T_ONE")
                                                              .build())
                                            .transTableName(null)
                                            .build();
        SourceTable matchedTable = SourceTable.builder()
                                              .id(SourceTableKey.builder()
                                                                .catalogName(catalogName)
                                                                .databaseName("PRD")
                                                                .tableName("T_TWO")
                                                                .build())
                                              .transTableName("ods_t_two_e")
                                              .build();
        SourceColumn blankColumn = SourceColumn.builder()
                                               .id(SourceColumnKey.builder()
                                                                  .catalogName(catalogName)
                                                                  .databaseName("PRD")
                                                                  .tableName("T_ONE")
                                                                  .columnName("ID")
                                                                  .build())
                                               .transTableName(null)
                                               .build();
        SourceColumn matchedColumn = SourceColumn.builder()
                                                 .id(SourceColumnKey.builder()
                                                                    .catalogName(catalogName)
                                                                    .databaseName("PRD")
                                                                    .tableName("T_ONE")
                                                                    .columnName("NAME")
                                                                    .build())
                                                 .transTableName("ods_t_one_e")
                                                 .build();
        when(selectSource.catalogCheck(any())).thenReturn(catalog);
        when(selectDs.seatunnelJdbcs(catalogName)).thenReturn(List.of(row(catalogName, "PRD", "T_ONE", "ods_t_one_e"),
                                                                      row(catalogName, "PRD", "T_TWO", "ods_t_two_e")));
        when(selectSource.tables(catalogName)).thenReturn(List.of(blankTable, matchedTable));
        when(selectSource.columns(catalogName)).thenReturn(List.of(blankColumn, matchedColumn));
        
        SourceCatalogDsTransTableNameVo result = service.alignTransTableName(catalogName);
        
        assertEquals(2, result.getTableTotal());
        assertEquals(1, result.getAligned());
        assertEquals(1, result.getMatched());
        assertTrue(result.getMissingTables().isEmpty());
        assertTrue(result.getConflictTables().isEmpty());
        assertEquals("ods_t_one_e", blankTable.getTransTableName());
        assertTrue(blankTable.getTransTableLocked());
        assertEquals("ods_t_one_e", blankColumn.getTransTableName());
        assertEquals("ods_t_two_e", matchedTable.getTransTableName());
        verify(saveSource).tables(List.of(blankTable));
        verify(saveSource).columns(List.of(blankColumn));
    }
    
    @Test
    @DisplayName("同一源表对应多个Doris表时跳过并返回冲突")
    void alignTransTableNameConflict() throws EntityNotFoundException {
        String catalogName = "10.0.0.1:1521:ORACLE:SID:user";
        SourceCatalog catalog = SourceCatalog.builder()
                                             .id(SourceCatalogKey.builder().catalogName(catalogName).build())
                                             .originType(SourceCatalogOriginType.MANUAL)
                                             .build();
        SourceTable table = SourceTable.builder()
                                       .id(SourceTableKey.builder()
                                                         .catalogName(catalogName)
                                                         .databaseName("PRD")
                                                         .tableName("T_ONE")
                                                         .build())
                                       .transTableName("ods_t_one_e")
                                       .build();
        when(selectSource.catalogCheck(any())).thenReturn(catalog);
        when(selectDs.seatunnelJdbcs(catalogName)).thenReturn(List.of(row(catalogName, "PRD", "T_ONE", "ods_t_one_e"),
                                                                      row(catalogName, "PRD", "T_ONE", "ods_t_one_other_e", 4L)));
        when(selectSource.tables(catalogName)).thenReturn(List.of(table));
        
        SourceCatalogDsTransTableNameVo result = service.alignTransTableName(catalogName);
        
        assertEquals(1, result.getTableTotal());
        assertEquals(0, result.getAligned());
        assertEquals(0, result.getMatched());
        assertEquals(1, result.getConflictTables().size());
        assertTrue(result.getConflictTables().getFirst().contains("PRD.T_ONE"));
        assertEquals("ods_t_one_e", table.getTransTableName());
        verify(saveSource, never()).tables(any());
        verify(saveSource, never()).columns(any());
    }
    
    @Test
    @DisplayName("源表未同步时返回缺失表")
    void alignTransTableNameMissing() throws EntityNotFoundException {
        String catalogName = "10.0.0.1:1521:ORACLE:SID:user";
        SourceCatalog catalog = SourceCatalog.builder()
                                             .id(SourceCatalogKey.builder().catalogName(catalogName).build())
                                             .originType(SourceCatalogOriginType.MANUAL)
                                             .build();
        when(selectSource.catalogCheck(any())).thenReturn(catalog);
        when(selectDs.seatunnelJdbcs(catalogName)).thenReturn(List.of(row(catalogName, "PRD", "T_MISSING", "ods_t_missing_e")));
        
        SourceCatalogDsTransTableNameVo result = service.alignTransTableName(catalogName);
        
        assertEquals(1, result.getTableTotal());
        assertEquals(0, result.getAligned());
        assertEquals(1, result.getMissingTables().size());
        assertEquals("PRD.T_MISSING", result.getMissingTables().getFirst());
        verify(saveSource, never()).tables(any());
        verify(saveSource, never()).columns(any());
    }
    
    @Test
    @DisplayName("DS目录未配置时禁止开启数据库和表")
    void rejectEnableUnconfiguredCatalog() throws EntityNotFoundException {
        String catalogName = "10.0.0.1:1521:ORACLE:SID:user";
        SourceCatalog catalog = SourceCatalog.builder()
                                             .id(SourceCatalogKey.builder().catalogName(catalogName).build())
                                             .originType(SourceCatalogOriginType.SEATUNNEL)
                                             .build();
        when(selectSource.catalogCheck(any())).thenReturn(catalog);
        
        assertThrows(RuntimeException.class, () -> service.enable(catalogName));
        verify(saveSource, never()).databases(any());
        verify(saveSource, never()).tables(any());
    }
    
    private DsSeatunnelJdbc row(String catalogName,
                                String databaseName,
                                String tableName,
                                String dorisTable) {
        return row(catalogName, databaseName, tableName, dorisTable, 3L);
    }
    
    private DsSeatunnelJdbc row(String catalogName,
                                String databaseName,
                                String tableName,
                                String dorisTable,
                                Long taskCode) {
        return DsSeatunnelJdbc.builder()
                              .id(DsTaskKey.builder()
                                           .projectCode(1L)
                                           .workflowCode(2L)
                                           .taskCode(taskCode)
                                           .build())
                              .catalogName(catalogName)
                              .host("10.0.0.1")
                              .port(1521)
                              .databaseType("ORACLE")
                              .connectType("SID")
                              .username("user")
                              .databaseName(databaseName)
                              .tableName(tableName)
                              .dorisTable(dorisTable)
                              .build();
    }
    
    private DsProject project(Long projectCode, String projectName) {
        return DsProject.builder()
                        .id(DsProjectKey.builder().projectCode(projectCode).build())
                        .projectName(projectName)
                        .build();
    }
    
    private DsWorkflow workflow(Long projectCode, Long workflowCode, String workflowName) {
        return DsWorkflow.builder()
                         .id(DsWorkflowKey.builder()
                                          .projectCode(projectCode)
                                          .workflowCode(workflowCode)
                                          .build())
                         .workflowName(workflowName)
                         .build();
    }
    
    private DsTask task(Long projectCode, Long workflowCode, Long taskCode, String taskName) {
        return DsTask.builder()
                     .id(DsTaskKey.builder()
                                  .projectCode(projectCode)
                                  .workflowCode(workflowCode)
                                  .taskCode(taskCode)
                                  .build())
                     .taskName(taskName)
                     .build();
    }
}
