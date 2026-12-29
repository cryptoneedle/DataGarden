package com.cryptoneedle.garden.api.controller;

import com.bubbles.engine.common.core.result.Result;
import com.cryptoneedle.garden.common.enums.SourceCollectFrequencyType;
import com.cryptoneedle.garden.common.enums.SourceDimensionType;
import com.cryptoneedle.garden.common.exception.EntityNotFoundException;
import com.cryptoneedle.garden.common.key.source.SourceCatalogKey;
import com.cryptoneedle.garden.common.key.source.SourceColumnKey;
import com.cryptoneedle.garden.common.key.source.SourceDatabaseKey;
import com.cryptoneedle.garden.common.key.source.SourceTableKey;
import com.cryptoneedle.garden.core.crud.config.SelectConfigService;
import com.cryptoneedle.garden.core.crud.source.*;
import com.cryptoneedle.garden.core.source.SourceCatalogDsService;
import com.cryptoneedle.garden.core.source.SourceService;
import com.cryptoneedle.garden.core.source.SourceSyncService;
import com.cryptoneedle.garden.core.source.SourceTransformService;
import com.cryptoneedle.garden.infrastructure.entity.source.SourceCatalog;
import com.cryptoneedle.garden.infrastructure.entity.source.SourceColumn;
import com.cryptoneedle.garden.infrastructure.entity.source.SourceDatabase;
import com.cryptoneedle.garden.infrastructure.entity.source.SourceTable;
import com.cryptoneedle.garden.infrastructure.vo.source.SourceCatalogSaveVo;
import com.cryptoneedle.garden.infrastructure.vo.source.SourceColumnAlterCommentVo;
import com.cryptoneedle.garden.infrastructure.vo.source.SourceTableAlterCommentVo;
import com.cryptoneedle.garden.spi.DataSourceProvider;
import com.cryptoneedle.garden.spi.DataSourceSpiLoader;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * <p>description:  </p>
 *
 * @author CryptoNeedle
 * @date 2025-12-20
 */
@Slf4j
@RestController
@RequestMapping("/source")
public class SourceController {
    
    private final SourceService sourceService;
    private final SourceTransformService sourceTransformService;
    private final SourceSyncService sourceSyncService;
    private final SourceCatalogDsService sourceCatalogDsService;
    private final SelectConfigService selectConfig;
    public final AddSourceService add;
    public final SelectSourceService select;
    public final SaveSourceService save;
    public final DeleteSourceService delete;
    public final PatchSourceService patch;
    
    public SourceController(SourceService sourceService,
                            SourceTransformService sourceTransformService,
                            SourceSyncService sourceSyncService,
                            SourceCatalogDsService sourceCatalogDsService,
                            SelectConfigService selectConfig,
                            AddSourceService add,
                            SelectSourceService select,
                            SaveSourceService save,
                            DeleteSourceService delete,
                            PatchSourceService patch) {
        this.sourceService = sourceService;
        this.sourceTransformService = sourceTransformService;
        this.sourceSyncService = sourceSyncService;
        this.sourceCatalogDsService = sourceCatalogDsService;
        this.selectConfig = selectConfig;
        this.add = add;
        this.select = select;
        this.save = save;
        this.delete = delete;
        this.patch = patch;
    }
    
    @PostMapping("/ssh/list")
    public Result<?> sshHosts() {
        return Result.success(selectConfig.sshs()
                                          .stream()
                                          .map(ssh -> ssh.getId().getHost())
                                          .filter(host -> host != null && !host.isBlank())
                                          .distinct()
                                          .toList());
    }
    
    @PostMapping("/catalog/test/server")
    public Result<?> testAddCatalogServer(@Valid @RequestBody SourceCatalogSaveVo vo) {
        return Result.success(sourceService.testServer(vo.sourceCatalog(), vo.isNeedStore()));
    }
    
    @PostMapping("/catalog/test/jdbc")
    public Result<?> testAddCatalogJdbc(@Valid @RequestBody SourceCatalogSaveVo vo) {
        sourceService.fillPassword(vo);
        sourceService.fillConfigSsh(vo);
        return Result.success(sourceService.testJdbc(vo.sourceCatalog(), vo.isNeedStore()));
    }
    
    @PostMapping("/catalog/test/doris")
    public Result<?> testAddCatalogDoris(@Valid @RequestBody SourceCatalogSaveVo vo) {
        sourceService.fillPassword(vo);
        return Result.success(sourceService.testDoris(vo.sourceCatalog(), vo.isNeedStore()));
    }
    
