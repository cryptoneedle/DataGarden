package com.cryptoneedle.garden.infrastructure.ds;

import com.cryptoneedle.garden.common.enums.DolphinSchedulerVersionType;
import com.cryptoneedle.garden.common.key.ds.DsProjectKey;
import com.cryptoneedle.garden.common.key.ds.DsTaskKey;
import com.cryptoneedle.garden.common.key.ds.DsWorkflowKey;
import com.cryptoneedle.garden.infrastructure.entity.ds.DsProject;
import com.cryptoneedle.garden.infrastructure.entity.ds.DsTask;
import com.cryptoneedle.garden.infrastructure.entity.ds.DsWorkflow;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>description: DolphinScheduler-元数据查询 </p>
 * <p>
 * 3.2.x 使用 process 表族，3.3.0-alpha 起使用 workflow 表族。
 * 字段别名统一使用业务前缀，主键统一为 code。
 *
 * @author CryptoNeedle
 * @date 2026-12-08
 */
@Slf4j
@Service
public class DolphinSchedulerMetadataRepository {
    
    @Autowired(required = false)
    @Qualifier("dolphinSchedulerJdbcTemplate")
    private JdbcTemplate dolphinSchedulerJdbcTemplate;
    
    private static final String PROJECT_SQL_PROCESS = """
            SELECT
                p.code                        AS project_code,
                p.id                          AS project_id,
                p.name                        AS project_name,
                p.description                 AS project_desc,
                p.flag                        AS project_flag,
                COALESCE(w.workflow_count, 0) AS project_workflow_count,
                COALESCE(ow.workflow_count, 0) AS workflow_online_count,
                COALESCE(t.task_count, 0)     AS project_task_count,
                p.user_id                     AS project_user_id,
                u.user_name                   AS project_user_name,
                p.create_time                 AS project_create_time,
                p.update_time                 AS project_update_time
            FROM t_ds_project p
            LEFT JOIN t_ds_user u ON u.id = p.user_id
            LEFT JOIN (
                SELECT project_code, COUNT(*) AS workflow_count
                FROM t_ds_process_definition
                GROUP BY project_code
            ) w ON w.project_code = p.code
            LEFT JOIN (
                SELECT project_code, COUNT(*) AS workflow_count
                FROM t_ds_process_definition
                WHERE release_state = 1
                GROUP BY project_code
            ) ow ON ow.project_code = p.code
            LEFT JOIN (
                SELECT project_code, COUNT(*) AS task_count
                FROM t_ds_task_definition
                GROUP BY project_code
            ) t ON t.project_code = p.code
            ORDER BY p.id
            """;
    
    private static final String PROJECT_SQL_WORKFLOW = """
            SELECT
                p.code                        AS project_code,
                p.id                          AS project_id,
                p.name                        AS project_name,
                p.description                 AS project_desc,
                p.flag                        AS project_flag,
                COALESCE(w.workflow_count, 0) AS project_workflow_count,
                COALESCE(ow.workflow_count, 0) AS workflow_online_count,
                COALESCE(t.task_count, 0)     AS project_task_count,
                p.user_id                     AS project_user_id,
                u.user_name                   AS project_user_name,
                p.create_time                 AS project_create_time,
                p.update_time                 AS project_update_time
            FROM t_ds_project p
            LEFT JOIN t_ds_user u ON u.id = p.user_id
            LEFT JOIN (
                SELECT project_code, COUNT(*) AS workflow_count
                FROM t_ds_workflow_definition
                GROUP BY project_code
            ) w ON w.project_code = p.code
            LEFT JOIN (
                SELECT project_code, COUNT(*) AS workflow_count
                FROM t_ds_workflow_definition
                WHERE release_state = 1
                GROUP BY project_code
            ) ow ON ow.project_code = p.code
            LEFT JOIN (
                SELECT project_code, COUNT(*) AS task_count
                FROM t_ds_task_definition
                GROUP BY project_code
            ) t ON t.project_code = p.code
            ORDER BY p.id
            """;
    
