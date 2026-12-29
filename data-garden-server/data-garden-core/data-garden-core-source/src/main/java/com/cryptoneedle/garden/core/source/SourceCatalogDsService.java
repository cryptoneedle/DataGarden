package com.cryptoneedle.garden.core.source;

import com.cryptoneedle.garden.common.enums.SourceCatalogOriginType;
import com.cryptoneedle.garden.common.exception.EntityNotFoundException;
import com.cryptoneedle.garden.common.key.source.SourceCatalogKey;
import com.cryptoneedle.garden.core.crud.config.SelectConfigService;
import com.cryptoneedle.garden.core.crud.doris.SelectDorisService;
import com.cryptoneedle.garden.core.crud.ds.SelectDsService;
import com.cryptoneedle.garden.core.crud.source.SaveSourceService;
import com.cryptoneedle.garden.core.crud.source.SelectSourceService;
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
import com.cryptoneedle.garden.infrastructure.vo.source.SourceCatalogDsDatabaseVo;
import com.cryptoneedle.garden.infrastructure.vo.source.SourceCatalogDsEnableVo;
import com.cryptoneedle.garden.infrastructure.vo.source.SourceCatalogDsTableVo;
import com.cryptoneedle.garden.infrastructure.vo.source.SourceCatalogDsTransTableNameVo;
import com.cryptoneedle.garden.infrastructure.vo.source.SourceCatalogDsVo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * <p>description: DS数据源目录服务 </p>
 *
 * @author CryptoNeedle
 * @date 2026-12-09
 */
@Slf4j
@Service
@Transactional(rollbackFor = Exception.class, transactionManager = "primaryTransactionManager")
public class SourceCatalogDsService {
    
    private final SelectDsService selectDs;
    private final SelectSourceService selectSource;
    private final SaveSourceService saveSource;
    private final SelectDorisService selectDoris;
    private final SelectConfigService selectConfig;
    
    public SourceCatalogDsService(SelectDsService selectDs,
                                  SelectSourceService selectSource,
                                  SaveSourceService saveSource,
                                  SelectDorisService selectDoris,
                                  SelectConfigService selectConfig) {
        this.selectDs = selectDs;
        this.selectSource = selectSource;
        this.saveSource = saveSource;
        this.selectDoris = selectDoris;
        this.selectConfig = selectConfig;
    }
    
    /**
     * 扫描全部ds_seatunnel_jdbc，按catalog_name分组返回。
     */
    @Transactional(readOnly = true, transactionManager = "primaryTransactionManager")
    public List<SourceCatalogDsVo> scan() {
        Map<String, List<DsSeatunnelJdbc>> grouped = selectDs.seatunnelJdbcs()
                                                             .stream()
                                                             .filter(row -> StringUtils.isNotBlank(row.getCatalogName()))
                                                             .collect(Collectors.groupingBy(DsSeatunnelJdbc::getCatalogName,
                                                                                            LinkedHashMap::new,
                                                                                            Collectors.toList()));
        List<SourceCatalogDsVo> result = new ArrayList<>(grouped.size());
        DsLookup lookup = loadLookup();
        grouped.forEach((catalogName, rows) -> result.add(build(catalogName, rows, lookup)));
        return result;
    }
    
    /**
     * 查询指定目录的DS配置详情。
     */
    @Transactional(readOnly = true, transactionManager = "primaryTransactionManager")
    public SourceCatalogDsVo detail(String catalogName) throws EntityNotFoundException {
        SourceCatalog catalog = selectSource.catalog(new SourceCatalogKey(catalogName));
        List<DsSeatunnelJdbc> rows = selectDs.seatunnelJdbcs(catalogName);
        if (catalog == null && rows.isEmpty()) {
            throw new EntityNotFoundException("SourceCatalog", catalogName);
        }
        return build(catalogName, rows, loadLookup());
    }
    
