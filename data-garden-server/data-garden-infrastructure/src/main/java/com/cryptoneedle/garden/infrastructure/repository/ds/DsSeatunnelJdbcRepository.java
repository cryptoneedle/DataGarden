package com.cryptoneedle.garden.infrastructure.repository.ds;

import com.bubbles.engine.data.core.repository.BaseRepository;
import com.cryptoneedle.garden.common.key.ds.DsTaskKey;
import com.cryptoneedle.garden.infrastructure.entity.ds.DsSeatunnelJdbc;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * <p>description: DolphinScheduler-Seatunnel-JDBC采集信息-存储 </p>
 *
 * @author CryptoNeedle
 * @date 2026-12-08
 */
@Repository
public interface DsSeatunnelJdbcRepository extends BaseRepository<DsSeatunnelJdbc, DsTaskKey> {
    
    @Query("""
             FROM DsSeatunnelJdbc
            ORDER BY id.projectCode, id.workflowCode, id.taskCode
            """)
    List<DsSeatunnelJdbc> seatunnelJdbcs();
    
    @Query("""
             FROM DsSeatunnelJdbc
            WHERE catalogName = :catalogName
            ORDER BY id.projectCode, id.workflowCode, id.taskCode
            """)
    List<DsSeatunnelJdbc> seatunnelJdbcs(String catalogName);
    
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            UPDATE {h-schema}ds_seatunnel_jdbc
               SET catalog_name = :newCatalogName
             WHERE catalog_name = :oldCatalogName
            """, nativeQuery = true)
    int renameCatalog(@Param("oldCatalogName") String oldCatalogName,
                      @Param("newCatalogName") String newCatalogName);
}
