package com.cryptoneedle.garden.core.ai.neo4j.service;

import com.cryptoneedle.garden.infrastructure.entity.doris.*;
import com.cryptoneedle.garden.infrastructure.entity.neo4j.ColumnNode;
import com.cryptoneedle.garden.infrastructure.entity.neo4j.DatabaseNode;
import com.cryptoneedle.garden.infrastructure.entity.neo4j.TableNode;
import com.cryptoneedle.garden.infrastructure.repository.neo4j.ColumnNodeRepository;
import com.cryptoneedle.garden.infrastructure.repository.neo4j.DatabaseNodeRepository;
import com.cryptoneedle.garden.infrastructure.repository.neo4j.TableNodeRepository;
import lombok.extern.slf4j.Slf4j;
import org.neo4j.driver.Driver;
import org.neo4j.driver.Session;
import org.neo4j.driver.TransactionWork;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Neo4j 血缘关系服务
 *
 * @author CryptoNeedle
 * @date 2026-05-26
 */
@Slf4j
@Service
@ConditionalOnProperty(name = "neo4j.enabled", havingValue = "true", matchIfMissing = false)
public class Neo4jLineageService {
    
    @Autowired
    private Driver neo4jDriver;
    
    @Autowired
    private DatabaseNodeRepository databaseNodeRepository;
    
    @Autowired
    private TableNodeRepository tableNodeRepository;
    
    @Autowired
    private ColumnNodeRepository columnNodeRepository;
    
    public void syncDatabase(List<DorisDatabase> addList, List<DorisDatabase> saveList, List<DorisDatabase> removeList) {
        if (addList != null) {
            for (DorisDatabase db : addList) {
                saveDatabaseNode(db.getId().getDatabaseName(), "数据库: " + db.getId().getDatabaseName());
            }
        }
        if (saveList != null) {
            for (DorisDatabase db : saveList) {
                saveDatabaseNode(db.getId().getDatabaseName(), "数据库: " + db.getId().getDatabaseName());
            }
        }
        if (removeList != null) {
            for (DorisDatabase db : removeList) {
                databaseNodeRepository.findByDatabaseName(db.getId().getDatabaseName())
                                      .ifPresent(node -> databaseNodeRepository.delete(node));
            }
        }
    }
    
    public void syncTable(List<DorisTable> addList, List<DorisTable> saveList, List<DorisTable> removeList) {
        if (addList != null) {
            for (DorisTable table : addList) {
                saveTableNode(table.getId().getDatabaseName(), table.getId().getTableName(), "表: " + table.getId().getTableName(), table.getRowNum());
            }
        }
        if (saveList != null) {
            for (DorisTable table : saveList) {
                saveTableNode(table.getId().getDatabaseName(), table.getId().getTableName(), "表: " + table.getId().getTableName(), table.getRowNum());
            }
        }
        if (removeList != null) {
            for (DorisTable table : removeList) {
                String fullName = table.getId().getDatabaseName() + "." + table.getId().getTableName();
                tableNodeRepository.findByFullName(fullName)
                                   .ifPresent(node -> tableNodeRepository.delete(node));
            }
        }
    }
    
    public void syncColumn(List<DorisColumn> addList, List<DorisColumn> saveList, List<DorisColumn> removeList) {
        if (addList != null) {
            for (DorisColumn col : addList) {
                saveColumnNode(col.getId().getDatabaseName(), col.getId().getTableName(), col.getId().getColumnName(), "字段: " + col.getId()
                                                                                                                                     .getColumnName(), col.getDataType(), col.getDataTypeFormat());
            }
        }
        if (saveList != null) {
            for (DorisColumn col : saveList) {
                saveColumnNode(col.getId().getDatabaseName(), col.getId().getTableName(), col.getId().getColumnName(), "字段: " + col.getId()
                                                                                                                                     .getColumnName(), col.getDataType(), col.getDataTypeFormat());
            }
        }
        if (removeList != null) {
            for (DorisColumn col : removeList) {
                String fullName = col.getId().getDatabaseName() + "." + col.getId().getTableName() + "." + col.getId().getColumnName();
                columnNodeRepository.findByFullName(fullName)
                                    .ifPresent(node -> columnNodeRepository.delete(node));
            }
        }
    }
    