    private static final String WORKFLOW_SQL_PROCESS = """
            SELECT
                d.code                        AS workflow_code,
                d.id                          AS workflow_id,
                d.name                        AS workflow_name,
                d.version                     AS workflow_version,
                d.description                 AS workflow_description,
                d.project_code                AS project_code,
                p.name                        AS project_name,
                d.release_state               AS release_state,
                d.flag                        AS workflow_flag,
                d.user_id                     AS workflow_user_id,
                u.user_name                   AS workflow_user_name,
                (SELECT lu.user_name
                   FROM t_ds_process_definition_log l
                   LEFT JOIN t_ds_user lu ON lu.id = l.operator
                  WHERE l.code = d.code
                    AND l.version = d.version
                  ORDER BY l.id DESC
                  LIMIT 1)                    AS workflow_modify_by,
                d.execution_type              AS execution_type,
                d.timeout                     AS workflow_timeout,
                d.warning_group_id            AS warning_group_id,
                (SELECT COUNT(DISTINCT r.post_task_code)
                   FROM t_ds_process_task_relation r
                  WHERE r.process_definition_code = d.code
                    AND r.process_definition_version = d.version
                    AND r.post_task_code <> 0) AS workflow_task_count,
                sch.id                        AS schedule_id,
                sch.release_state             AS schedule_release_state,
                sch.crontab                   AS crontab,
                sch.timezone_id               AS timezone_id,
                sch.start_time                AS schedule_start_time,
                sch.end_time                  AS schedule_end_time,
                NULL                          AS missed_fire_policy,
                d.global_params               AS global_params,
                d.locations                   AS locations,
                d.create_time                 AS workflow_create_time,
                d.update_time                 AS workflow_update_time
            FROM t_ds_process_definition d
            LEFT JOIN t_ds_project p ON p.code = d.project_code
            LEFT JOIN t_ds_user u ON u.id = d.user_id
            LEFT JOIN (
                SELECT process_definition_code, MAX(id) AS schedule_id
                FROM t_ds_schedules
                GROUP BY process_definition_code
            ) sm ON sm.process_definition_code = d.code
            LEFT JOIN t_ds_schedules sch ON sch.id = sm.schedule_id
            ORDER BY d.id
            """;
    
    private static final String WORKFLOW_SQL_WORKFLOW = """
            SELECT
                d.code                        AS workflow_code,
                d.id                          AS workflow_id,
                d.name                        AS workflow_name,
                d.version                     AS workflow_version,
                d.description                 AS workflow_description,
                d.project_code                AS project_code,
                p.name                        AS project_name,
                d.release_state               AS release_state,
                d.flag                        AS workflow_flag,
                d.user_id                     AS workflow_user_id,
                u.user_name                   AS workflow_user_name,
                (SELECT lu.user_name
                   FROM t_ds_workflow_definition_log l
                   LEFT JOIN t_ds_user lu ON lu.id = l.operator
                  WHERE l.code = d.code
                    AND l.version = d.version
                  ORDER BY l.id DESC
                  LIMIT 1)                    AS workflow_modify_by,
                d.execution_type              AS execution_type,
                d.timeout                     AS workflow_timeout,
                d.warning_group_id            AS warning_group_id,
                (SELECT COUNT(DISTINCT r.post_task_code)
                   FROM t_ds_workflow_task_relation r
                  WHERE r.workflow_definition_code = d.code
                    AND r.workflow_definition_version = d.version
                    AND r.post_task_code <> 0) AS workflow_task_count,
                sch.id                        AS schedule_id,
                sch.release_state             AS schedule_release_state,
                sch.crontab                   AS crontab,
                sch.timezone_id               AS timezone_id,
                sch.start_time                AS schedule_start_time,
                sch.end_time                  AS schedule_end_time,
                NULL                          AS missed_fire_policy,
                d.global_params               AS global_params,
                d.locations                   AS locations,
                d.create_time                 AS workflow_create_time,
                d.update_time                 AS workflow_update_time
            FROM t_ds_workflow_definition d
            LEFT JOIN t_ds_project p ON p.code = d.project_code
            LEFT JOIN t_ds_user u ON u.id = d.user_id
            LEFT JOIN (
                SELECT workflow_definition_code, MAX(id) AS schedule_id
                FROM t_ds_schedules
                GROUP BY workflow_definition_code
            ) sm ON sm.workflow_definition_code = d.code
            LEFT JOIN t_ds_schedules sch ON sch.id = sm.schedule_id
            ORDER BY d.id
            """;
    
