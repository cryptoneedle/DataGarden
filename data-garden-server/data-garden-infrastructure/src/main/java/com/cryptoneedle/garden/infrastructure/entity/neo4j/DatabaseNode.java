package com.cryptoneedle.garden.infrastructure.entity.neo4j;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.Property;

/**
 * Neo4j Database 节点实体
 *
 * @author CryptoNeedle
 * @date 2026-05-27
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Node("Database")
public class DatabaseNode {
    
    @Id
    @Property("databaseName")
    private String databaseName;
    
    @Property("description")
    private String description;
}