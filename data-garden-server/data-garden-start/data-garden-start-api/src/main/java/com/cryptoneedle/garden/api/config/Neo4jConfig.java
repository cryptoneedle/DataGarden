package com.cryptoneedle.garden.api.config;

import org.neo4j.driver.Driver;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.neo4j.core.transaction.Neo4jTransactionManager;
import org.springframework.data.neo4j.repository.config.EnableNeo4jRepositories;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Neo4j 配置类
 * 显式配置 Driver、Neo4jTemplate 和事务管理器
 *
 * @author CryptoNeedle
 * @date 2026-05-27
 */
@Configuration
@EnableNeo4jRepositories(
        basePackages = "com.cryptoneedle.garden.infrastructure.repository.neo4j",
        transactionManagerRef = "neo4jTransactionManager"
)
@EnableTransactionManagement
@ConditionalOnProperty(name = "neo4j.enabled", havingValue = "true", matchIfMissing = false)
public class Neo4jConfig {
    
    @Autowired
    private Driver neo4jDriver;
    
    /**
     * 配置 Neo4j 事务管理器
     */
    @Bean
    public PlatformTransactionManager neo4jTransactionManager(Driver driver) {
        return new Neo4jTransactionManager(driver);
    }
    
    /**
     * 配置 TransactionTemplate
     */
    @Bean
    public TransactionTemplate neo4jTransactionTemplate(PlatformTransactionManager transactionManager) {
        return new TransactionTemplate(transactionManager);
    }
}