package com.cryptoneedle.garden.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * <p>description: 数据源-目录-来源类型 </p>
 *
 * @author CryptoNeedle
 * @date 2026-12-09
 */
@Getter
@AllArgsConstructor
public enum SourceCatalogOriginType {
    
    MANUAL("手动添加"),
    SEATUNNEL("解析DS任务添加"),
    ;
    
    private final String description;
}
