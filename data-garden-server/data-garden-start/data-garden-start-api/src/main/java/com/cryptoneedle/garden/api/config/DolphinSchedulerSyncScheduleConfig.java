package com.cryptoneedle.garden.api.config;

import com.cryptoneedle.garden.api.task.DolphinSchedulerSyncTask;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import org.springframework.scheduling.support.CronTrigger;

/**
 * <p>description: DolphinScheduler 定时同步配置 </p>
 * <p>
 * 固定每小时整点同步一次。
 *
 * @author CryptoNeedle
 * @date 2026-12-08
 */
@Slf4j
@Configuration
@ConditionalOnBooleanProperty(name = "dolphin-scheduler.enabled")
public class DolphinSchedulerSyncScheduleConfig implements SchedulingConfigurer {
    
    private static final String SYNC_CRON = "0 0 * * * *";
    
    private final DolphinSchedulerSyncTask dolphinSchedulerSyncTask;
    
    public DolphinSchedulerSyncScheduleConfig(DolphinSchedulerSyncTask dolphinSchedulerSyncTask) {
        this.dolphinSchedulerSyncTask = dolphinSchedulerSyncTask;
    }
    
    @Override
    public void configureTasks(ScheduledTaskRegistrar taskRegistrar) {
        taskRegistrar.addTriggerTask(dolphinSchedulerSyncTask::sync, new CronTrigger(SYNC_CRON));
        log.info("DolphinScheduler 定时同步已启用: cron={}", SYNC_CRON);
    }
}
