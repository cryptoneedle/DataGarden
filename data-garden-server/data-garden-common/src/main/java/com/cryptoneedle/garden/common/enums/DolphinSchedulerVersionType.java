package com.cryptoneedle.garden.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * <p>description: DolphinScheduler 版本表族 </p>
 *
 * @author CryptoNeedle
 * @date 2026-12-08
 */
@Getter
@AllArgsConstructor
public enum DolphinSchedulerVersionType {
    
    PROCESS("3.2.x", "process 表族"),
    WORKFLOW("3.3+", "workflow 表族"),
    ;
    
    private final String version;
    private final String description;
    
    /**
     * 根据版本号判断表族。
     * 3.2.x 使用 process_* 表；3.3.0-alpha 起使用 workflow_* 表。
     */
    public static DolphinSchedulerVersionType convert(String version) {
        if (version == null || version.isBlank()) {
            throw new IllegalArgumentException("未配置 DolphinScheduler 版本: dolphin_scheduler_version");
        }
        String[] parts = version.trim().split("\\.");
        if (parts.length < 2) {
            throw new IllegalArgumentException("非法的 DolphinScheduler 版本: " + version);
        }
        try {
            int major = Integer.parseInt(parts[0]);
            int minor = Integer.parseInt(parts[1]);
            if (major == 3 && minor == 2) {
                return PROCESS;
            }
            if (major > 3 || (major == 3 && minor >= 3)) {
                return WORKFLOW;
            }
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("非法的 DolphinScheduler 版本: " + version, e);
        }
        throw new IllegalArgumentException("不支持的 DolphinScheduler 版本: " + version);
    }
}
