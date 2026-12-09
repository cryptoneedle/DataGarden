package com.cryptoneedle.garden.core.ds;

import com.cryptoneedle.garden.common.enums.DolphinSchedulerVersionType;
import com.cryptoneedle.garden.common.key.ds.DsProjectKey;
import com.cryptoneedle.garden.common.key.ds.DsTaskKey;
import com.cryptoneedle.garden.common.key.ds.DsWorkflowKey;
import com.cryptoneedle.garden.core.crud.AddService;
import com.cryptoneedle.garden.core.crud.DeleteService;
import com.cryptoneedle.garden.core.crud.SaveService;
import com.cryptoneedle.garden.core.crud.SelectService;
import com.cryptoneedle.garden.core.crud.config.SelectConfigService;
import com.cryptoneedle.garden.infrastructure.ds.DolphinSchedulerMetadataRepository;
import com.cryptoneedle.garden.infrastructure.entity.ds.DsProject;
import com.cryptoneedle.garden.infrastructure.entity.ds.DsTask;
import com.cryptoneedle.garden.infrastructure.entity.ds.DsWorkflow;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * <p>description: DolphinScheduler-项目/工作流/任务同步 </p>
 *
 * @author CryptoNeedle
 * @date 2026-12-08
 */
@Slf4j
@Service
@Transactional(rollbackFor = Exception.class, transactionManager = "primaryTransactionManager")
public class DolphinSchedulerSyncService {
    
    public final AddService add;
    public final SelectService select;
    public final SaveService save;
    public final DeleteService delete;
    public final SelectConfigService selectConfigService;
    public final DolphinSchedulerMetadataRepository dolphinSchedulerMetadataRepository;
    public final SeatunnelJdbcSyncService seatunnelJdbcSyncService;
    
    public DolphinSchedulerSyncService(AddService add,
                                       SelectService select,
                                       SaveService save,
                                       DeleteService delete,
                                       SelectConfigService selectConfigService,
                                       DolphinSchedulerMetadataRepository dolphinSchedulerMetadataRepository,
                                       SeatunnelJdbcSyncService seatunnelJdbcSyncService) {
        this.add = add;
        this.select = select;
        this.save = save;
        this.delete = delete;
        this.selectConfigService = selectConfigService;
        this.dolphinSchedulerMetadataRepository = dolphinSchedulerMetadataRepository;
        this.seatunnelJdbcSyncService = seatunnelJdbcSyncService;
    }
    
    public void syncAll() {
        syncProject();
        syncWorkflow();
        syncTask();
    }
    
    public void syncProject() {
        log.info("[sync] DolphinScheduler Project 开始");
        DolphinSchedulerVersionType versionType = versionType();
        
        List<DsProject> originList = select.ds.projects();
        List<DsProject> dealList = dolphinSchedulerMetadataRepository.selectProjects(versionType);
        
        Map<DsProjectKey, DsProject> originMap = uniqueIndex(originList, DsProject::getId);
        Map<DsProjectKey, DsProject> dealMap = uniqueIndex(dealList, DsProject::getId);
        
        List<DsProject> addList = dealList.stream()
                                          .filter(deal -> !originMap.containsKey(deal.getId()))
                                          .toList();
        
        List<DsProject> saveList = originList.stream()
                                             .filter(origin -> dealMap.containsKey(origin.getId()))
                                             .peek(origin -> {
                                                 DsProject deal = dealMap.get(origin.getId());
                                                 if (deal != null) {
                                                     origin.setProjectId(deal.getProjectId())
                                                           .setProjectName(deal.getProjectName())
                                                           .setProjectDesc(deal.getProjectDesc())
                                                           .setProjectFlag(deal.getProjectFlag())
                                                           .setProjectWorkflowCount(deal.getProjectWorkflowCount())
                                                           .setWorkflowOnlineCount(deal.getWorkflowOnlineCount())
                                                           .setProjectTaskCount(deal.getProjectTaskCount())
                                                           .setProjectUserId(deal.getProjectUserId())
                                                           .setProjectUserName(deal.getProjectUserName())
                                                           .setProjectCreateTime(deal.getProjectCreateTime())
                                                           .setProjectUpdateTime(deal.getProjectUpdateTime());
                                                 }
                                             }).toList();
        
        List<DsProject> removeList = originList.stream()
                                               .filter(origin -> !dealMap.containsKey(origin.getId()))
                                               .toList();
        
        add.ds.projects(addList);
        save.ds.projects(saveList);
        delete.ds.projects(removeList);
        
        log.info("[sync] DolphinScheduler Project 完成: add={}, save={}, remove={}", addList.size(), saveList.size(), removeList.size());
    }
    
