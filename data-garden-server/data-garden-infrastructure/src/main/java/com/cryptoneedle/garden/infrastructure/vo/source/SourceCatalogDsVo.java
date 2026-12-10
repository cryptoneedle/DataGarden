package com.cryptoneedle.garden.infrastructure.vo.source;

import com.cryptoneedle.garden.common.enums.SourceCatalogOriginType;
import com.cryptoneedle.garden.common.enums.SourceCollectFrequencyType;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.util.ArrayList;
import java.util.List;

/**
 * <p>description: DS数据源目录-扫描详情 </p>
 *
 * @author CryptoNeedle
 * @date 2026-12-09
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@Schema(description = "DS数据源目录-扫描详情")
public class SourceCatalogDsVo {
    
    @Schema(description = "目录名称")
    private String catalogName;
    @Schema(description = "来源类型")
    private SourceCatalogOriginType originType;
    @Schema(description = "是否已完成配置")
    private Boolean configured;
    @Schema(description = "是否开启")
    private Boolean enabled;
    
    @Schema(description = "主机")
    private String host;
    @Schema(description = "端口")
    private Integer port;
    @Schema(description = "数据库类型标识")
    private String databaseType;
    @Schema(description = "连接类型")
    private String connectType;
    @Schema(description = "路径")
    private String route;
    @Schema(description = "用户名")
    private String username;
    @Schema(description = "密码")
    private String password;
    
    @Schema(description = "Doris目录")
    private String dorisCatalog;
    @Schema(description = "系统编码")
    private String systemCode;
    @Schema(description = "默认采集频率")
    private SourceCollectFrequencyType collectFrequency;
    @Schema(description = "默认采集频率对应的时间点")
    private Integer collectTimePoint;
    
    @Builder.Default
    @Schema(description = "DS关联数据库")
    private List<SourceCatalogDsDatabaseVo> databases = new ArrayList<>();
    @Builder.Default
    @Schema(description = "DS关联表")
    private List<SourceCatalogDsTableVo> tables = new ArrayList<>();
}
