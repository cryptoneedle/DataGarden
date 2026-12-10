package com.cryptoneedle.garden.core.ds;

import com.cryptoneedle.garden.common.enums.SourceCatalogOriginType;
import com.cryptoneedle.garden.common.enums.SourceCollectFrequencyType;
import com.cryptoneedle.garden.common.key.ds.DsTaskKey;
import com.cryptoneedle.garden.common.key.source.SourceCatalogKey;
import com.cryptoneedle.garden.core.crud.ds.DeleteDsService;
import com.cryptoneedle.garden.core.crud.ds.SaveDsService;
import com.cryptoneedle.garden.core.crud.ds.SelectDsService;
import com.cryptoneedle.garden.core.crud.source.SelectSourceService;
import com.cryptoneedle.garden.infrastructure.entity.ds.DsSeatunnelJdbc;
import com.cryptoneedle.garden.infrastructure.entity.ds.DsTask;
import com.cryptoneedle.garden.infrastructure.entity.source.SourceCatalog;
import com.cryptoneedle.garden.spi.DataSourceSpiLoader;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * <p>description: DolphinScheduler-Seatunnel-JDBC采集信息同步 </p>
 *
 * @author CryptoNeedle
 * @date 2026-12-08
 */
@Slf4j
@Service
@Transactional(rollbackFor = Exception.class, transactionManager = "primaryTransactionManager")
public class SeatunnelJdbcSyncService {
    
    private static final String TASK_TYPE_SEATUNNEL = "SEATUNNEL";
    private static final Object CATALOG_LOCK = new Object();
    
    private final SelectDsService select;
    private final SaveDsService save;
    private final DeleteDsService delete;
    private final SelectSourceService selectSource;
    private final SeatunnelSourceCatalogService catalogService;
    private final SeatunnelJdbcParser parser;
    
    public SeatunnelJdbcSyncService(SelectDsService select,
                                    SaveDsService save,
                                    DeleteDsService delete,
                                    SelectSourceService selectSource,
                                    SeatunnelSourceCatalogService catalogService,
                                    SeatunnelJdbcParser parser) {
        this.select = select;
        this.save = save;
        this.delete = delete;
        this.selectSource = selectSource;
        this.catalogService = catalogService;
        this.parser = parser;
    }
    
    /**
     * 同步Seatunnel JDBC采集信息
     *
     * @param addList       新增任务
     * @param saveList      保存任务（已更新为新值）
     * @param removeList    删除任务
     * @param oldTaskParams 更新前的任务参数
     */
    public void sync(List<DsTask> addList,
                     List<DsTask> saveList,
                     List<DsTask> removeList,
                     Map<DsTaskKey, String> oldTaskParams) {
        Map<DsTaskKey, DsSeatunnelJdbc> originMap = select.seatunnelJdbcs()
                                                          .stream()
                                                          .collect(Collectors.toMap(DsSeatunnelJdbc::getId,
                                                                                    Function.identity(),
                                                                                    (first, second) -> second,
                                                                                    LinkedHashMap::new));
        Map<DsTaskKey, DsSeatunnelJdbc> saveMap = new LinkedHashMap<>();
        Map<DsTaskKey, DsSeatunnelJdbc> deleteMap = new LinkedHashMap<>();
        int parseNum = 0;
        int skipNum = 0;
        
        // 新增任务：直接解析
        for (DsTask task : addList) {
            DsSeatunnelJdbc origin = originMap.get(task.getId());
            if (!isSeatunnel(task)) {
                if (origin != null) {
                    deleteMap.put(task.getId(), origin);
                }
                continue;
            }
            parseNum++;
            handle(task, origin, saveMap, deleteMap);
        }
        
        // 已存在任务：参数变更才重新解析；没有解析记录时补全（首次同步/失败重试）
        for (DsTask task : saveList) {
            DsSeatunnelJdbc origin = originMap.get(task.getId());
            // 任务类型不再是Seatunnel，清理旧解析记录
            if (!isSeatunnel(task)) {
                if (origin != null) {
                    saveMap.remove(task.getId());
                    deleteMap.put(task.getId(), origin);
                }
                continue;
            }
            boolean changed = !Objects.equals(oldTaskParams.get(task.getId()), task.getTaskParams());
            // 已有解析记录但Doris表为空，说明是新增字段后的历史数据，需要补解析一次
            boolean needBackfillDorisTable = origin != null && origin.getDorisTable() == null;
            if (!changed && origin != null && !needBackfillDorisTable) {
                skipNum++;
                continue;
            }
            if (!changed && !needBackfillDorisTable && !maybeJdbc(task.getTaskParams())) {
                skipNum++;
                continue;
            }
            parseNum++;
            handle(task, origin, saveMap, deleteMap);
        }
        
        // 删除任务：同步删除解析记录
        for (DsTask task : removeList) {
            DsSeatunnelJdbc origin = originMap.get(task.getId());
            if (origin != null) {
                saveMap.remove(task.getId());
                deleteMap.put(task.getId(), origin);
            }
        }
        
        if (!saveMap.isEmpty()) {
            save.seatunnelJdbcs(new ArrayList<>(saveMap.values()));
        }
        if (!deleteMap.isEmpty()) {
            delete.seatunnelJdbcs(new ArrayList<>(deleteMap.values()));
        }
        
        // 同步完成后统一匹配/创建source_catalog，并回写catalog_name
        syncCatalogNames();
        
        log.info("[sync] DolphinScheduler Seatunnel-JDBC 完成: parse={}, save={}, delete={}, skip={}",
                parseNum, saveMap.size(), deleteMap.size(), skipNum);
    }
    
