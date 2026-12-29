package com.cryptoneedle.garden.infrastructure.vo.source;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.util.ArrayList;
import java.util.List;

/**
 * <p>description: DS数据源目录-转换表名对齐结果 </p>
 *
 * @author CryptoNeedle
 * @date 2026-12-10
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@Schema(description = "DS数据源目录-转换表名对齐结果")
public class SourceCatalogDsTransTableNameVo {
    
    @Schema(description = "DS关联源表数量")
    private Integer tableTotal;
    @Schema(description = "已对齐表数量")
    private Integer aligned;
    @Schema(description = "已一致表数量")
    private Integer matched;
    
    @Builder.Default
    @Schema(description = "source_table中不存在的表")
    private List<String> missingTables = new ArrayList<>();
    @Builder.Default
    @Schema(description = "同一源表对应多个Doris表而跳过的记录")
    private List<String> conflictTables = new ArrayList<>();
}