    private static final String TASK_SQL_PROCESS = """
            SELECT
                t.code                        AS task_code,
                rel.workflow_code             AS workflow_code,
                t.id                          AS task_id,
                t.name                        AS task_name,
                t.version                     AS task_version,
                t.description                 AS task_description,
                t.project_code                AS project_code,
                p.name                        AS project_name,
                t.task_type                   AS task_type,
                t.task_execute_type           AS task_execute_type,
                t.task_params                 AS task_params,
                t.flag                        AS task_flag,
                t.is_cache                    AS is_cache,
                t.task_priority               AS task_priority,
                t.worker_group                AS worker_group,
                t.environment_code            AS environment_code,
                e.name                        AS environment_name,
                t.fail_retry_times            AS fail_retry_times,
                t.fail_retry_interval         AS fail_retry_interval,
                t.timeout_flag                AS timeout_flag,
                t.timeout_notify_strategy     AS timeout_notify_strategy,
                t.timeout                     AS task_timeout,
                t.delay_time                  AS delay_time,
                t.resource_ids                AS resource_ids,
                t.task_group_id               AS task_group_id,
                g.name                        AS task_group_name,
                t.task_group_priority         AS task_group_priority,
                t.cpu_quota                   AS cpu_quota,
                t.memory_max                  AS memory_max,
                t.user_id                     AS task_user_id,
                u.user_name                   AS task_user_name,
                (SELECT lu.user_name
                   FROM t_ds_task_definition_log l
                   LEFT JOIN t_ds_user lu ON lu.id = l.operator
                  WHERE l.code = t.code
                    AND l.version = t.version
                  ORDER BY l.id DESC
                  LIMIT 1)                    AS task_modify_by,
                (SELECT COUNT(DISTINCT r.process_definition_code)
                   FROM t_ds_process_task_relation r
                  WHERE (r.post_task_code = t.code AND r.post_task_version = t.version)
                     OR (r.pre_task_code = t.code AND r.pre_task_version = t.version)) AS task_workflow_count,
                (SELECT COUNT(DISTINCT r.pre_task_code)
                   FROM t_ds_process_task_relation r
                  WHERE r.post_task_code = t.code
                    AND r.post_task_version = t.version
                    AND r.pre_task_code <> 0) AS upstream_task_count,
                (SELECT COUNT(DISTINCT r.post_task_code)
                   FROM t_ds_process_task_relation r
                  WHERE r.pre_task_code = t.code
                    AND r.pre_task_version = t.version
                    AND r.post_task_code <> 0) AS downstream_task_count,
                t.create_time                 AS task_create_time,
                t.update_time                 AS task_update_time
            FROM t_ds_task_definition t
            JOIN (
                SELECT DISTINCT r.process_definition_code AS workflow_code,
                                r.pre_task_code AS task_code
                  FROM t_ds_process_task_relation r
                  JOIN t_ds_process_definition d
                    ON d.code = r.process_definition_code
                   AND d.version = r.process_definition_version
                 WHERE r.pre_task_code <> 0
                UNION
                SELECT DISTINCT r.process_definition_code,
                                r.post_task_code
                  FROM t_ds_process_task_relation r
                  JOIN t_ds_process_definition d
                    ON d.code = r.process_definition_code
                   AND d.version = r.process_definition_version
                 WHERE r.post_task_code <> 0
            ) rel ON rel.task_code = t.code
            LEFT JOIN t_ds_project p ON p.code = t.project_code
            LEFT JOIN t_ds_user u ON u.id = t.user_id
            LEFT JOIN t_ds_environment e ON e.code = t.environment_code
            LEFT JOIN t_ds_task_group g ON g.id = t.task_group_id
            ORDER BY t.project_code, rel.workflow_code, t.id
            """;
    