    /**
     * 保存或更新 Database 节点
     */
    public DatabaseNode saveDatabaseNode(String databaseName, String description) {
        Optional<DatabaseNode> existingDatabase = databaseNodeRepository.findByDatabaseName(databaseName);
        if (existingDatabase.isPresent()) {
            DatabaseNode node = existingDatabase.get();
            node.setDescription(description);
            return databaseNodeRepository.save(node);
        }
        
        DatabaseNode databaseNode = DatabaseNode.builder()
                                                .databaseName(databaseName)
                                                .description(description)
                                                .build();
        
        return databaseNodeRepository.save(databaseNode);
    }
    
    /**
     * 保存或更新表节点，并创建 Database->Table 关系
     */
    public TableNode saveTableNode(String databaseName, String tableName, String description, Long rowNum) {
        String fullName = databaseName + "." + tableName;
        
        Optional<TableNode> existingTable = tableNodeRepository.findByFullName(fullName);
        if (existingTable.isPresent()) {
            TableNode node = existingTable.get();
            node.setDescription(description);
            node.setRowNum(rowNum);
            TableNode saved = tableNodeRepository.save(node);
            createDatabaseToTableRelationship(databaseName, tableName);
            return saved;
        }
        
        // 确保 Database 节点存在
        saveDatabaseNode(databaseName, "数据库: " + databaseName);
        
        TableNode tableNode = TableNode.builder()
                                       .databaseName(databaseName)
                                       .tableName(tableName)
                                       .fullName(fullName)
                                       .description(description)
                                       .rowNum(rowNum)
                                       .build();
        
        TableNode savedTable = tableNodeRepository.save(tableNode);
        
        // 创建 Database -> Table 的关系
        createDatabaseToTableRelationship(databaseName, tableName);
        
        return savedTable;
    }
    
    /**
     * 保存或更新字段节点，并确保 Table->Column 关系存在
     */
    public ColumnNode saveColumnNode(String databaseName, String tableName, String columnName,
                                     String description, String dataType, String dataTypeFormat) {
        String fullName = databaseName + "." + tableName + "." + columnName;
        
        Optional<ColumnNode> existingColumn = columnNodeRepository.findByFullName(fullName);
        if (existingColumn.isPresent()) {
            ColumnNode node = existingColumn.get();
            node.setDescription(description);
            node.setDataType(dataType);
            node.setDataTypeFormat(dataTypeFormat);
            ColumnNode saved = columnNodeRepository.save(node);
            createTableToColumnRelationship(databaseName, tableName, columnName);
            return saved;
        }
        
        // 确保 Table 节点存在
        saveTableNode(databaseName, tableName, "表: " + tableName, null);
        
        ColumnNode columnNode = ColumnNode.builder()
                                          .databaseName(databaseName)
                                          .tableName(tableName)
                                          .columnName(columnName)
                                          .fullName(fullName)
                                          .description(description)
                                          .dataType(dataType)
                                          .dataTypeFormat(dataTypeFormat)
                                          .build();
        
        ColumnNode savedColumn = columnNodeRepository.save(columnNode);
        
        // 创建 Table -> Column 的关系
        createTableToColumnRelationship(databaseName, tableName, columnName);
        
        return savedColumn;
    }
    
    /**
     * 创建 Database -> Table 的关系
     */
    public void createDatabaseToTableRelationship(String databaseName, String tableName) {
        try (Session session = neo4jDriver.session()) {
            session.writeTransaction((TransactionWork<Void>) tx -> {
                String cypher = """
                        MATCH (d:Database {databaseName: $databaseName})
                        MATCH (t:Table {fullName: $tableFullName})
                        MERGE (d)-[r:CONTAINS]->(t)
                        SET r.updatedAt = timestamp()
                        RETURN r
                        """;
                
                tx.run(cypher, org.neo4j.driver.Values.parameters(
                        "databaseName", databaseName,
                        "tableFullName", databaseName + "." + tableName
                ));
                
                return null;
            });
            
            log.info("成功创建 Database->Table 关系: {} -> {}.{}", databaseName, databaseName, tableName);
        } catch (Exception e) {
            log.error("创建 Database->Table 关系失败: {} -> {}.{}", databaseName, databaseName, tableName, e);
            throw e;
        }
    }
    