    @PostMapping("/catalog/add")
    public Result<?> addCatalog(@Valid @RequestBody SourceCatalogSaveVo vo) {
        sourceService.addVo(vo);
        return Result.success();
    }
    
    @PostMapping("/catalog/save")
    public Result<?> saveCatalog(@Valid @RequestBody SourceCatalogSaveVo vo) throws EntityNotFoundException {
        sourceService.fillPassword(vo);
        sourceService.saveVo(vo);
        return Result.success();
    }
    
    @PostMapping("/catalog/tree")
    public Result<?> catalogTree() {
        return Result.success(select.tree());
    }
    
    @PostMapping("/catalog/ds/scan")
    public Result<?> scanDsCatalogs() {
        return Result.success(sourceCatalogDsService.scan());
    }
    
    @PostMapping("/catalog/ds/{catalogName}")
    public Result<?> dsCatalog(@PathVariable("catalogName") String catalogName) throws EntityNotFoundException {
        return Result.success(sourceCatalogDsService.detail(catalogName));
    }
    
    @PostMapping("/catalog/{catalogName}/ds/enabled")
    public Result<?> enableDsCatalogDatabasesTables(@PathVariable("catalogName") String catalogName) throws EntityNotFoundException {
        return Result.success(sourceCatalogDsService.enable(catalogName));
    }
    
    @PostMapping("/catalog/{catalogName}/ds/transTableName/align")
    public Result<?> alignDsCatalogTransTableName(@PathVariable("catalogName") String catalogName) throws EntityNotFoundException {
        return Result.success(sourceCatalogDsService.alignTransTableName(catalogName));
    }
    
    @PostMapping("/catalog/{catalogName}/sync")
    public Result<?> syncCatalog(@PathVariable("catalogName") String catalogName) throws EntityNotFoundException {
        SourceCatalog catalog = select.catalogCheck(new SourceCatalogKey(catalogName));
        sourceSyncService.syncCatalog(catalog, true);
        return Result.success();
    }
    
    @PostMapping("/catalog/{catalogName}/database/{databaseName}/sync")
    public Result<?> syncDatabase(@PathVariable("catalogName") String catalogName,
                                  @PathVariable("databaseName") String databaseName) throws EntityNotFoundException {
        SourceCatalog catalog = select.catalogCheck(new SourceCatalogKey(catalogName));
        SourceDatabase database = select.databaseCheck(new SourceDatabaseKey(catalogName, databaseName));
        sourceSyncService.syncDatabase(catalog, database, false);
        return Result.success();
    }
    
    @PostMapping("/catalog/{catalogName}/database/{databaseName}/table/{tableName}/sync")
    public Result<?> syncTable(@PathVariable("catalogName") String catalogName,
                               @PathVariable("databaseName") String databaseName,
                               @PathVariable("tableName") String tableName) throws EntityNotFoundException {
        SourceCatalog catalog = select.catalogCheck(new SourceCatalogKey(catalogName));
        SourceDatabase database = select.databaseCheck(new SourceDatabaseKey(catalogName, databaseName));
        SourceTable table = select.tableCheck(new SourceTableKey(catalogName, databaseName, tableName));
        sourceSyncService.syncTable(catalog, database, table);
        return Result.success();
    }
    
    @PostMapping("/catalog/{catalogName}")
    public Result<SourceCatalog> catalog(@PathVariable("catalogName") String catalogName) {
        return Result.success(select.catalog(catalogName));
    }
    
    @PostMapping("/catalog/{catalogName}/database/{databaseName}")
    public Result<SourceDatabase> database(@PathVariable("catalogName") String catalogName,
                                          @PathVariable("databaseName") String databaseName) {
        return Result.success(select.database(new SourceDatabaseKey(catalogName, databaseName)));
    }
    
    @PostMapping("/catalog/{catalogName}/database/{databaseName}/table/{tableName}")
    public Result<SourceTable> table(@PathVariable("catalogName") String catalogName,
                                       @PathVariable("databaseName") String databaseName,
                                       @PathVariable("tableName") String tableName) {
        return Result.success(select.table(new SourceTableKey(catalogName, databaseName, tableName)));
    }
    
    @PostMapping("/catalog/{catalogName}/database/list")
    public Result<?> databases(@PathVariable("catalogName") String catalogName,
                               @RequestParam Boolean onlyEnabled) {
        if (onlyEnabled) {
            return Result.success(select.databasesEnabled(catalogName));
        } else {
            return Result.success(select.databases(catalogName));
        }
    }
    