    private static final String TASK_SQL_WORKFLOW = """
            SELECT
                t.code                        AS task_code,
                rel.workflow_code             AS workflow_code,
                t.id                          AS task_id,
                t.name                        AS task_name,
                t.version                     AS task_version,
                t.description                 AS task_description,
                t.project_code                AS project_code,
                p.name                        AS project_name,
                t.task_type                   AS task_type,
                t.task_execute_type           AS task_execute_type,
                t.task_params                 AS task_params,
                t.flag                        AS task_flag,
                NULL                          AS is_cache,
                t.task_priority               AS task_priority,
                t.worker_group                AS worker_group,
                t.environment_code            AS environment_code,
                e.name                        AS environment_name,
                t.fail_retry_times            AS fail_retry_times,
                t.fail_retry_interval         AS fail_retry_interval,
                t.timeout_flag                AS timeout_flag,
                t.timeout_notify_strategy     AS timeout_notify_strategy,
                t.timeout                     AS task_timeout,
                t.delay_time                  AS delay_time,
                t.resource_ids                AS resource_ids,
                t.task_group_id               AS task_group_id,
                g.name                        AS task_group_name,
                t.task_group_priority         AS task_group_priority,
                t.cpu_quota                   AS cpu_quota,
                t.memory_max                  AS memory_max,
                t.user_id                     AS task_user_id,
                u.user_name                   AS task_user_name,
                (SELECT lu.user_name
                   FROM t_ds_task_definition_log l
                   LEFT JOIN t_ds_user lu ON lu.id = l.operator
                  WHERE l.code = t.code
                    AND l.version = t.version
                  ORDER BY l.id DESC
                  LIMIT 1)                    AS task_modify_by,
                (SELECT COUNT(DISTINCT r.workflow_definition_code)
                   FROM t_ds_workflow_task_relation r
                  WHERE (r.post_task_code = t.code AND r.post_task_version = t.version)
                     OR (r.pre_task_code = t.code AND r.pre_task_version = t.version)) AS task_workflow_count,
                (SELECT COUNT(DISTINCT r.pre_task_code)
                   FROM t_ds_workflow_task_relation r
                  WHERE r.post_task_code = t.code
                    AND r.post_task_version = t.version
                    AND r.pre_task_code <> 0) AS upstream_task_count,
                (SELECT COUNT(DISTINCT r.post_task_code)
                   FROM t_ds_workflow_task_relation r
                  WHERE r.pre_task_code = t.code
                    AND r.pre_task_version = t.version
                    AND r.post_task_code <> 0) AS downstream_task_count,
                t.create_time                 AS task_create_time,
                t.update_time                 AS task_update_time
            FROM t_ds_task_definition t
            JOIN (
                SELECT DISTINCT r.workflow_definition_code AS workflow_code,
                                r.pre_task_code AS task_code
                  FROM t_ds_workflow_task_relation r
                  JOIN t_ds_workflow_definition d
                    ON d.code = r.workflow_definition_code
                   AND d.version = r.workflow_definition_version
                 WHERE r.pre_task_code <> 0
                UNION
                SELECT DISTINCT r.workflow_definition_code,
                                r.post_task_code
                  FROM t_ds_workflow_task_relation r
                  JOIN t_ds_workflow_definition d
                    ON d.code = r.workflow_definition_code
                   AND d.version = r.workflow_definition_version
                 WHERE r.post_task_code <> 0
            ) rel ON rel.task_code = t.code
            LEFT JOIN t_ds_project p ON p.code = t.project_code
            LEFT JOIN t_ds_user u ON u.id = t.user_id
            LEFT JOIN t_ds_environment e ON e.code = t.environment_code
            LEFT JOIN t_ds_task_group g ON g.id = t.task_group_id
            ORDER BY t.project_code, rel.workflow_code, t.id
            """;
    
