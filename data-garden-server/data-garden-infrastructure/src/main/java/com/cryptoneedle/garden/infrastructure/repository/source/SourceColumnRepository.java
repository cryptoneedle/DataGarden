package com.cryptoneedle.garden.infrastructure.repository.source;

import com.bubbles.engine.data.core.repository.BaseRepository;
import com.cryptoneedle.garden.common.key.source.SourceColumnKey;
import com.cryptoneedle.garden.infrastructure.entity.source.SourceColumn;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * <p>description: 数据源-字段-存储 </p>
 *
 * @author CryptoNeedle
 * @date 2025-11-20
 */
@Repository
public interface SourceColumnRepository extends BaseRepository<SourceColumn, SourceColumnKey> {
    
    @Query("""
             FROM SourceColumn
            ORDER BY id.catalogName, id.databaseName, id.tableName, enabled DESC, sort
            """)
    List<SourceColumn> columns();
    
    @Query("""
             FROM SourceColumn
            WHERE id.catalogName = :catalogName
            ORDER BY id.catalogName, id.databaseName, id.tableName, enabled DESC, sort
            """)
    List<SourceColumn> columns(String catalogName);
    
    @Query("""
             FROM SourceColumn
            WHERE id.catalogName = :catalogName
              AND id.databaseName = :databaseName
            ORDER BY id.catalogName, id.databaseName, id.tableName, enabled DESC, sort
            """)
    List<SourceColumn> columns(String catalogName, String databaseName);
    
    @Query("""
             FROM SourceColumn
            WHERE id.catalogName = :catalogName
              AND id.databaseName = :databaseName
              AND id.tableName = :tableName
            ORDER BY id.catalogName, id.databaseName, id.tableName, enabled DESC, sort
            """)
    List<SourceColumn> columns(String catalogName, String databaseName, String tableName);
    
    @Query("""
              FROM SourceColumn
             WHERE enabled = TRUE
            ORDER BY id.catalogName, id.databaseName, id.tableName, enabled DESC, sort
            """)
    List<SourceColumn> columnsEnabled();
    
    @Query("""
             FROM SourceColumn
            WHERE id.catalogName = :catalogName
              AND enabled = TRUE
            ORDER BY id.catalogName, id.databaseName, id.tableName, enabled DESC, sort
            """)
    List<SourceColumn> columnsEnabled(String catalogName);
    
    @Query("""
             FROM SourceColumn
            WHERE id.catalogName = :catalogName
              AND id.databaseName = :databaseName
              AND enabled = TRUE
            ORDER BY id.catalogName, id.databaseName, id.tableName, enabled DESC, sort
            """)
    List<SourceColumn> columnsEnabled(String catalogName, String databaseName);
    
    @Query("""
             FROM SourceColumn
            WHERE id.catalogName = :catalogName
              AND id.databaseName = :databaseName
              AND id.tableName = :tableName
              AND enabled = TRUE
            ORDER BY id.catalogName, id.databaseName, id.tableName, enabled DESC, sort
            """)
    List<SourceColumn> columnsEnabled(String catalogName, String databaseName, String tableName);
    
    @Query("""
             FROM SourceColumn c
            WHERE c.id.catalogName = :catalogName
              AND c.id.databaseName = :databaseName
              AND c.id.tableName = :tableName
              AND EXISTS (SELECT 1
                            FROM SourceDimension d
                           WHERE c.id.catalogName = d.id.catalogName
                             AND c.id.databaseName = d.id.databaseName
                             AND c.id.tableName = d.id.tableName
                             AND c.id.columnName = d.id.columnName
                             AND d.enabled = TRUE)
            ORDER BY c.id.catalogName, c.id.databaseName, c.id.tableName, c.sort, c.id.columnName""")
    List<SourceColumn> columnsWithDimension(String catalogName, String databaseName, String tableName);
    
    @Query("""
             FROM SourceColumn c
            WHERE c.id.catalogName = :catalogName
              AND c.id.databaseName = :databaseName
              AND c.id.tableName = :tableName
              AND NOT EXISTS (SELECT 1
                                FROM SourceDimension d
                               WHERE c.id.catalogName = d.id.catalogName
                                 AND c.id.databaseName = d.id.databaseName
                                 AND c.id.tableName = d.id.tableName
                                 AND c.id.columnName = d.id.columnName
                                 AND d.enabled = TRUE)
            ORDER BY c.id.catalogName, c.id.databaseName, c.id.tableName, c.sort, c.id.columnName""")
    List<SourceColumn> columnsWithoutDimension(String catalogName, String databaseName, String tableName);
    
    @Query("""
             FROM SourceColumn
            WHERE id.catalogName = :catalogName
              AND id.databaseName = :databaseName
              AND id.tableName = :tableName
              AND incremented = TRUE
            ORDER BY id.catalogName, id.databaseName, id.tableName, enabled DESC, sort
            """)
    List<SourceColumn> columnsIncremented(String catalogName, String databaseName, String tableName);
    
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            UPDATE {h-schema}source_column
               SET catalog_name = :newCatalogName
             WHERE catalog_name = :oldCatalogName
            """, nativeQuery = true)
    int renameCatalog(@Param("oldCatalogName") String oldCatalogName,
                      @Param("newCatalogName") String newCatalogName);

    /**
     * 将空的转换列注释按DS任务的Doris表从doris_column补全，锁定注释的字段不处理。
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            UPDATE {h-schema}source_column sc
               SET trans_comment = src.comment
              FROM (
                    SELECT DISTINCT ON (sc_inner.catalog_name, sc_inner.database_name, sc_inner.table_name, sc_inner.trans_column_name)
                           sc_inner.catalog_name,
                           sc_inner.database_name,
                           sc_inner.table_name,
                           sc_inner.trans_column_name,
                           dsj.doris_table,
                           dc.comment
                      FROM {h-schema}source_column sc_inner
                      JOIN {h-schema}source_table st
                        ON st.catalog_name = sc_inner.catalog_name
                       AND st.database_name = sc_inner.database_name
                       AND st.table_name = sc_inner.table_name
                      JOIN {h-schema}ds_seatunnel_jdbc dsj
                        ON dsj.catalog_name = st.catalog_name
                       AND dsj.database_name = st.database_name
                       AND dsj.table_name = st.table_name
                      JOIN {h-schema}doris_column dc
                        ON dc.database_name = :dorisSchema
                       AND dc.table_name = dsj.doris_table
                       AND dc.column_name = sc_inner.trans_column_name
                     WHERE COALESCE(sc_inner.trans_comment, '') = ''
                       AND COALESCE(sc_inner.trans_comment_locked, FALSE) = FALSE
                       AND COALESCE(dc.comment, '') <> ''
                     ORDER BY sc_inner.catalog_name,
                              sc_inner.database_name,
                              sc_inner.table_name,
                              sc_inner.trans_column_name,
                              dsj.doris_table,
                              dc.comment
                   ) src
             WHERE sc.catalog_name = src.catalog_name
               AND sc.database_name = src.database_name
               AND sc.table_name = src.table_name
               AND sc.trans_column_name = src.trans_column_name
            """, nativeQuery = true)
    int updateTransCommentFromDoris(@Param("dorisSchema") String dorisSchema);
}