    public void syncWorkflow() {
        log.info("[sync] DolphinScheduler Workflow 开始");
        DolphinSchedulerVersionType versionType = versionType();
        
        List<DsWorkflow> originList = select.ds.workflows();
        List<DsWorkflow> dealList = dolphinSchedulerMetadataRepository.selectWorkflows(versionType);
        
        Map<DsWorkflowKey, DsWorkflow> originMap = uniqueIndex(originList, DsWorkflow::getId);
        Map<DsWorkflowKey, DsWorkflow> dealMap = uniqueIndex(dealList, DsWorkflow::getId);
        
        List<DsWorkflow> addList = dealList.stream()
                                           .filter(deal -> !originMap.containsKey(deal.getId()))
                                           .toList();
        
        List<DsWorkflow> saveList = originList.stream()
                                              .filter(origin -> dealMap.containsKey(origin.getId()))
                                              .peek(origin -> {
                                                  DsWorkflow deal = dealMap.get(origin.getId());
                                                  if (deal != null) {
                                                      origin.setWorkflowId(deal.getWorkflowId())
                                                            .setWorkflowName(deal.getWorkflowName())
                                                            .setWorkflowVersion(deal.getWorkflowVersion())
                                                            .setWorkflowDescription(deal.getWorkflowDescription())
                                                            .setProjectName(deal.getProjectName())
                                                            .setReleaseState(deal.getReleaseState())
                                                            .setWorkflowFlag(deal.getWorkflowFlag())
                                                            .setWorkflowUserId(deal.getWorkflowUserId())
                                                            .setWorkflowUserName(deal.getWorkflowUserName())
                                                            .setWorkflowModifyBy(deal.getWorkflowModifyBy())
                                                            .setExecutionType(deal.getExecutionType())
                                                            .setWorkflowTimeout(deal.getWorkflowTimeout())
                                                            .setWarningGroupId(deal.getWarningGroupId())
                                                            .setWorkflowTaskCount(deal.getWorkflowTaskCount())
                                                            .setScheduleId(deal.getScheduleId())
                                                            .setScheduleReleaseState(deal.getScheduleReleaseState())
                                                            .setCrontab(deal.getCrontab())
                                                            .setTimezoneId(deal.getTimezoneId())
                                                            .setScheduleStartTime(deal.getScheduleStartTime())
                                                            .setScheduleEndTime(deal.getScheduleEndTime())
                                                            .setMissedFirePolicy(deal.getMissedFirePolicy())
                                                            .setGlobalParams(deal.getGlobalParams())
                                                            .setLocations(deal.getLocations())
                                                            .setWorkflowCreateTime(deal.getWorkflowCreateTime())
                                                            .setWorkflowUpdateTime(deal.getWorkflowUpdateTime());
                                                  }
                                              }).toList();
        
        List<DsWorkflow> removeList = originList.stream()
                                                .filter(origin -> !dealMap.containsKey(origin.getId()))
                                                .toList();
        
        add.ds.workflows(addList);
        save.ds.workflows(saveList);
        delete.ds.workflows(removeList);
        
        log.info("[sync] DolphinScheduler Workflow 完成: add={}, save={}, remove={}", addList.size(), saveList.size(), removeList.size());
    }
    