    @PostMapping("/catalog/{catalogName}/database/{databaseName}/table/list")
    public Result<?> tables(@PathVariable("catalogName") String catalogName,
                            @PathVariable("databaseName") String databaseName,
                            @RequestParam Boolean onlyEnabled) {
        if (onlyEnabled) {
            return Result.success(select.tablesEnabled(catalogName, databaseName));
        } else {
            return Result.success(select.tables(catalogName, databaseName));
        }
    }
    
    @PostMapping("/catalog/{catalogName}/database/{databaseName}/table/{tableName}/column/list")
    public Result<?> columns(@PathVariable("catalogName") String catalogName,
                             @PathVariable("databaseName") String databaseName,
                             @PathVariable("tableName") String tableName) {
        return Result.success(select.columns(catalogName, databaseName, tableName));
    }
    
    @PostMapping("/catalog/{catalogName}/database/{databaseName}/table/{tableName}/dimension/list")
    public Result<?> dimensions(@PathVariable("catalogName") String catalogName,
                                @PathVariable("databaseName") String databaseName,
                                @PathVariable("tableName") String tableName) {
        return Result.success(select.dimensions(catalogName, databaseName, tableName));
    }
    
    @PostMapping("/catalog/{catalogName}/enabled")
    public Result<?> catalogEnabled(@PathVariable("catalogName") String catalogName,
                                    @RequestParam Boolean enabled) throws EntityNotFoundException {
        SourceCatalog catalog = select.catalogCheck(new SourceCatalogKey(catalogName));
        patch.catalogEnabled(catalog, enabled);
        return Result.success();
    }
    
    @PostMapping("/catalog/{catalogName}/database/{databaseName}/enabled")
    public Result<?> databaseEnabled(@PathVariable("catalogName") String catalogName,
                                     @PathVariable("databaseName") String databaseName,
                                     @RequestParam Boolean enabled) throws EntityNotFoundException {
        SourceDatabase database = select.databaseCheck(new SourceDatabaseKey(catalogName, databaseName));
        patch.databaseEnabled(database, enabled);
        return Result.success();
    }
    
    @PostMapping("/catalog/{catalogName}/database/enabled/batch")
    public Result<?> databaseEnabledBatch(@PathVariable("catalogName") String catalogName,
                                         @RequestBody List<String> databaseNames) {
        patch.databaseEnabledBatch(catalogName, databaseNames);
        return Result.success();
    }
    
    @PostMapping("/catalog/{catalogName}/database/{databaseName}/table/{tableName}/enabled")
    public Result<?> tableEnabled(@PathVariable("catalogName") String catalogName,
                                  @PathVariable("databaseName") String databaseName,
                                  @PathVariable("tableName") String tableName,
                                  @RequestParam Boolean enabled) throws EntityNotFoundException {
        SourceTable table = select.tableCheck(new SourceTableKey(catalogName, databaseName, tableName));
        patch.tableEnabled(table, enabled);
        return Result.success();
    }
    
    @PostMapping("/catalog/{catalogName}/database/{databaseName}/table/{tableName}/transTableName")
    public Result<?> tableTransTableName(@PathVariable("catalogName") String catalogName,
                                         @PathVariable("databaseName") String databaseName,
                                         @PathVariable("tableName") String tableName,
                                         @RequestParam String transTableName) throws EntityNotFoundException {
        SourceTable table = select.tableCheck(new SourceTableKey(catalogName, databaseName, tableName));
        patch.tableTransTableName(table, transTableName);
        return Result.success();
    }
    
    @PostMapping("/catalog/{catalogName}/collectFrequency")
    public Result<?> catalogCollectFrequency(@PathVariable("catalogName") String catalogName,
                                             @RequestParam String collectFrequency) throws EntityNotFoundException {
        SourceCatalog catalog = select.catalogCheck(new SourceCatalogKey(catalogName));
        patch.catalogCollectFrequency(catalog, SourceCollectFrequencyType.valueOf(collectFrequency));
        return Result.success();
    }
    
    @PostMapping("/catalog/{catalogName}/database/{databaseName}/collectFrequency")
    public Result<?> databaseCollectFrequency(@PathVariable("catalogName") String catalogName,
                                              @PathVariable("databaseName") String databaseName,
                                              @RequestParam String collectFrequency) throws EntityNotFoundException {
        SourceDatabase database = select.databaseCheck(new SourceDatabaseKey(catalogName, databaseName));
        patch.databaseCollectFrequency(database, SourceCollectFrequencyType.valueOf(collectFrequency));
        return Result.success();
    }
    