    private void handle(DsTask task,
                        DsSeatunnelJdbc origin,
                        Map<DsTaskKey, DsSeatunnelJdbc> saveMap,
                        Map<DsTaskKey, DsSeatunnelJdbc> deleteMap) {
        SeatunnelJdbcParser.ParseResult result = parser.parse(task.getTaskParams());
        switch (result.status()) {
            case JDBC -> {
                saveMap.put(task.getId(), toEntity(task.getId(), result.config()));
                deleteMap.remove(task.getId());
            }
            case NOT_JDBC -> {
                saveMap.remove(task.getId());
                if (origin != null) {
                    deleteMap.put(task.getId(), origin);
                }
            }
            case INVALID -> log.warn("[sync] Seatunnel-JDBC 解析失败: projectCode={}, workflowCode={}, taskCode={}, taskName={}, message={}",
                    task.getId().getProjectCode(),
                    task.getId().getWorkflowCode(),
                    task.getId().getTaskCode(),
                    task.getTaskName(),
                    result.message());
        }
    }
    
    private DsSeatunnelJdbc toEntity(DsTaskKey id, SeatunnelJdbcParser.JdbcConfig config) {
        return DsSeatunnelJdbc.builder()
                              .id(id)
                              .host(config.host())
                              .port(config.port())
                              .databaseType(config.databaseType())
                              .connectType(config.connectType())
                              .route(config.route())
                              .username(config.username())
                              .password(config.password())
                              .databaseName(config.databaseName())
                              .tableName(config.tableName())
                              .dorisTable(config.dorisTable())
                              .build();
    }
    
    private void syncCatalogNames() {
        List<DsSeatunnelJdbc> rows = select.seatunnelJdbcs();
        if (rows.isEmpty()) {
            return;
        }
        
        List<SourceCatalog> sourceCatalogs = new ArrayList<>(selectSource.catalogs());
        List<DsSeatunnelJdbc> updateList = new ArrayList<>();
        int matchedNum = 0;
        int createdNum = 0;
        int skippedNum = 0;
        
        for (DsSeatunnelJdbc row : rows) {
            SourceCatalog catalog = findSourceCatalog(sourceCatalogs, row);
            String catalogName;
            if (catalog != null) {
                catalogName = catalog.getId().getCatalogName();
                matchedNum++;
            } else {
                catalogName = createSourceCatalog(sourceCatalogs, row);
                if (catalogName != null) {
                    createdNum++;
                } else {
                    skippedNum++;
                }
            }
            
            if (!Objects.equals(row.getCatalogName(), catalogName)) {
                row.setCatalogName(catalogName);
                updateList.add(row);
            }
        }
        
        if (!updateList.isEmpty()) {
            save.seatunnelJdbcs(updateList);
        }
        log.info("[sync] DolphinScheduler Seatunnel-source_catalog 关联完成: matched={}, created={}, skipped={}, updated={}",
                matchedNum, createdNum, skippedNum, updateList.size());
    }
    
