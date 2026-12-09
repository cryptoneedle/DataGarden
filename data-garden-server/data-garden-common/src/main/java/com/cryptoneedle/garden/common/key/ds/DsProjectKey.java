package com.cryptoneedle.garden.common.key.ds;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.*;
import lombok.experimental.Accessors;
import org.hibernate.annotations.Comment;

import java.io.Serializable;

/**
 * <p>description: DolphinScheduler-项目-主键 </p>
 *
 * @author CryptoNeedle
 * @date 2026-12-08
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Accessors(chain = true)
@EqualsAndHashCode
@Embeddable
@Schema(description = "DolphinScheduler-项目-主键")
public class DsProjectKey implements Serializable {
    
    @Column(name = "project_code")
    @Comment("项目编码")
    @Schema(description = "项目编码")
    private Long projectCode;
}
