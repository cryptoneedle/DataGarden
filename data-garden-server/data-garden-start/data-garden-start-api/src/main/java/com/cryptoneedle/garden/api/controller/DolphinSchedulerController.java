package com.cryptoneedle.garden.api.controller;

import com.bubbles.engine.common.core.result.Result;
import com.cryptoneedle.garden.common.enums.SourceCollectFrequencyType;
import com.cryptoneedle.garden.common.exception.EntityNotFoundException;
import com.cryptoneedle.garden.common.key.source.SourceCatalogKey;
import com.cryptoneedle.garden.common.key.source.SourceDatabaseKey;
import com.cryptoneedle.garden.common.key.source.SourceTableKey;
import com.cryptoneedle.garden.core.crud.ds.SelectDsService;
import com.cryptoneedle.garden.core.crud.source.*;
import com.cryptoneedle.garden.core.ds.DolphinSchedulerService;
import com.cryptoneedle.garden.core.ds.DolphinSchedulerSyncService;
import com.cryptoneedle.garden.infrastructure.entity.ds.DsProject;
import com.cryptoneedle.garden.infrastructure.entity.ds.DsTask;
import com.cryptoneedle.garden.infrastructure.entity.ds.DsWorkflow;
import com.cryptoneedle.garden.infrastructure.entity.source.SourceCatalog;
import com.cryptoneedle.garden.infrastructure.entity.source.SourceDatabase;
import com.cryptoneedle.garden.infrastructure.entity.source.SourceTable;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * <p>description:  </p>
 *
 * @author CryptoNeedle
 * @date 2026-01-27
 */
@RestController
@RequestMapping("/dolphin-scheduler")
public class DolphinSchedulerController {
    
    public final AddSourceService add;
    public final SelectSourceService select;
    public final SaveSourceService save;
    public final DeleteSourceService delete;
    public final PatchSourceService patch;
    private final DolphinSchedulerService dolphinSchedulerService;
    private final DolphinSchedulerSyncService dolphinSchedulerSyncService;
    private final SelectDsService selectDs;
    
    public DolphinSchedulerController(AddSourceService add,
                                      SelectSourceService select,
                                      SaveSourceService save,
                                      DeleteSourceService delete,
                                      PatchSourceService patch,
                                      DolphinSchedulerService dolphinSchedulerService,
                                      DolphinSchedulerSyncService dolphinSchedulerSyncService,
                                      SelectDsService selectDs) {
        this.add = add;
        this.select = select;
        this.save = save;
        this.delete = delete;
        this.patch = patch;
        this.dolphinSchedulerService = dolphinSchedulerService;
        this.dolphinSchedulerSyncService = dolphinSchedulerSyncService;
        this.selectDs = selectDs;
    }
    
    @PostMapping("/source/catalog/{catalogName}/database/{databaseName}/generateSeatunnelTask")
    public Result<?> generateSeatunnelTaskBatch(@PathVariable("catalogName") String catalogName,
                                                @PathVariable("databaseName") String databaseName) throws EntityNotFoundException {
        SourceCatalog catalog = select.catalogCheck(new SourceCatalogKey(catalogName));
        SourceDatabase database = select.databaseCheck(new SourceDatabaseKey(catalogName, databaseName));
        dolphinSchedulerService.dealFullTask(catalog, database);
        dolphinSchedulerService.dealIncrementTask(catalog, database);
        return Result.success();
    }
    
    @PostMapping("/source/catalog/{catalogName}/database/{databaseName}/table/{tableName}/generateSeatunnelTask")
    public Result<Object> generateSeatunnelTask(@PathVariable("catalogName") String catalogName,
                                                @PathVariable("databaseName") String databaseName,
                                                @PathVariable("tableName") String tableName) throws EntityNotFoundException {
        SourceCatalog catalog = select.catalogCheck(new SourceCatalogKey(catalogName));
        SourceDatabase database = select.databaseCheck(new SourceDatabaseKey(catalogName, databaseName));
        SourceTable table = select.tableCheck(new SourceTableKey(catalogName, databaseName, tableName));
        dolphinSchedulerService.dealFullTask(catalog, database, table);
        
        SourceCollectFrequencyType collectFrequency = table.getCollectFrequency();
        Integer collectTimePoint = table.getCollectTimePoint();
        Integer collectGroupNum = table.getCollectGroupNum();
        // 查询出同一组的表
        List<SourceTable> tables = select.tablesByCollect(table.getId().getCatalogName(), table.getId().getDatabaseName(), collectFrequency, collectTimePoint, collectGroupNum);
        dolphinSchedulerService.dealIncrementTask(catalog, database, collectFrequency, collectTimePoint, collectGroupNum, tables);
        return Result.success();
    }
    
    @PostMapping("/db/test")
    public Result<Boolean> testDatabase() {
        return Result.success(dolphinSchedulerSyncService.testConnection());
    }
    
    @PostMapping("/sync")
    public Result<?> sync() {
        dolphinSchedulerSyncService.syncAll();
        return Result.success();
    }
    
    @PostMapping("/project/sync")
    public Result<?> syncProject() {
        dolphinSchedulerSyncService.syncProject();
        return Result.success();
    }
    
    @PostMapping("/workflow/sync")
    public Result<?> syncWorkflow() {
        dolphinSchedulerSyncService.syncWorkflow();
        return Result.success();
    }
    
    @PostMapping("/task/sync")
    public Result<?> syncTask() {
        dolphinSchedulerSyncService.syncTask();
        return Result.success();
    }
    
    @PostMapping("/project/list")
    public Result<List<DsProject>> projects() {
        return Result.success(selectDs.projects());
    }
    
    @PostMapping("/workflow/list")
    public Result<List<DsWorkflow>> workflows(@RequestParam(value = "projectCode", required = false) Long projectCode) {
        return Result.success(projectCode == null ? selectDs.workflows() : selectDs.workflows(projectCode));
    }
    
    @PostMapping("/task/list")
    public Result<List<DsTask>> tasks(@RequestParam(value = "projectCode", required = false) Long projectCode,
                                      @RequestParam(value = "workflowCode", required = false) Long workflowCode) {
        if (projectCode != null && workflowCode != null) {
            return Result.success(selectDs.tasks(projectCode, workflowCode));
        }
        return Result.success(projectCode == null ? selectDs.tasks() : selectDs.tasks(projectCode));
    }
}