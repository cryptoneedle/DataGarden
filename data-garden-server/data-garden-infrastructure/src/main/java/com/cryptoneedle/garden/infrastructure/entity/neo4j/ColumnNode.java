package com.cryptoneedle.garden.infrastructure.entity.neo4j;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.Property;

/**
 * Neo4j 字段节点实体
 *
 * @author CryptoNeedle
 * @date 2026-05-26
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Node("Column")
public class ColumnNode {
    
    @Id
    @Property("fullName")
    private String fullName;
    
    @Property("databaseName")
    private String databaseName;
    
    @Property("tableName")
    private String tableName;
    
    @Property("columnName")
    private String columnName;
    
    @Property("description")
    private String description;
    
    @Property("dataType")
    private String dataType;
    
    @Property("data_type_format")
    private String dataTypeFormat;
}