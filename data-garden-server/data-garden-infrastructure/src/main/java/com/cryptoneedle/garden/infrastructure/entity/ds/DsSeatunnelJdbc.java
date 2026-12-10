package com.cryptoneedle.garden.infrastructure.entity.ds;

import com.bubbles.engine.data.core.entity.BaseEntity;
import com.cryptoneedle.garden.common.key.ds.DsTaskKey;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.Accessors;
import org.hibernate.annotations.Comment;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

/**
 * <p>description: DolphinScheduler-Seatunnel-JDBC采集信息-实体 </p>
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
@Table(name = "ds_seatunnel_jdbc")
@Comment("DolphinScheduler-Seatunnel-JDBC采集信息")
public class DsSeatunnelJdbc extends BaseEntity {
    
    @EmbeddedId
    @JsonUnwrapped
    private DsTaskKey id;
    
    @Column(name = "host")
    @Comment("主机")
    private String host;
    @Column(name = "port")
    @Comment("端口")
    private Integer port;
    @Column(name = "database_type")
    @Comment("数据库类型标识 (通过SPI动态支持)")
    private String databaseType;
    @Column(name = "connect_type")
    @Comment("连接类型 (通过SPI动态支持)")
    private String connectType;
    @Column(name = "route")
    @Comment("路径 (数据库/SID/服务名)")
    private String route;
    @Column(name = "username")
    @Comment("用户名")
    private String username;
    @Column(name = "password")
    @Comment("密码")
    private String password;
    
    @Column(name = "database_name")
    @Comment("数据库 (表所属数据库/owner)")
    private String databaseName;
    @Column(name = "table_name")
    @Comment("表")
    private String tableName;
    @Column(name = "doris_table")
    @Comment("Doris表(sink)")
    private String dorisTable;
    
    @Column(name = "catalog_name")
    @Comment("source_catalog目录名")
    private String catalogName;
}
