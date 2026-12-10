package com.cryptoneedle.garden.infrastructure.vo.source;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/**
 * <p>description: DS数据源目录-关联数据库 </p>
 *
 * @author CryptoNeedle
 * @date 2026-12-09
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@Schema(description = "DS数据源目录-关联数据库")
public class SourceCatalogDsDatabaseVo {
    
    @Schema(description = "数据库名称")
    private String databaseName;
    @Schema(description = "source_database中是否存在")
    private Boolean exists;
    @Schema(description = "是否开启")
    private Boolean enabled;
}
