package com.cryptoneedle.garden.api.task;

import com.cryptoneedle.garden.core.ds.DolphinSchedulerSyncService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.stereotype.Component;

/**
 * <p>description: DolphinScheduler 定时同步任务 </p>
 *
 * @author CryptoNeedle
 * @date 2026-12-08
 */
@Slf4j
@Component
@ConditionalOnBooleanProperty(name = "dolphin-scheduler.enabled")
public class DolphinSchedulerSyncTask {
    
    private final DolphinSchedulerSyncService dolphinSchedulerSyncService;
    
    public DolphinSchedulerSyncTask(DolphinSchedulerSyncService dolphinSchedulerSyncService) {
        this.dolphinSchedulerSyncService = dolphinSchedulerSyncService;
    }
    
    public void sync() {
        log.info("[SYNC] DolphinScheduler");
        try {
            dolphinSchedulerSyncService.syncAll();
            log.info("[SYNC] DolphinScheduler 完成");
        } catch (Exception e) {
            log.error("[SYNC] DolphinScheduler 失败", e);
        }
    }
}
