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
 * <p>description: DS数据源目录-开启结果 </p>
 *
 * @author CryptoNeedle
 * @date 2026-12-09
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@Schema(description = "DS数据源目录-开启结果")
public class SourceCatalogDsEnableVo {
    
    @Schema(description = "DS关联数据库数量")
    private Integer databaseTotal;
    @Schema(description = "已开启数据库数量")
    private Integer databaseEnabled;
    @Schema(description = "DS关联表数量")
    private Integer tableTotal;
    @Schema(description = "已开启表数量")
    private Integer tableEnabled;
    
    @Builder.Default
    @Schema(description = "source_database中不存在的数据库")
    private List<String> missingDatabases = new ArrayList<>();
    @Builder.Default
    @Schema(description = "source_table中不存在的表")
    private List<String> missingTables = new ArrayList<>();
}
