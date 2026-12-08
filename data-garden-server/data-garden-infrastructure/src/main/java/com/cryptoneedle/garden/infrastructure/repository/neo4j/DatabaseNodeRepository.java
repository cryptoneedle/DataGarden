package com.cryptoneedle.garden.infrastructure.repository.neo4j;

import com.cryptoneedle.garden.infrastructure.entity.neo4j.DatabaseNode;
import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.data.neo4j.repository.query.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Neo4j Database 节点 Repository
 *
 * @author CryptoNeedle
 * @date 2026-05-27
 */
@Repository
public interface DatabaseNodeRepository extends Neo4jRepository<DatabaseNode, String> {
    
    /**
     * 根据 databaseName 查找 Database 节点
     */
    @Query("MATCH (s:Database) WHERE s.databaseName = $databaseName RETURN s")
    Optional<DatabaseNode> findByDatabaseName(String databaseName);
    
    /**
     * 查找所有 Database 节点
     */
    @Query("MATCH (s:Database) RETURN s")
    List<DatabaseNode> findAllDatabases();
}