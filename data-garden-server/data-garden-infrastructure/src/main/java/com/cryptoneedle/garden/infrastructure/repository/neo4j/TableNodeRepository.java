package com.cryptoneedle.garden.infrastructure.repository.neo4j;


import com.cryptoneedle.garden.infrastructure.entity.neo4j.TableNode;
import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.data.neo4j.repository.query.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Neo4j 表节点 Repository
 *
 * @author CryptoNeedle
 * @date 2026-05-26
 */
@Repository
public interface TableNodeRepository extends Neo4jRepository<TableNode, String> {
    
    /**
     * 根据数据库名和表名查找表节点
     */
    @Query("MATCH (t:Table) WHERE t.databaseName = $databaseName AND t.tableName = $tableName RETURN t")
    Optional<TableNode> findByDatabaseNameAndTableName(String databaseName, String tableName);
    
    /**
     * 根据 fullName 查找表节点
     */
    @Query("MATCH (t:Table) WHERE t.fullName = $fullName RETURN t")
    Optional<TableNode> findByFullName(String fullName);
    
    /**
     * 查找所有表节点
     */
    @Query("MATCH (t:Table) RETURN t")
    List<TableNode> findAllTables();
}