    public List<DsProject> selectProjects(DolphinSchedulerVersionType versionType) {
        String sql = switch (versionType) {
            case PROCESS -> PROJECT_SQL_PROCESS;
            case WORKFLOW -> PROJECT_SQL_WORKFLOW;
        };
        return jdbcTemplate().query(sql, (rs, rowNum) -> DsProject.builder()
                                                                  .id(DsProjectKey.builder()
                                                                                  .projectCode(getLong(rs, "project_code"))
                                                                                  .build())
                                                                  .projectId(getLong(rs, "project_id"))
                                                                  .projectName(rs.getString("project_name"))
                                                                  .projectDesc(rs.getString("project_desc"))
                                                                  .projectFlag(getInteger(rs, "project_flag"))
                                                                  .projectWorkflowCount(getLong(rs, "project_workflow_count"))
                                                                  .workflowOnlineCount(getLong(rs, "workflow_online_count"))
                                                                  .projectTaskCount(getLong(rs, "project_task_count"))
                                                                  .projectUserId(getLong(rs, "project_user_id"))
                                                                  .projectUserName(rs.getString("project_user_name"))
                                                                  .projectCreateTime(getLocalDateTime(rs, "project_create_time"))
                                                                  .projectUpdateTime(getLocalDateTime(rs, "project_update_time"))
                                                                  .build());
    }
    
    public List<DsWorkflow> selectWorkflows(DolphinSchedulerVersionType versionType) {
        String sql = switch (versionType) {
            case PROCESS -> WORKFLOW_SQL_PROCESS;
            case WORKFLOW -> WORKFLOW_SQL_WORKFLOW;
        };
        return jdbcTemplate().query(sql, (rs, rowNum) -> DsWorkflow.builder()
                                                                   .id(DsWorkflowKey.builder()
                                                                                    .projectCode(getLong(rs, "project_code"))
                                                                                    .workflowCode(getLong(rs, "workflow_code"))
                                                                                    .build())
                                                                   .workflowId(getLong(rs, "workflow_id"))
                                                                   .workflowName(rs.getString("workflow_name"))
                                                                   .workflowVersion(getInteger(rs, "workflow_version"))
                                                                   .workflowDescription(rs.getString("workflow_description"))
                                                                   .projectName(rs.getString("project_name"))
                                                                   .releaseState(getInteger(rs, "release_state"))
                                                                   .workflowFlag(getInteger(rs, "workflow_flag"))
                                                                   .workflowUserId(getLong(rs, "workflow_user_id"))
                                                                   .workflowUserName(rs.getString("workflow_user_name"))
                                                                   .workflowModifyBy(rs.getString("workflow_modify_by"))
                                                                   .executionType(getInteger(rs, "execution_type"))
                                                                   .workflowTimeout(getInteger(rs, "workflow_timeout"))
                                                                   .warningGroupId(getLong(rs, "warning_group_id"))
                                                                   .workflowTaskCount(getLong(rs, "workflow_task_count"))
                                                                   .scheduleId(getLong(rs, "schedule_id"))
                                                                   .scheduleReleaseState(getInteger(rs, "schedule_release_state"))
                                                                   .crontab(rs.getString("crontab"))
                                                                   .timezoneId(rs.getString("timezone_id"))
                                                                   .scheduleStartTime(getLocalDateTime(rs, "schedule_start_time"))
                                                                   .scheduleEndTime(getLocalDateTime(rs, "schedule_end_time"))
                                                                   .missedFirePolicy(getInteger(rs, "missed_fire_policy"))
                                                                   .globalParams(rs.getString("global_params"))
                                                                   .locations(rs.getString("locations"))
                                                                   .workflowCreateTime(getLocalDateTime(rs, "workflow_create_time"))
                                                                   .workflowUpdateTime(getLocalDateTime(rs, "workflow_update_time"))
                                                                   .build());
    }
    