    /**
     * 创建 Table -> Column 的关系
     */
    public void createTableToColumnRelationship(String databaseName, String tableName, String columnName) {
        try (Session session = neo4jDriver.session()) {
            session.writeTransaction((TransactionWork<Void>) tx -> {
                String cypher = """
                        MATCH (t:Table {fullName: $tableFullName})
                        MATCH (c:Column {fullName: $columnFullName})
                        MERGE (t)-[r:HAS_COLUMN]->(c)
                        SET r.updatedAt = timestamp()
                        RETURN r
                        """;
                
                tx.run(cypher, org.neo4j.driver.Values.parameters(
                        "tableFullName", databaseName + "." + tableName,
                        "columnFullName", databaseName + "." + tableName + "." + columnName
                ));
                
                return null;
            });
            
            log.info("成功创建 Table->Column 关系: {}.{} -> {}.{}.{}",
                    databaseName, tableName, databaseName, tableName, columnName);
        } catch (Exception e) {
            log.error("创建 Table->Column 关系失败: {}.{} -> {}.{}.{}",
                    databaseName, tableName, databaseName, tableName, columnName, e);
            throw e;
        }
    }
    
    /**
     * 创建表级血缘关系
     */
    public void createTableLineage(String fromDatabaseName, String fromTableName,
                                   String toDatabaseName, String toTableName,
                                   String sqlTask, String description) {
        try (Session session = neo4jDriver.session()) {
            session.writeTransaction((TransactionWork<Void>) tx -> {
                String cypher = """
                        MATCH (source:Table {fullName: $fromFullName})
                        MATCH (target:Table {fullName: $toFullName})
                        MERGE (source)-[r:FLOW_TO]->(target)
                        SET r.sqlTask = $sqlTask,
                            r.description = $description,
                            r.updatedAt = timestamp()
                        RETURN r
                        """;
                
                tx.run(cypher, org.neo4j.driver.Values.parameters(
                        "fromFullName", fromDatabaseName + "." + fromTableName,
                        "toFullName", toDatabaseName + "." + toTableName,
                        "sqlTask", sqlTask,
                        "description", description
                ));
                
                return null;
            });
            
            log.info("成功创建表级血缘关系: {}.{} -> {}.{}",
                    fromDatabaseName, fromTableName, toDatabaseName, toTableName);
        } catch (Exception e) {
            log.error("创建表级血缘关系失败: {}.{} -> {}.{}",
                    fromDatabaseName, fromTableName, toDatabaseName, toTableName, e);
            throw e;
        }
    }
    
    /**
     * 创建字段级血缘关系
     */
    public void createColumnLineage(String fromDatabaseName, String fromTableName, String fromColumnName,
                                    String toDatabaseName, String toTableName, String toColumnName,
                                    String transformLogic, String sqlTask, String description) {
        try (Session session = neo4jDriver.session()) {
            session.writeTransaction((TransactionWork<Void>) tx -> {
                String cypher = """
                        MATCH (source:Column {fullName: $fromFullName})
                        MATCH (target:Column {fullName: $toFullName})
                        MERGE (source)-[r:DERIVED_FROM]->(target)
                        SET r.transformLogic = $transformLogic,
                            r.sqlTask = $sqlTask,
                            r.description = $description,
                            r.updatedAt = timestamp()
                        RETURN r
                        """;
                
                tx.run(cypher, org.neo4j.driver.Values.parameters(
                        "fromFullName", fromDatabaseName + "." + fromTableName + "." + fromColumnName,
                        "toFullName", toDatabaseName + "." + toTableName + "." + toColumnName,
                        "transformLogic", transformLogic,
                        "sqlTask", sqlTask,
                        "description", description
                ));
                
                return null;
            });
            
            log.info("成功创建字段级血缘关系: {}.{}.{} -> {}.{}.{}",
                    fromDatabaseName, fromTableName, fromColumnName,
                    toDatabaseName, toTableName, toColumnName);
        } catch (Exception e) {
            log.error("创建字段级血缘关系失败: {}.{}.{} -> {}.{}.{}",
                    fromDatabaseName, fromTableName, fromColumnName,
                    toDatabaseName, toTableName, toColumnName, e);
            throw e;
        }
    }
    
