package com.cryptoneedle.garden.core.doris;

import com.cryptoneedle.garden.infrastructure.entity.doris.DorisColumn;
import com.cryptoneedle.garden.infrastructure.entity.doris.DorisDatabase;
import com.cryptoneedle.garden.infrastructure.entity.doris.DorisTable;
import com.cryptoneedle.garden.infrastructure.entity.neo4j.ColumnNode;
import com.cryptoneedle.garden.infrastructure.entity.neo4j.DatabaseNode;
import com.cryptoneedle.garden.infrastructure.entity.neo4j.TableNode;
import com.cryptoneedle.garden.infrastructure.repository.neo4j.ColumnNodeRepository;
import com.cryptoneedle.garden.infrastructure.repository.neo4j.DatabaseNodeRepository;
import com.cryptoneedle.garden.infrastructure.repository.neo4j.TableNodeRepository;
import lombok.extern.slf4j.Slf4j;
import org.neo4j.driver.*;
import org.neo4j.driver.Record;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
@ConditionalOnProperty(name = "neo4j.enabled", havingValue = "true", matchIfMissing = false)
public class Neo4jDorisSyncService {
    
    @Autowired
    private Driver neo4jDriver;
    
    @Autowired
    private DatabaseNodeRepository databaseNodeRepository;
    
    @Autowired
    private TableNodeRepository tableNodeRepository;
    
    @Autowired
    private ColumnNodeRepository columnNodeRepository;
    
    public Object getTableDataLingage(String databaseName, String tableName) {
        try (Session session = neo4jDriver.session()) {
            return session.readTransaction((TransactionWork<List<Map<String, Object>>>) tx -> {
                String cypher = """
                        MATCH (n:Table) -- (m:Table) --> (o:Column) 
                        WHERE n.databaseName=$databaseName 
                            AND n.tableName =$tableName 
                            AND (m:Column OR m:Table) 
                        RETURN n,m,o
                        """;
                
                Result result = tx.run(cypher, org.neo4j.driver.Values.parameters(
                        "databaseName", databaseName,
                        "tableName", tableName
                ));
                
                List<Map<String, Object>> list = new ArrayList<>();
                while (result.hasNext()) {
                    Record record = result.next();
                    Map<String, Object> recordMap = record.asMap();
                    Map<String, Object> convertedMap = new java.util.HashMap<>();
                    for (Map.Entry<String, Object> entry : recordMap.entrySet()) {
                        if (entry.getValue() instanceof org.neo4j.driver.types.Node) {
                            convertedMap.put(entry.getKey(), ((org.neo4j.driver.types.Node) entry.getValue()).asMap());
                        } else {
                            convertedMap.put(entry.getKey(), entry.getValue());
                        }
                    }
                    list.add(convertedMap);
                }
                return list;
            });
        } catch (Exception e) {
            log.error("查询表血缘关系失败: {}.{}", databaseName, tableName, e);
            throw e;
        }
    }
    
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
    
    private DatabaseNode saveDatabaseNode(String databaseName, String description) {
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
    
    private TableNode saveTableNode(String databaseName, String tableName, String description, Long rowNum) {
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
        
        saveDatabaseNode(databaseName, "数据库: " + databaseName);
        
        TableNode tableNode = TableNode.builder()
                                       .databaseName(databaseName)
                                       .tableName(tableName)
                                       .fullName(fullName)
                                       .description(description)
                                       .rowNum(rowNum)
                                       .build();
        
        TableNode savedTable = tableNodeRepository.save(tableNode);
        
        createDatabaseToTableRelationship(databaseName, tableName);
        
        return savedTable;
    }
    
    private ColumnNode saveColumnNode(String databaseName, String tableName, String columnName,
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
        
        createTableToColumnRelationship(databaseName, tableName, columnName);
        
        return savedColumn;
    }
    
    private void createDatabaseToTableRelationship(String databaseName, String tableName) {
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
        } catch (Exception e) {
            log.error("创建 Database->Table 关系失败: {} -> {}.{}", databaseName, databaseName, tableName, e);
        }
    }
    
    private void createTableToColumnRelationship(String databaseName, String tableName, String columnName) {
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
        } catch (Exception e) {
            log.error("创建 Table->Column 关系失败: {}.{} -> {}.{}.{}",
                    databaseName, tableName, databaseName, tableName, columnName, e);
        }
    }
}