    public void syncTask() {
        log.info("[sync] DolphinScheduler Task 开始");
        DolphinSchedulerVersionType versionType = versionType();
        
        List<DsTask> originList = select.ds.tasks();
        List<DsTask> dealList = dolphinSchedulerMetadataRepository.selectTasks(versionType);
        
        // 更新前记录旧参数，用于判断Seatunnel脚本是否变更
        Map<DsTaskKey, String> oldTaskParams = new LinkedHashMap<>();
        for (DsTask task : originList) {
            oldTaskParams.put(task.getId(), task.getTaskParams());
        }
        
        Map<DsTaskKey, DsTask> originMap = uniqueIndex(originList, DsTask::getId);
        Map<DsTaskKey, DsTask> dealMap = uniqueIndex(dealList, DsTask::getId);
        
        List<DsTask> addList = dealList.stream()
                                       .filter(deal -> !originMap.containsKey(deal.getId()))
                                       .toList();
        
        List<DsTask> saveList = originList.stream()
                                          .filter(origin -> dealMap.containsKey(origin.getId()))
                                          .peek(origin -> {
                                              DsTask deal = dealMap.get(origin.getId());
                                              if (deal != null) {
                                                  origin.setTaskId(deal.getTaskId())
                                                        .setTaskName(deal.getTaskName())
                                                        .setTaskVersion(deal.getTaskVersion())
                                                        .setTaskDescription(deal.getTaskDescription())
                                                        .setProjectName(deal.getProjectName())
                                                        .setTaskType(deal.getTaskType())
                                                        .setTaskExecuteType(deal.getTaskExecuteType())
                                                        .setTaskParams(deal.getTaskParams())
                                                        .setTaskFlag(deal.getTaskFlag())
                                                        .setIsCache(deal.getIsCache())
                                                        .setTaskPriority(deal.getTaskPriority())
                                                        .setWorkerGroup(deal.getWorkerGroup())
                                                        .setEnvironmentCode(deal.getEnvironmentCode())
                                                        .setEnvironmentName(deal.getEnvironmentName())
                                                        .setFailRetryTimes(deal.getFailRetryTimes())
                                                        .setFailRetryInterval(deal.getFailRetryInterval())
                                                        .setTimeoutFlag(deal.getTimeoutFlag())
                                                        .setTimeoutNotifyStrategy(deal.getTimeoutNotifyStrategy())
                                                        .setTaskTimeout(deal.getTaskTimeout())
                                                        .setDelayTime(deal.getDelayTime())
                                                        .setResourceIds(deal.getResourceIds())
                                                        .setTaskGroupId(deal.getTaskGroupId())
                                                        .setTaskGroupName(deal.getTaskGroupName())
                                                        .setTaskGroupPriority(deal.getTaskGroupPriority())
                                                        .setCpuQuota(deal.getCpuQuota())
                                                        .setMemoryMax(deal.getMemoryMax())
                                                        .setTaskUserId(deal.getTaskUserId())
                                                        .setTaskUserName(deal.getTaskUserName())
                                                        .setTaskModifyBy(deal.getTaskModifyBy())
                                                        .setTaskWorkflowCount(deal.getTaskWorkflowCount())
                                                        .setUpstreamTaskCount(deal.getUpstreamTaskCount())
                                                        .setDownstreamTaskCount(deal.getDownstreamTaskCount())
                                                        .setTaskCreateTime(deal.getTaskCreateTime())
                                                        .setTaskUpdateTime(deal.getTaskUpdateTime());
                                              }
                                          }).toList();
        
        List<DsTask> removeList = originList.stream()
                                            .filter(origin -> !dealMap.containsKey(origin.getId()))
                                            .toList();
        
        add.ds.tasks(addList);
        save.ds.tasks(saveList);
        delete.ds.tasks(removeList);
        
        seatunnelJdbcSyncService.sync(addList, saveList, removeList, oldTaskParams);
        
        log.info("[sync] DolphinScheduler Task 完成: add={}, save={}, remove={}", addList.size(), saveList.size(), removeList.size());
    }
    
    public boolean testConnection() {
        return dolphinSchedulerMetadataRepository.testConnection();
    }
    
    private DolphinSchedulerVersionType versionType() {
        return DolphinSchedulerVersionType.convert(selectConfigService.dolphinSchedulerVersion());
    }
    
    private <K, V> Map<K, V> uniqueIndex(List<V> list, Function<V, K> keyMapper) {
        return list.stream()
                   .collect(Collectors.toMap(keyMapper, Function.identity(), (first, second) -> second, LinkedHashMap::new));
    }
}