    /**
     * 批量创建表级血缘关系
     */
    public void batchCreateTableLineage(List<DorisLineageTable> dorisLineageTableList) {
        if (dorisLineageTableList == null || dorisLineageTableList.isEmpty()) {
            return;
        }
        for (DorisLineageTable lineageTable : dorisLineageTableList) {
            String fromDb = lineageTable.getId().getFromDatabaseName();
            String fromTable = lineageTable.getId().getFromTableName();
            String toDb = lineageTable.getId().getToDatabaseName();
            String toTable = lineageTable.getId().getToTableName();
            
            // 确保源表和目标表节点存在
            saveTableNode(fromDb, fromTable, "表: " + fromTable, null);
            saveTableNode(toDb, toTable, "表: " + toTable, null);
            
            // 创建血缘关系
            createTableLineage(fromDb, fromTable, toDb, toTable, null, null);
        }
    }
    
    /**
     * 批量创建字段级血缘关系
     */
    public void batchCreateColumnLineage(List<DorisLineageColumn> dorisLineageColumnList) {
        if (dorisLineageColumnList == null || dorisLineageColumnList.isEmpty()) {
            return;
        }
        for (DorisLineageColumn lineageColumn : dorisLineageColumnList) {
            String fromDb = lineageColumn.getId().getFromDatabaseName();
            String fromTable = lineageColumn.getId().getFromTableName();
            String fromCol = lineageColumn.getId().getFromColumnName();
            String toDb = lineageColumn.getId().getToDatabaseName();
            String toTable = lineageColumn.getId().getToTableName();
            String toCol = lineageColumn.getId().getToColumnName();
            String transformLogic = lineageColumn.getTransformLogic();
            
            // 确保源字段和目标字段节点存在
            saveColumnNode(fromDb, fromTable, fromCol, "字段: " + fromCol, null, null);
            saveColumnNode(toDb, toTable, toCol, "字段: " + toCol, null, null);
            
            // 创建血缘关系
            createColumnLineage(fromDb, fromTable, fromCol, toDb, toTable, toCol, transformLogic, null, null);
        }
    }
    
    /**
     * 表级血缘关系信息
     */
    public static class TableLineageInfo {
        private String fromDatabaseName;
        private String fromTableName;
        private String toDatabaseName;
        private String toTableName;
        private String description;
        
        public TableLineageInfo(String fromDatabaseName, String fromTableName,
                                String toDatabaseName, String toTableName, String description) {
            this.fromDatabaseName = fromDatabaseName;
            this.fromTableName = fromTableName;
            this.toDatabaseName = toDatabaseName;
            this.toTableName = toTableName;
            this.description = description;
        }
        
        public String getFromDatabaseName() {
            return fromDatabaseName;
        }
        
        public String getFromTableName() {
            return fromTableName;
        }
        
        public String getToDatabaseName() {
            return toDatabaseName;
        }
        
        public String getToTableName() {
            return toTableName;
        }
        
        public String getDescription() {
            return description;
        }
    }
    
    /**
     * 字段级血缘关系信息
     */
    public static class ColumnLineageInfo {
        private String fromDatabaseName;
        private String fromTableName;
        private String fromColumnName;
        private String toDatabaseName;
        private String toTableName;
        private String toColumnName;
        private String transformLogic;
        private String description;
        
        public ColumnLineageInfo(String fromDatabaseName, String fromTableName, String fromColumnName,
                                 String toDatabaseName, String toTableName, String toColumnName,
                                 String transformLogic, String description) {
            this.fromDatabaseName = fromDatabaseName;
            this.fromTableName = fromTableName;
            this.fromColumnName = fromColumnName;
            this.toDatabaseName = toDatabaseName;
            this.toTableName = toTableName;
            this.toColumnName = toColumnName;
            this.transformLogic = transformLogic;
            this.description = description;
        }
        
        public String getFromDatabaseName() {
            return fromDatabaseName;
        }
        
        public String getFromTableName() {
            return fromTableName;
        }
        
        public String getFromColumnName() {
            return fromColumnName;
        }
        
        public String getToDatabaseName() {
            return toDatabaseName;
        }
        
        public String getToTableName() {
            return toTableName;
        }
        
        public String getToColumnName() {
            return toColumnName;
        }
        
        public String getTransformLogic() {
            return transformLogic;
        }
        
        public String getDescription() {
            return description;
        }
    }
}