    /**
     * 按ds_seatunnel_jdbc中的database_name/table_name，开启已存在的source_database/source_table。
     */
    public SourceCatalogDsEnableVo enable(String catalogName) throws EntityNotFoundException {
        SourceCatalog catalog = selectSource.catalogCheck(new SourceCatalogKey(catalogName));
        if (!SourceCatalogOriginType.MANUAL.equals(catalog.getOriginType())) {
            throw new RuntimeException("DS数据源请先完成配置后再开启数据库和表");
        }
        
        List<DsSeatunnelJdbc> rows = selectDs.seatunnelJdbcs(catalogName);
        Set<String> databaseNames = new LinkedHashSet<>();
        Set<String> tableKeys = new LinkedHashSet<>();
        Map<String, String[]> tableInfos = new LinkedHashMap<>();
        for (DsSeatunnelJdbc row : rows) {
            String databaseName = row.getDatabaseName();
            if (StringUtils.isBlank(databaseName)) {
                continue;
            }
            databaseNames.add(databaseName);
            String tableName = row.getTableName();
            if (StringUtils.isBlank(tableName)) {
                continue;
            }
            String tableKey = tableKey(databaseName, tableName);
            tableKeys.add(tableKey);
            tableInfos.putIfAbsent(tableKey, new String[]{databaseName, tableName});
        }
        
        Map<String, SourceDatabase> databaseMap = selectSource.databases(catalogName)
                                                              .stream()
                                                              .collect(Collectors.toMap(database -> database.getId().getDatabaseName(),
                                                                                        Function.identity(),
                                                                                        (first, second) -> first,
                                                                                        LinkedHashMap::new));
        List<SourceDatabase> updateDatabases = new ArrayList<>();
        List<String> missingDatabases = new ArrayList<>();
        for (String databaseName : databaseNames) {
            SourceDatabase database = databaseMap.get(databaseName);
            if (database == null) {
                missingDatabases.add(databaseName);
                continue;
            }
            if (!Boolean.TRUE.equals(database.getEnabled())) {
                database.setEnabled(true);
                updateDatabases.add(database);
            }
        }
        if (!updateDatabases.isEmpty()) {
            saveSource.databases(updateDatabases);
        }
        
        Map<String, SourceTable> tableMap = selectSource.tables(catalogName)
                                                        .stream()
                                                        .collect(Collectors.toMap(table -> tableKey(table.getId().getDatabaseName(),
                                                                                                    table.getId().getTableName()),
                                                                                  Function.identity(),
                                                                                  (first, second) -> first,
                                                                                  LinkedHashMap::new));
        Set<SourceTable> updateTables = new LinkedHashSet<>();
        List<String> missingTables = new ArrayList<>();
        for (String tableKey : tableKeys) {
            SourceTable table = tableMap.get(tableKey);
            if (table == null) {
                String[] tableInfo = tableInfos.get(tableKey);
                missingTables.add(tableInfo[0] + "." + tableInfo[1]);
                continue;
            }
            if (!Boolean.TRUE.equals(table.getEnabled())) {
                table.setEnabled(true);
                updateTables.add(table);
            }
        }
        
        List<SourceColumn> updateColumns = syncDorisComments(catalogName, tableKeys, tableMap, updateTables);
        if (!updateTables.isEmpty()) {
            saveSource.tables(new ArrayList<>(updateTables));
        }
        if (!updateColumns.isEmpty()) {
            saveSource.columns(updateColumns);
        }
        
        int backfilledColumns = saveSource.updateTransCommentFromDoris(selectConfig.dorisSchemaOds());
        log.info("[ds] 补全转换列注释(全目录): triggerCatalog={}, column={}", catalogName, backfilledColumns);
        
        SourceCatalogDsEnableVo result = SourceCatalogDsEnableVo.builder()
                                                                .databaseTotal(databaseNames.size())
                                                                .databaseEnabled(databaseNames.size() - missingDatabases.size())
                                                                .tableTotal(tableKeys.size())
                                                                .tableEnabled(tableKeys.size() - missingTables.size())
                                                                .missingDatabases(missingDatabases)
                                                                .missingTables(missingTables)
                                                                .build();
        log.info("[ds] 开启已存在数据库和表: catalog={}, database={}/{}, table={}/{}, missingDatabase={}, missingTable={}",
                catalogName, result.getDatabaseEnabled(), result.getDatabaseTotal(),
                result.getTableEnabled(), result.getTableTotal(),
                missingDatabases.size(), missingTables.size());
        return result;
    }
    
