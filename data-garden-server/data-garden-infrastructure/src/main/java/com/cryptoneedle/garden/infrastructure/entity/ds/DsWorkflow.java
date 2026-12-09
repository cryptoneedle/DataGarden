package com.cryptoneedle.garden.infrastructure.entity.ds;

import com.bubbles.engine.data.core.entity.BaseEntity;
import com.cryptoneedle.garden.common.key.ds.DsWorkflowKey;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.Accessors;
import org.hibernate.annotations.Comment;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/**
 * <p>description: DolphinScheduler-工作流-实体 </p>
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
@Table(name = "ds_workflow")
@Comment("DolphinScheduler-工作流")
public class DsWorkflow extends BaseEntity {
    
    @EmbeddedId
    @JsonUnwrapped
    private DsWorkflowKey id;
    
    @Column(name = "workflow_id")
    @Comment("DS工作流ID")
    private Long workflowId;
    @Column(name = "workflow_name")
    @Comment("工作流名称")
    private String workflowName;
    @Column(name = "workflow_version")
    @Comment("当前版本")
    private Integer workflowVersion;
    @Column(name = "workflow_description", columnDefinition = "TEXT")
    @Comment("工作流描述")
    private String workflowDescription;
    
    @Column(name = "project_code")
    @Comment("所属项目编码")
    private Long projectCode;
    @Column(name = "project_name")
    @Comment("所属项目名称")
    private String projectName;
    
    @Column(name = "release_state")
    @Comment("上线状态: 0下线, 1上线")
    private Integer releaseState;
    @Column(name = "workflow_flag")
    @Comment("可用标记: 0不可用, 1可用")
    private Integer workflowFlag;
    
    @Column(name = "workflow_user_id")
    @Comment("创建人ID")
    private Long workflowUserId;
    @Column(name = "workflow_user_name")
    @Comment("创建人名称")
    private String workflowUserName;
    @Column(name = "workflow_modify_by")
    @Comment("最后修改人")
    private String workflowModifyBy;
    
    @Column(name = "execution_type")
    @Comment("执行类型: 0并行, 1串行等待, 2串行丢弃, 3串行优先")
    private Integer executionType;
    @Column(name = "workflow_timeout")
    @Comment("超时时间(分钟)")
    private Integer workflowTimeout;
    @Column(name = "warning_group_id")
    @Comment("告警组ID")
    private Long warningGroupId;
    @Column(name = "workflow_task_count")
    @Comment("任务数量")
    private Long workflowTaskCount;
    
    @Column(name = "schedule_id")
    @Comment("调度ID")
    private Long scheduleId;
    @Column(name = "schedule_release_state")
    @Comment("调度上线状态: 0下线, 1上线")
    private Integer scheduleReleaseState;
    @Column(name = "crontab")
    @Comment("调度Cron")
    private String crontab;
    @Column(name = "timezone_id")
    @Comment("调度时区")
    private String timezoneId;
    @Column(name = "schedule_start_time")
    @Comment("调度开始时间")
    private LocalDateTime scheduleStartTime;
    @Column(name = "schedule_end_time")
    @Comment("调度结束时间")
    private LocalDateTime scheduleEndTime;
    @Column(name = "missed_fire_policy")
    @Comment("错过触发策略")
    private Integer missedFirePolicy;
    
    @Column(name = "global_params", columnDefinition = "TEXT")
    @Comment("全局参数")
    private String globalParams;
    @Column(name = "locations", columnDefinition = "TEXT")
    @Comment("画布坐标")
    private String locations;
    
    @Column(name = "workflow_create_time")
    @Comment("创建时间")
    private LocalDateTime workflowCreateTime;
    @Column(name = "workflow_update_time")
    @Comment("更新时间")
    private LocalDateTime workflowUpdateTime;
}
