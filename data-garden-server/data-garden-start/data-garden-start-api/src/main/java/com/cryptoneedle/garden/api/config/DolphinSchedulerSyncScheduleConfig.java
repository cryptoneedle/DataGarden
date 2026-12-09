package com.cryptoneedle.garden.api.config;

import com.cryptoneedle.garden.api.task.DolphinSchedulerSyncTask;
import com.cryptoneedle.garden.core.crud.config.SelectConfigService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import org.springframework.scheduling.support.CronTrigger;

/**
 * <p>description: DolphinScheduler 定时同步配置 </p>
 * <p>
 * Cron 从 config_property 的 dolphin_scheduler_sync_cron 读取，未配置时默认每天 02:00。
 *
 * @author CryptoNeedle
 * @date 2026-12-08
 */
@Slf4j
@Configuration
@ConditionalOnBooleanProperty(name = "dolphin-scheduler.enabled")
public class DolphinSchedulerSyncScheduleConfig implements SchedulingConfigurer {
    
    private static final String DEFAULT_SYNC_CRON = "0 0 2 * * *";
    
    private final SelectConfigService selectConfigService;
    private final DolphinSchedulerSyncTask dolphinSchedulerSyncTask;
    
    public DolphinSchedulerSyncScheduleConfig(SelectConfigService selectConfigService,
                                              DolphinSchedulerSyncTask dolphinSchedulerSyncTask) {
        this.selectConfigService = selectConfigService;
        this.dolphinSchedulerSyncTask = dolphinSchedulerSyncTask;
    }
    
    @Override
    public void configureTasks(ScheduledTaskRegistrar taskRegistrar) {
        String cron = StringUtils.defaultIfBlank(selectConfigService.dolphinSchedulerSyncCron(), DEFAULT_SYNC_CRON);
        try {
            taskRegistrar.addTriggerTask(dolphinSchedulerSyncTask::sync, new CronTrigger(cron));
            log.info("DolphinScheduler 定时同步已启用: cron={}", cron);
        } catch (IllegalArgumentException e) {
            log.error("DolphinScheduler 定时同步 Cron 非法: cron={}", cron, e);
        }
    }
}