    /**
     * 将DS关联表的转换表名一键对齐为Doris表名，空转换表名也会被填充。
     */
    public SourceCatalogDsTransTableNameVo alignTransTableName(String catalogName) throws EntityNotFoundException {
        selectSource.catalogCheck(new SourceCatalogKey(catalogName));
        
        List<DsSeatunnelJdbc> rows = selectDs.seatunnelJdbcs(catalogName);
        Map<String, Set<String>> dorisTableNames = new LinkedHashMap<>();
        Map<String, String[]> tableInfos = new LinkedHashMap<>();
        for (DsSeatunnelJdbc row : rows) {
            String databaseName = row.getDatabaseName();
            String tableName = row.getTableName();
            if (StringUtils.isBlank(databaseName) || StringUtils.isBlank(tableName)) {
                continue;
            }
            String dorisTable = StringUtils.trimToNull(row.getDorisTable());
            if (dorisTable == null) {
                continue;
            }
            String tableKey = tableKey(databaseName, tableName);
            tableInfos.putIfAbsent(tableKey, new String[]{databaseName, tableName});
            dorisTableNames.computeIfAbsent(tableKey, key -> new LinkedHashSet<>()).add(dorisTable);
        }
        
        Map<String, SourceTable> tableMap = selectSource.tables(catalogName)
                                                        .stream()
                                                        .collect(Collectors.toMap(table -> tableKey(table.getId().getDatabaseName(),
                                                                                                    table.getId().getTableName()),
                                                                                  Function.identity(),
                                                                                  (first, second) -> first,
                                                                                  LinkedHashMap::new));
        Map<String, List<SourceColumn>> columnMap = selectSource.columns(catalogName)
                                                                  .stream()
                                                                  .filter(column -> column.getId() != null)
                                                                  .collect(Collectors.groupingBy(column -> tableKey(column.getId().getDatabaseName(),
                                                                                                                    column.getId().getTableName()),
                                                                                                 LinkedHashMap::new,
                                                                                                 Collectors.toList()));
        
        List<SourceTable> updateTables = new ArrayList<>();
        List<SourceColumn> updateColumns = new ArrayList<>();
        List<String> missingTables = new ArrayList<>();
        List<String> conflictTables = new ArrayList<>();
        int matched = 0;
        for (Map.Entry<String, Set<String>> entry : dorisTableNames.entrySet()) {
            String tableKey = entry.getKey();
            String[] tableInfo = tableInfos.get(tableKey);
            String displayTable = tableInfo[0] + "." + tableInfo[1];
            SourceTable table = tableMap.get(tableKey);
            if (table == null) {
                missingTables.add(displayTable);
                continue;
            }
            Set<String> tableDorisNames = entry.getValue();
            if (tableDorisNames.size() > 1) {
                conflictTables.add(displayTable + ": " + String.join(", ", tableDorisNames));
                continue;
            }
            String dorisTable = tableDorisNames.iterator().next();
            if (Objects.equals(table.getTransTableName(), dorisTable)) {
                matched++;
                continue;
            }
            table.setTransTableName(dorisTable);
            table.setTransTableLocked(true);
            updateTables.add(table);
            for (SourceColumn column : columnMap.getOrDefault(tableKey, List.of())) {
                if (!Objects.equals(column.getTransTableName(), dorisTable)) {
                    column.setTransTableName(dorisTable);
                    updateColumns.add(column);
                }
            }
        }
        
        if (!updateTables.isEmpty()) {
            saveSource.tables(updateTables);
        }
        if (!updateColumns.isEmpty()) {
            saveSource.columns(updateColumns);
        }
        
        SourceCatalogDsTransTableNameVo result = SourceCatalogDsTransTableNameVo.builder()
                                                                                .tableTotal(dorisTableNames.size())
                                                                                .aligned(updateTables.size())
                                                                                .matched(matched)
                                                                                .missingTables(missingTables)
                                                                                .conflictTables(conflictTables)
                                                                                .build();
        log.info("[ds] 一键对齐转换表名: catalog={}, table={}, aligned={}, matched={}, missing={}, conflict={}",
                catalogName, result.getTableTotal(), result.getAligned(), result.getMatched(),
                missingTables.size(), conflictTables.size());
        return result;
    }
    
