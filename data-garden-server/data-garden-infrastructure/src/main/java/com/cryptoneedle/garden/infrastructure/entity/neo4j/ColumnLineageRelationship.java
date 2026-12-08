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
 * Neo4j 字段级血缘关系实体
 *
 * @author CryptoNeedle
 * @date 2026-05-26
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@RelationshipProperties
public class ColumnLineageRelationship {
    
    @Id
    @GeneratedValue
    private Long id;
    
    @TargetNode
    private ColumnNode targetColumn;
    
    // 源字段节点（在查询时使用）
    private ColumnNode sourceColumn;
    
    @Builder.Default
    private String relationshipType = "DERIVED_FROM";
    
    private String transformLogic;
    private String sqlTask;
    private String description;
}