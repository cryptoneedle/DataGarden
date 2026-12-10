package com.cryptoneedle.garden.infrastructure.vo.source;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/**
 * <p>description: DS数据源目录-关联表 </p>
 *
 * @author CryptoNeedle
 * @date 2026-12-09
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@Schema(description = "DS数据源目录-关联表")
public class SourceCatalogDsTableVo {
    
    @Schema(description = "DS项目编码")
    private Long projectCode;
    @Schema(description = "DS项目名称")
    private String projectName;
    @Schema(description = "DS工作流编码")
    private Long workflowCode;
    @Schema(description = "DS工作流名称")
    private String workflowName;
    @Schema(description = "DS任务编码")
    private Long taskCode;
    @Schema(description = "DS任务名称")
    private String taskName;
    
    @Schema(description = "数据库名称")
    private String databaseName;
    @Schema(description = "表名称")
    private String tableName;
    @Schema(description = "转换表名")
    private String transTableName;
    @Schema(description = "Doris表(sink)")
    private String dorisTable;
    @Schema(description = "source_table中是否存在")
    private Boolean exists;
    @Schema(description = "是否开启")
    private Boolean enabled;
}
