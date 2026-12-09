package com.cryptoneedle.garden.infrastructure.entity.ds;

import com.bubbles.engine.data.core.entity.BaseEntity;
import com.cryptoneedle.garden.common.key.ds.DsProjectKey;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.Accessors;
import org.hibernate.annotations.Comment;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/**
 * <p>description: DolphinScheduler-项目-实体 </p>
 *
 * @author CryptoNeedle
 * @date 2026-12-08
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Accessors(chain = true)
@ToString
@Entity
@EntityListeners(AuditingEntityListener.class)
@Table(name = "ds_project")
@Comment("DolphinScheduler-项目")
public class DsProject extends BaseEntity {
    
    @EmbeddedId
    @JsonUnwrapped
    private DsProjectKey id;
    
    @Column(name = "project_id")
    @Comment("DS项目ID")
    private Long projectId;
    @Column(name = "project_name")
    @Comment("项目名称")
    private String projectName;
    @Column(name = "project_desc", columnDefinition = "TEXT")
    @Comment("项目描述")
    private String projectDesc;
    @Column(name = "project_flag")
    @Comment("可用标记: 0不可用, 1可用")
    private Integer projectFlag;
    
    @Column(name = "project_workflow_count")
    @Comment("工作流数量")
    private Long projectWorkflowCount;
    @Column(name = "workflow_online_count")
    @Comment("上线工作流数量")
    private Long workflowOnlineCount;
    @Column(name = "project_task_count")
    @Comment("任务数量")
    private Long projectTaskCount;
    
    @Column(name = "project_user_id")
    @Comment("创建人ID")
    private Long projectUserId;
    @Column(name = "project_user_name")
    @Comment("创建人名称")
    private String projectUserName;
    
    @Column(name = "project_create_time")
    @Comment("创建时间")
    private LocalDateTime projectCreateTime;
    @Column(name = "project_update_time")
    @Comment("更新时间")
    private LocalDateTime projectUpdateTime;
}
