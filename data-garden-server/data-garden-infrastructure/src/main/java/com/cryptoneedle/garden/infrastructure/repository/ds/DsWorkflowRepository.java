package com.cryptoneedle.garden.infrastructure.repository.ds;

import com.bubbles.engine.data.core.repository.BaseRepository;
import com.cryptoneedle.garden.common.key.ds.DsWorkflowKey;
import com.cryptoneedle.garden.infrastructure.entity.ds.DsWorkflow;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * <p>description: DolphinScheduler-工作流-存储 </p>
 *
 * @author CryptoNeedle
 * @date 2026-12-08
 */
@Repository
public interface DsWorkflowRepository extends BaseRepository<DsWorkflow, DsWorkflowKey> {
    
    @Query("""
             FROM DsWorkflow
            ORDER BY id.projectCode, id.workflowCode
            """)
    List<DsWorkflow> workflows();
    
    @Query("""
             FROM DsWorkflow
            WHERE id.projectCode = :projectCode
            ORDER BY id.workflowCode
            """)
    List<DsWorkflow> workflows(Long projectCode);
}