    public List<DsTask> selectTasks(DolphinSchedulerVersionType versionType) {
        String sql = switch (versionType) {
            case PROCESS -> TASK_SQL_PROCESS;
            case WORKFLOW -> TASK_SQL_WORKFLOW;
        };
        return jdbcTemplate().query(sql, (rs, rowNum) -> DsTask.builder()
                                                               .id(DsTaskKey.builder()
                                                                            .projectCode(getLong(rs, "project_code"))
                                                                            .workflowCode(getLong(rs, "workflow_code"))
                                                                            .taskCode(getLong(rs, "task_code"))
                                                                            .build())
                                                               .taskId(getLong(rs, "task_id"))
                                                               .taskName(rs.getString("task_name"))
                                                               .taskVersion(getInteger(rs, "task_version"))
                                                               .taskDescription(rs.getString("task_description"))
                                                               .projectName(rs.getString("project_name"))
                                                               .taskType(rs.getString("task_type"))
                                                               .taskExecuteType(getInteger(rs, "task_execute_type"))
                                                               .taskParams(rs.getString("task_params"))
                                                               .taskFlag(getInteger(rs, "task_flag"))
                                                               .isCache(getInteger(rs, "is_cache"))
                                                               .taskPriority(getInteger(rs, "task_priority"))
                                                               .workerGroup(rs.getString("worker_group"))
                                                               .environmentCode(getLong(rs, "environment_code"))
                                                               .environmentName(rs.getString("environment_name"))
                                                               .failRetryTimes(getInteger(rs, "fail_retry_times"))
                                                               .failRetryInterval(getInteger(rs, "fail_retry_interval"))
                                                               .timeoutFlag(getInteger(rs, "timeout_flag"))
                                                               .timeoutNotifyStrategy(getInteger(rs, "timeout_notify_strategy"))
                                                               .taskTimeout(getInteger(rs, "task_timeout"))
                                                               .delayTime(getInteger(rs, "delay_time"))
                                                               .resourceIds(rs.getString("resource_ids"))
                                                               .taskGroupId(getLong(rs, "task_group_id"))
                                                               .taskGroupName(rs.getString("task_group_name"))
                                                               .taskGroupPriority(getInteger(rs, "task_group_priority"))
                                                               .cpuQuota(getInteger(rs, "cpu_quota"))
                                                               .memoryMax(getLong(rs, "memory_max"))
                                                               .taskUserId(getLong(rs, "task_user_id"))
                                                               .taskUserName(rs.getString("task_user_name"))
                                                               .taskModifyBy(rs.getString("task_modify_by"))
                                                               .taskWorkflowCount(getLong(rs, "task_workflow_count"))
                                                               .upstreamTaskCount(getLong(rs, "upstream_task_count"))
                                                               .downstreamTaskCount(getLong(rs, "downstream_task_count"))
                                                               .taskCreateTime(getLocalDateTime(rs, "task_create_time"))
                                                               .taskUpdateTime(getLocalDateTime(rs, "task_update_time"))
                                                               .build());
    }
    
    public boolean testConnection() {
        Integer result = jdbcTemplate().queryForObject("SELECT 1", Integer.class);
        return result != null && result == 1;
    }
    
    private JdbcTemplate jdbcTemplate() {
        if (dolphinSchedulerJdbcTemplate == null) {
            throw new IllegalStateException("DolphinScheduler 数据源未启用或未配置");
        }
        return dolphinSchedulerJdbcTemplate;
    }
    
    private Long getLong(ResultSet rs, String column) throws SQLException {
        long value = rs.getLong(column);
        return rs.wasNull() ? null : value;
    }
    
    private Integer getInteger(ResultSet rs, String column) throws SQLException {
        int value = rs.getInt(column);
        return rs.wasNull() ? null : value;
    }
    
    private LocalDateTime getLocalDateTime(ResultSet rs, String column) throws SQLException {
        Timestamp timestamp = rs.getTimestamp(column);
        return timestamp == null ? null : timestamp.toLocalDateTime();
    }
}