    @PostMapping("/catalog/{catalogName}/database/{databaseName}/table/{tableName}/collectFrequency")
    public Result<?> tableCollectFrequency(@PathVariable("catalogName") String catalogName,
                                           @PathVariable("databaseName") String databaseName,
                                           @PathVariable("tableName") String tableName,
                                           @RequestParam String collectFrequency) throws EntityNotFoundException {
        SourceTable table = select.tableCheck(new SourceTableKey(catalogName, databaseName, tableName));
        patch.tableCollectFrequency(table, SourceCollectFrequencyType.valueOf(collectFrequency));
        return Result.success();
    }
    
    @PostMapping("/catalog/{catalogName}/database/{databaseName}/table/{tableName}/systemCode")
    public Result<?> tableSystemCode(@PathVariable("catalogName") String catalogName,
                                     @PathVariable("databaseName") String databaseName,
                                     @PathVariable("tableName") String tableName,
                                     @RequestParam String systemCode) throws EntityNotFoundException {
        SourceTable table = select.tableCheck(new SourceTableKey(catalogName, databaseName, tableName));
        patch.tableSystemCode(table, systemCode);
        return Result.success();
    }
    
    @PostMapping("/catalog/{catalogName}/collectTimePoint")
    public Result<?> catalogCollectTimePoint(@PathVariable("catalogName") String catalogName,
                                             @RequestParam Integer collectTimePoint) throws EntityNotFoundException {
        SourceCatalog catalog = select.catalogCheck(new SourceCatalogKey(catalogName));
        patch.catalogCollectTimePoint(catalog, collectTimePoint);
        return Result.success();
    }
    
    @PostMapping("/catalog/{catalogName}/database/{databaseName}/collectTimePoint")
    public Result<?> databaseCollectTimePoint(@PathVariable("catalogName") String catalogName,
                                              @PathVariable("databaseName") String databaseName,
                                              @RequestParam Integer collectTimePoint) throws EntityNotFoundException {
        SourceDatabase database = select.databaseCheck(new SourceDatabaseKey(catalogName, databaseName));
        patch.databaseCollectTimePoint(database, collectTimePoint);
        return Result.success();
    }
    
    @PostMapping("/catalog/{catalogName}/database/{databaseName}/table/{tableName}/collectTimePoint")
    public Result<?> tableCollectTimePoint(@PathVariable("catalogName") String catalogName,
                                           @PathVariable("databaseName") String databaseName,
                                           @PathVariable("tableName") String tableName,
                                           @RequestParam Integer collectTimePoint) throws EntityNotFoundException {
        SourceTable table = select.tableCheck(new SourceTableKey(catalogName, databaseName, tableName));
        patch.tableCollectTimePoint(table, collectTimePoint);
        return Result.success();
    }
    
    @PostMapping("/catalog/{catalogName}/database/{databaseName}/table/transComment/batch")
    public Result<?> tableCommentBatch(@PathVariable("catalogName") String catalogName,
                                       @PathVariable("databaseName") String databaseName,
                                       @RequestBody List<SourceTableAlterCommentVo> vos) {
        patch.tableCommentBatch(catalogName, databaseName, vos);
        return Result.success();
    }
    
    @PostMapping("/catalog/{catalogName}/database/{databaseName}/table/column/transComment/batch")
    public Result<?> columnCommentBatch(@PathVariable("catalogName") String catalogName,
                                        @PathVariable("databaseName") String databaseName,
                                        @RequestBody List<SourceColumnAlterCommentVo> vos) {
        patch.columnCommentBatch(catalogName, databaseName, vos);
        return Result.success();
    }
    
    @PostMapping("/catalog/{catalogName}/database/{databaseName}/table/enabled/batch")
    public Result<?> tableEnabledBatch(@PathVariable("catalogName") String catalogName,
                                       @PathVariable("databaseName") String databaseName,
                                       @RequestBody List<String> tableNames) {
        patch.tableEnabledBatch(catalogName, databaseName, tableNames);
        return Result.success();
    }
    