    /**
     * 按trans_table_name/trans_column_name从Doris元数据同步转换表注释、转换列注释。
     */
    private List<SourceColumn> syncDorisComments(String catalogName,
                                                 Set<String> tableKeys,
                                                 Map<String, SourceTable> sourceTableMap,
                                                 Set<SourceTable> updateTables) {
        String odsSchema = selectConfig.dorisSchemaOds();
        Map<String, DorisTable> dorisTableMap = selectDoris.tables(odsSchema)
                                                           .stream()
                                                           .filter(table -> table.getId() != null && StringUtils.isNotBlank(table.getId().getTableName()))
                                                           .collect(Collectors.toMap(table -> table.getId().getTableName(),
                                                                                     Function.identity(),
                                                                                     (first, second) -> first,
                                                                                     LinkedHashMap::new));
        Map<String, DorisColumn> dorisColumnMap = selectDoris.columns(odsSchema)
                                                             .stream()
                                                             .filter(column -> column.getId() != null
                                                                     && StringUtils.isNotBlank(column.getId().getTableName())
                                                                     && StringUtils.isNotBlank(column.getId().getColumnName()))
                                                             .collect(Collectors.toMap(column -> dorisColumnKey(column.getId().getTableName(),
                                                                                                                column.getId().getColumnName()),
                                                                                       Function.identity(),
                                                                                       (first, second) -> first,
                                                                                       LinkedHashMap::new));
        Map<String, List<SourceColumn>> sourceColumns = selectSource.columns(catalogName)
                                                                     .stream()
                                                                     .filter(column -> column.getId() != null)
                                                                     .collect(Collectors.groupingBy(column -> tableKey(column.getId().getDatabaseName(),
                                                                                                                       column.getId().getTableName()),
                                                                                                    LinkedHashMap::new,
                                                                                                    Collectors.toList()));
        
        List<SourceColumn> updateColumns = new ArrayList<>();
        int tableCommentNum = 0;
        int columnCommentNum = 0;
        for (String tableKey : tableKeys) {
            SourceTable sourceTable = sourceTableMap.get(tableKey);
            if (sourceTable == null || StringUtils.isBlank(sourceTable.getTransTableName())) {
                continue;
            }
            DorisTable dorisTable = dorisTableMap.get(sourceTable.getTransTableName());
            if (dorisTable == null) {
                continue;
            }
            if (!Boolean.TRUE.equals(sourceTable.getTransCommentLocked())
                    && !Objects.equals(sourceTable.getTransComment(), dorisTable.getComment())) {
                sourceTable.setTransComment(dorisTable.getComment());
                updateTables.add(sourceTable);
                tableCommentNum++;
            }
            for (SourceColumn column : sourceColumns.getOrDefault(tableKey, List.of())) {
                if (Boolean.TRUE.equals(column.getTransCommentLocked())
                        || StringUtils.isBlank(column.getTransColumnName())) {
                    continue;
                }
                DorisColumn dorisColumn = dorisColumnMap.get(dorisColumnKey(sourceTable.getTransTableName(),
                                                                            column.getTransColumnName()));
                if (dorisColumn == null || Objects.equals(column.getTransComment(), dorisColumn.getComment())) {
                    continue;
                }
                column.setTransComment(dorisColumn.getComment());
                updateColumns.add(column);
                columnCommentNum++;
            }
        }
        log.info("[ds] 同步Doris转换注释: catalog={}, table={}, column={}", catalogName, tableCommentNum, columnCommentNum);
        return updateColumns;
    }
    
