package com.cryptoneedle.garden.infrastructure.entity.neo4j;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.neo4j.core.schema.GeneratedValue;
import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.RelationshipProperties;
import org.springframework.data.neo4j.core.schema.TargetNode;

/**
 * Neo4j 表级血缘关系实体
 *
 * @author CryptoNeedle
 * @date 2026-05-26
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@RelationshipProperties
public class TableLineageRelationship {
    
    @Id
    @GeneratedValue
    private Long id;
    
    @TargetNode
    private TableNode targetTable;
    
    // 源表节点（在查询时使用）
    private TableNode sourceTable;
    
    @Builder.Default
    private String relationshipType = "FLOW_TO";
    
    private String sqlTask;
    private String description;
}