    @PostMapping("/catalog/{catalogName}/database/{databaseName}/table/{tableName}/column/{columnName}/incremented")
    public Result<?> columnIncremented(@PathVariable("catalogName") String catalogName,
                                       @PathVariable("databaseName") String databaseName,
                                       @PathVariable("tableName") String tableName,
                                       @PathVariable("columnName") String columnName,
                                       @RequestParam Boolean incremented,
                                       @RequestParam String timeType) throws EntityNotFoundException {
        SourceCatalog catalog = select.catalogCheck(new SourceCatalogKey(catalogName));
        SourceDatabase database = select.databaseCheck(new SourceDatabaseKey(catalogName, databaseName));
        SourceTable table = select.tableCheck(new SourceTableKey(catalogName, databaseName, tableName));
        SourceColumn column = select.columnCheck(new SourceColumnKey(catalogName, databaseName, tableName, columnName));
        patch.columnIncremented(catalog, database, table, column, incremented, timeType);
        return Result.success();
    }
    
    @PostMapping("/catalog/{catalogName}/database/{databaseName}/table/{tableName}/dimension/{dimensionName}/{dimensionType}/enabled")
    public Result<?> dimensions(@PathVariable("catalogName") String catalogName,
                                @PathVariable("databaseName") String databaseName,
                                @PathVariable("tableName") String tableName,
                                @PathVariable("dimensionName") String dimensionName,
                                @PathVariable("dimensionType") String dimensionType,
                                @RequestParam Boolean enabled) {
        patch.dimensions(catalogName, databaseName, tableName, dimensionName, SourceDimensionType.valueOf(dimensionType), enabled);
        return Result.success();
    }
    
    @PostMapping("/catalog/{catalogName}/database/{databaseName}/table/{tableName}/dimension/add")
    public Result<?> saveDimensions(@PathVariable("catalogName") String catalogName,
                                    @PathVariable("databaseName") String databaseName,
                                    @PathVariable("tableName") String tableName,
                                    @RequestBody List<String> columnNames) throws EntityNotFoundException {
        SourceTable table = select.tableCheck(new SourceTableKey(catalogName, databaseName, tableName));
        sourceService.saveDimensions(catalogName, databaseName, tableName, columnNames);
        return Result.success();
    }
    
    @PostMapping("/catalog/{catalogName}/database/{databaseName}/table/{tableName}/createDorisTable")
    public Result<Object> createDorisTableScript(@PathVariable("catalogName") String catalogName,
                                                 @PathVariable("databaseName") String databaseName,
                                                 @PathVariable("tableName") String tableName) throws EntityNotFoundException {
        SourceTable table = select.tableCheck(new SourceTableKey(catalogName, databaseName, tableName));
        return Result.success((Object) sourceService.createDorisTableScript(table));
    }
    
    @PostMapping("/catalog/{catalogName}/database/{databaseName}/createDorisTable")
    public Result<Object> createDorisTableScriptBatch(@PathVariable("catalogName") String catalogName,
                                                      @PathVariable("databaseName") String databaseName) throws EntityNotFoundException {
        SourceDatabase database = select.databaseCheck(new SourceDatabaseKey(catalogName, databaseName));
        return Result.success((Object) sourceService.createDorisTableScriptBatch(catalogName, databaseName));
    }
    
    @PostMapping("/catalog/{catalogName}/database/{databaseName}/table/{tableName}/createSeatunnelScript")
    public Result<Object> createSeatunnelScript(@PathVariable("catalogName") String catalogName,
                                                @PathVariable("databaseName") String databaseName,
                                                @PathVariable("tableName") String tableName) throws EntityNotFoundException {
        SourceCatalog catalog = select.catalogCheck(new SourceCatalogKey(catalogName));
        SourceDatabase database = select.databaseCheck(new SourceDatabaseKey(catalogName, databaseName));
        SourceTable table = select.tableCheck(new SourceTableKey(catalogName, databaseName, tableName));
        return Result.success((Object) sourceService.createSeatunnelScript(catalog, database, table, "APPEND_DATA"));
    }
    
    @PostMapping("/catalog/{catalogName}/database/{databaseName}/transColumns")
    public Result<Object> transColumns(@PathVariable("catalogName") String catalogName,
                                                @PathVariable("databaseName") String databaseName) throws EntityNotFoundException {
        SourceCatalog catalog = select.catalog(catalogName);
        DataSourceProvider provider = DataSourceSpiLoader.getProvider(catalog.getDatabaseType());
        SourceDatabase database = select.database(new SourceDatabaseKey(catalogName, databaseName));
        sourceTransformService.transColumns(database, provider);
        log.info("[transColumns]");
        return Result.success();
    }
}