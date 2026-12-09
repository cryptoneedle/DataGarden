package com.cryptoneedle.garden.infrastructure.entity.ds;

import com.bubbles.engine.data.core.entity.BaseEntity;
import com.cryptoneedle.garden.common.key.ds.DsTaskKey;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.Accessors;
import org.hibernate.annotations.Comment;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/**
 * <p>description: DolphinScheduler-任务-实体 </p>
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
@Table(name = "ds_task")
@Comment("DolphinScheduler-任务")
public class DsTask extends BaseEntity {
    
    @EmbeddedId
    @JsonUnwrapped
    private DsTaskKey id;
    
    @Column(name = "task_id")
    @Comment("DS任务ID")
    private Long taskId;
    @Column(name = "task_name")
    @Comment("任务名称")
    private String taskName;
    @Column(name = "task_version")
    @Comment("当前版本")
    private Integer taskVersion;
    @Column(name = "task_description", columnDefinition = "TEXT")
    @Comment("任务描述")
    private String taskDescription;
    
    @Column(name = "project_code")
    @Comment("所属项目编码")
    private Long projectCode;
    @Column(name = "project_name")
    @Comment("所属项目名称")
    private String projectName;
    
    @Column(name = "task_type")
    @Comment("任务类型")
    private String taskType;
    @Column(name = "task_execute_type")
    @Comment("执行类型: 0批次, 1流式")
    private Integer taskExecuteType;
    @Column(name = "task_params", columnDefinition = "TEXT")
    @Comment("任务参数")
    private String taskParams;
    
    @Column(name = "task_flag")
    @Comment("可用标记: 0不可用, 1可用")
    private Integer taskFlag;
    @Column(name = "is_cache")
    @Comment("缓存标记(3.2.x)")
    private Integer isCache;
    
    @Column(name = "task_priority")
    @Comment("任务优先级: 0最高, 4最低")
    private Integer taskPriority;
    @Column(name = "worker_group")
    @Comment("Worker分组")
    private String workerGroup;
    
    @Column(name = "environment_code")
    @Comment("环境编码")
    private Long environmentCode;
    @Column(name = "environment_name")
    @Comment("环境名称")
    private String environmentName;
    
    @Column(name = "fail_retry_times")
    @Comment("失败重试次数")
    private Integer failRetryTimes;
    @Column(name = "fail_retry_interval")
    @Comment("失败重试间隔(分钟)")
    private Integer failRetryInterval;
    
    @Column(name = "timeout_flag")
    @Comment("超时标记: 0关闭, 1开启")
    private Integer timeoutFlag;
    @Column(name = "timeout_notify_strategy")
    @Comment("超时通知策略")
    private Integer timeoutNotifyStrategy;
    @Column(name = "task_timeout")
    @Comment("超时时间(分钟)")
    private Integer taskTimeout;
    @Column(name = "delay_time")
    @Comment("延迟执行时间(分钟)")
    private Integer delayTime;
    
    @Column(name = "resource_ids", columnDefinition = "TEXT")
    @Comment("资源ID(逗号分隔)")
    private String resourceIds;
    
    @Column(name = "task_group_id")
    @Comment("任务组ID")
    private Long taskGroupId;
    @Column(name = "task_group_name")
    @Comment("任务组名称")
    private String taskGroupName;
    @Column(name = "task_group_priority")
    @Comment("任务组优先级")
    private Integer taskGroupPriority;
    
    @Column(name = "cpu_quota")
    @Comment("CPU配额(%)")
    private Integer cpuQuota;
    @Column(name = "memory_max")
    @Comment("最大内存(MB)")
    private Long memoryMax;
    
    @Column(name = "task_user_id")
    @Comment("创建人ID")
    private Long taskUserId;
    @Column(name = "task_user_name")
    @Comment("创建人名称")
    private String taskUserName;
    @Column(name = "task_modify_by")
    @Comment("最后修改人")
    private String taskModifyBy;
    
    @Column(name = "task_workflow_count")
    @Comment("被工作流引用数量")
    private Long taskWorkflowCount;
    @Column(name = "upstream_task_count")
    @Comment("直接上游任务数量")
    private Long upstreamTaskCount;
    @Column(name = "downstream_task_count")
    @Comment("直接下游任务数量")
    private Long downstreamTaskCount;
    
    @Column(name = "task_create_time")
    @Comment("创建时间")
    private LocalDateTime taskCreateTime;
    @Column(name = "task_update_time")
    @Comment("更新时间")
    private LocalDateTime taskUpdateTime;
}
