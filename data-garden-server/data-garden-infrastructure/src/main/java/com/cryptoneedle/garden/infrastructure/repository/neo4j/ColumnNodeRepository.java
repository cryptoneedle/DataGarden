package com.cryptoneedle.garden.infrastructure.repository.neo4j;

import com.cryptoneedle.garden.infrastructure.entity.neo4j.ColumnNode;
import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.data.neo4j.repository.query.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Neo4j 字段节点 Repository
 *
 * @author CryptoNeedle
 * @date 2026-05-26
 */
@Repository
public interface ColumnNodeRepository extends Neo4jRepository<ColumnNode, String> {
    
    /**
     * 根据数据库名、表名和字段名查找字段节点
     */
    @Query("MATCH (c:Column) WHERE c.databaseName = $databaseName AND c.tableName = $tableName AND c.columnName = $columnName RETURN c")
    Optional<ColumnNode> findByDatabaseNameAndTableNameAndColumnName(String databaseName, String tableName, String columnName);
    
    /**
     * 根据 fullName 查找字段节点
     */
    @Query("MATCH (c:Column) WHERE c.fullName = $fullName RETURN c")
    Optional<ColumnNode> findByFullName(String fullName);
    
    /**
     * 查找指定表的所有字段节点
     */
    @Query("MATCH (c:Column) WHERE c.databaseName = $databaseName AND c.tableName = $tableName RETURN c")
    List<ColumnNode> findByDatabaseNameAndTableName(String databaseName, String tableName);
}