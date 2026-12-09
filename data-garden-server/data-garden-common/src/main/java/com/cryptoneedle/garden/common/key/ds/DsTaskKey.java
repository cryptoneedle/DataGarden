package com.cryptoneedle.garden.common.key.ds;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.*;
import lombok.experimental.Accessors;
import org.hibernate.annotations.Comment;

import java.io.Serializable;

/**
 * <p>description: DolphinScheduler-任务-主键 </p>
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
@Schema(description = "DolphinScheduler-任务-主键")
public class DsTaskKey implements Serializable {
    
    @Column(name = "project_code")
    @Comment("项目编码")
    @Schema(description = "项目编码")
    private Long projectCode;
    
    @Column(name = "workflow_code")
    @Comment("工作流编码")
    @Schema(description = "工作流编码")
    private Long workflowCode;
    
    @Column(name = "task_code")
    @Comment("任务编码")
    @Schema(description = "任务编码")
    private Long taskCode;
    
    public DsProjectKey dsProjectKey() {
        return DsProjectKey.builder().projectCode(this.projectCode).build();
    }
    
    public DsWorkflowKey dsWorkflowKey() {
        return DsWorkflowKey.builder()
                            .projectCode(this.projectCode)
                            .workflowCode(this.workflowCode)
                            .build();
    }
    
    public DsTaskKey dsTaskKey() {
        return DsTaskKey.builder()
                        .projectCode(this.projectCode)
                        .workflowCode(this.workflowCode)
                        .taskCode(this.taskCode)
                        .build();
    }
}
