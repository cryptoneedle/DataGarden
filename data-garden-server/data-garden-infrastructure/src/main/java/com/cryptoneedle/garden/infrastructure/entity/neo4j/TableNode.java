package com.cryptoneedle.garden.infrastructure.entity.neo4j;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.Property;

/**
 * Neo4j 表节点实体
 *
 * @author CryptoNeedle
 * @date 2026-05-26
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Node("Table")
public class TableNode {
    
    @Id
    @Property("fullName")
    private String fullName;
    
    @Property("databaseName")
    private String databaseName;
    
    @Property("tableName")
    private String tableName;
    
    @Property("description")
    private String description;
    
    @Property("rowNum")
    private Long rowNum;
}