    private SourceCatalogDsVo build(String catalogName, List<DsSeatunnelJdbc> rows, DsLookup lookup) {
        SourceCatalog catalog = selectSource.catalog(new SourceCatalogKey(catalogName));
        DsSeatunnelJdbc first = rows.isEmpty() ? null : rows.getFirst();
        
        SourceCatalogOriginType originType = catalog != null && catalog.getOriginType() != null
                ? catalog.getOriginType()
                : SourceCatalogOriginType.SEATUNNEL;
        
        SourceCatalogDsVo.SourceCatalogDsVoBuilder builder = SourceCatalogDsVo.builder()
                                                                            .catalogName(catalogName)
                                                                            .originType(originType)
                                                                            .configured(SourceCatalogOriginType.MANUAL.equals(originType))
                                                                            .enabled(catalog != null && Boolean.TRUE.equals(catalog.getEnabled()))
                                                                            .dorisCatalog(catalog != null ? catalog.getDorisCatalog() : null)
                                                                            .systemCode(catalog != null ? catalog.getSystemCode() : null)
                                                                            .collectFrequency(catalog != null ? catalog.getCollectFrequency() : null)
                                                                            .collectTimePoint(catalog != null ? catalog.getCollectTimePoint() : null);
        
        if (catalog != null) {
            builder.host(StringUtils.defaultIfBlank(catalog.getHost(), first != null ? first.getHost() : null))
                   .port(catalog.getPort() != null ? catalog.getPort() : (first != null ? first.getPort() : null))
                   .databaseType(StringUtils.defaultIfBlank(catalog.getDatabaseType(), first != null ? first.getDatabaseType() : null))
                   .connectType(StringUtils.defaultIfBlank(catalog.getConnectType(), first != null ? first.getConnectType() : null))
                   .route(StringUtils.defaultIfBlank(catalog.getRoute(), first != null ? first.getRoute() : null))
                   .username(StringUtils.defaultIfBlank(catalog.getUsername(), first != null ? first.getUsername() : null))
                   .password(StringUtils.defaultIfBlank(catalog.getPassword(), first != null ? first.getPassword() : null));
        } else if (first != null) {
            builder.host(first.getHost())
                   .port(first.getPort())
                   .databaseType(first.getDatabaseType())
                   .connectType(first.getConnectType())
                   .route(first.getRoute())
                   .username(first.getUsername())
                   .password(first.getPassword());
        }
        
        Map<String, SourceDatabase> databaseMap = selectSource.databases(catalogName)
                                                              .stream()
                                                              .collect(Collectors.toMap(database -> database.getId().getDatabaseName(),
                                                                                        Function.identity(),
                                                                                        (firstDb, secondDb) -> firstDb,
                                                                                        LinkedHashMap::new));
        Map<String, SourceTable> tableMap = selectSource.tables(catalogName)
                                                        .stream()
                                                        .collect(Collectors.toMap(table -> tableKey(table.getId().getDatabaseName(),
                                                                                                    table.getId().getTableName()),
                                                                                  Function.identity(),
                                                                                  (firstTable, secondTable) -> firstTable,
                                                                                  LinkedHashMap::new));
        
        Map<String, SourceCatalogDsDatabaseVo> databases = new LinkedHashMap<>();
        Map<String, SourceCatalogDsTableVo> tables = new LinkedHashMap<>();
        for (DsSeatunnelJdbc row : rows) {
            String databaseName = row.getDatabaseName();
            if (StringUtils.isNotBlank(databaseName)) {
                SourceDatabase database = databaseMap.get(databaseName);
                databases.putIfAbsent(databaseName,
                                      SourceCatalogDsDatabaseVo.builder()
                                                               .databaseName(databaseName)
                                                               .exists(database != null)
                                                               .enabled(database != null && Boolean.TRUE.equals(database.getEnabled()))
                                                               .build());
            }
            
            String tableName = row.getTableName();
            if (StringUtils.isBlank(databaseName) || StringUtils.isBlank(tableName)) {
                continue;
            }
            
            Long projectCode = row.getId() != null ? row.getId().getProjectCode() : null;
            Long workflowCode = row.getId() != null ? row.getId().getWorkflowCode() : null;
            Long taskCode = row.getId() != null ? row.getId().getTaskCode() : null;
            DsWorkflow workflow = lookup.workflows().get(workflowKey(projectCode, workflowCode));
            DsTask task = lookup.tasks().get(taskKey(projectCode, workflowCode, taskCode));
            String projectName = projectCode != null ? lookup.projectNames().get(projectCode) : null;
            if (StringUtils.isBlank(projectName) && workflow != null) {
                projectName = workflow.getProjectName();
            }
            if (StringUtils.isBlank(projectName) && task != null) {
                projectName = task.getProjectName();
            }
            String workflowName = workflow != null ? workflow.getWorkflowName() : null;
            String taskName = task != null ? task.getTaskName() : null;
            
            String key = taskKey(projectCode, workflowCode, taskCode)
                    + "\u0000" + tableKey(databaseName, tableName)
                    + "\u0000" + StringUtils.defaultString(row.getDorisTable());
            SourceTable table = tableMap.get(tableKey(databaseName, tableName));
            tables.putIfAbsent(key,
                               SourceCatalogDsTableVo.builder()
                                                     .projectCode(projectCode)
                                                     .projectName(projectName)
                                                     .workflowCode(workflowCode)
                                                     .workflowName(workflowName)
                                                     .taskCode(taskCode)
                                                     .taskName(taskName)
                                                     .databaseName(databaseName)
                                                     .tableName(tableName)
                                                     .transTableName(table != null ? table.getTransTableName() : null)
                                                     .dorisTable(row.getDorisTable())
                                                     .exists(table != null)
                                                     .enabled(table != null && Boolean.TRUE.equals(table.getEnabled()))
                                                     .build());
        }
        
        return builder.databases(new ArrayList<>(databases.values()))
                      .tables(new ArrayList<>(tables.values()))
                      .build();
    }
    