    private SourceCatalog findSourceCatalog(List<SourceCatalog> sourceCatalogs, DsSeatunnelJdbc row) {
        // 优先沿用已关联的catalog_name，避免DS目录完成配置/改名后再次同步时重复创建目录
        if (StringUtils.isNotBlank(row.getCatalogName())) {
            for (SourceCatalog catalog : sourceCatalogs) {
                if (StringUtils.equals(row.getCatalogName(), catalog.getId().getCatalogName())) {
                    return catalog;
                }
            }
        }
        for (SourceCatalog catalog : sourceCatalogs) {
            if (SeatunnelCatalogMatcher.matches(catalog, row)) {
                return catalog;
            }
        }
        return null;
    }
    
    private String createSourceCatalog(List<SourceCatalog> sourceCatalogs, DsSeatunnelJdbc row) {
        if (!DataSourceSpiLoader.isSupported(row.getDatabaseType())) {
            log.debug("[sync] 数据库类型不支持，跳过source_catalog创建: type={}, host={}, port={}, route={}, user={}",
                    row.getDatabaseType(), row.getHost(), row.getPort(), row.getRoute(), row.getUsername());
            return null;
        }
        
        String catalogName = SeatunnelCatalogMatcher.catalogName(row);
        synchronized (CATALOG_LOCK) {
            // 同一批同步内可能已创建
            for (SourceCatalog catalog : sourceCatalogs) {
                if (catalogName.equals(catalog.getId().getCatalogName())) {
                    if (!SeatunnelCatalogMatcher.matches(catalog, row)) {
                        log.error("[sync] source_catalog目录名冲突，连接信息不一致: {}", catalogName);
                        return null;
                    }
                    return catalogName;
                }
                if (SeatunnelCatalogMatcher.matches(catalog, row)) {
                    return catalog.getId().getCatalogName();
                }
            }
            
            // 其他事务可能已创建
            SourceCatalog existing = selectSource.catalog(catalogName);
            if (existing != null) {
                if (!SeatunnelCatalogMatcher.matches(existing, row)) {
                    log.error("[sync] source_catalog目录名冲突，连接信息不一致: {}", catalogName);
                    return null;
                }
                sourceCatalogs.add(existing);
                return existing.getId().getCatalogName();
            }
            
            SourceCatalog candidate = buildSourceCatalog(row, catalogName);
            if (candidate == null) {
                return null;
            }
            
            try {
                SourceCatalog created = catalogService.ensure(candidate);
                sourceCatalogs.add(created);
                return created.getId().getCatalogName();
            } catch (Exception e) {
                log.error("[sync] source_catalog创建失败: {}", catalogName, e);
                SourceCatalog fallback = selectSource.catalog(catalogName);
                if (fallback != null) {
                    sourceCatalogs.add(fallback);
                    return fallback.getId().getCatalogName();
                }
                return null;
            }
        }
    }
    
    private SourceCatalog buildSourceCatalog(DsSeatunnelJdbc row, String catalogName) {
        SourceCatalog catalog = SourceCatalog.builder()
                                             .id(SourceCatalogKey.builder().catalogName(catalogName).build())
                                             .host(row.getHost())
                                             .port(row.getPort())
                                             .databaseType(row.getDatabaseType())
                                             .connectType(row.getConnectType())
                                             .route(row.getRoute())
                                             .username(row.getUsername())
                                             .password(row.getPassword())
                                             .collectFrequency(SourceCollectFrequencyType.HOUR)
                                             .collectTimePoint(0)
                                             .serverConnected(false)
                                             .jdbcConnected(false)
                                             .dorisConnected(false)
                                             .enabled(false)
                                             .originType(SourceCatalogOriginType.SEATUNNEL)
                                             .build();
        try {
            catalog.setUrl(DataSourceSpiLoader.getProvider(catalog.getDatabaseType()).buildJdbcUrl(catalog));
            return catalog;
        } catch (Exception e) {
            log.error("[sync] source_catalog URL构建失败: type={}, host={}, route={}, user={}",
                    row.getDatabaseType(), row.getHost(), row.getRoute(), row.getUsername(), e);
            return null;
        }
    }
    
    private boolean isSeatunnel(DsTask task) {
        return TASK_TYPE_SEATUNNEL.equalsIgnoreCase(task.getTaskType());
    }
    
    private boolean maybeJdbc(String taskParams) {
        return taskParams != null && taskParams.toLowerCase(Locale.ROOT).contains("jdbc");
    }
}