    private DsLookup loadLookup() {
        Map<Long, String> projectNames = new LinkedHashMap<>();
        for (DsProject project : selectDs.projects()) {
            if (project.getId() != null && project.getId().getProjectCode() != null) {
                projectNames.putIfAbsent(project.getId().getProjectCode(), project.getProjectName());
            }
        }
        
        Map<String, DsWorkflow> workflows = new LinkedHashMap<>();
        for (DsWorkflow workflow : selectDs.workflows()) {
            if (workflow.getId() != null
                    && workflow.getId().getProjectCode() != null
                    && workflow.getId().getWorkflowCode() != null) {
                workflows.putIfAbsent(workflowKey(workflow.getId().getProjectCode(), workflow.getId().getWorkflowCode()), workflow);
            }
        }
        
        Map<String, DsTask> tasks = new LinkedHashMap<>();
        for (DsTask task : selectDs.tasks()) {
            if (task.getId() != null
                    && task.getId().getProjectCode() != null
                    && task.getId().getWorkflowCode() != null
                    && task.getId().getTaskCode() != null) {
                tasks.putIfAbsent(taskKey(task.getId().getProjectCode(),
                                          task.getId().getWorkflowCode(),
                                          task.getId().getTaskCode()), task);
            }
        }
        return new DsLookup(projectNames, workflows, tasks);
    }
    
    private String workflowKey(Long projectCode, Long workflowCode) {
        return String.valueOf(projectCode) + ":" + String.valueOf(workflowCode);
    }
    
    private String taskKey(Long projectCode, Long workflowCode, Long taskCode) {
        return workflowKey(projectCode, workflowCode) + ":" + String.valueOf(taskCode);
    }
    
    private String tableKey(String databaseName, String tableName) {
        return StringUtils.defaultString(databaseName) + "\u0000" + StringUtils.defaultString(tableName);
    }
    
    private String dorisColumnKey(String tableName, String columnName) {
        return StringUtils.defaultString(tableName) + "\u0000" + StringUtils.defaultString(columnName);
    }
    
    private record DsLookup(Map<Long, String> projectNames,
                            Map<String, DsWorkflow> workflows,
                            Map<String, DsTask> tasks) {
    }
}
