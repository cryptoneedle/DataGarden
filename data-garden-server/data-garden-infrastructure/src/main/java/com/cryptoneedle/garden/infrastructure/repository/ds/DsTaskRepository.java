package com.cryptoneedle.garden.infrastructure.repository.ds;

import com.bubbles.engine.data.core.repository.BaseRepository;
import com.cryptoneedle.garden.common.key.ds.DsTaskKey;
import com.cryptoneedle.garden.infrastructure.entity.ds.DsTask;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * <p>description: DolphinScheduler-任务-存储 </p>
 *
 * @author CryptoNeedle
 * @date 2026-12-08
 */
@Repository
public interface DsTaskRepository extends BaseRepository<DsTask, DsTaskKey> {
    
    @Query("""
             FROM DsTask
            ORDER BY projectCode, taskType, id.taskCode
            """)
    List<DsTask> tasks();
    
    @Query("""
             FROM DsTask
            WHERE projectCode = :projectCode
            ORDER BY taskType, id.taskCode
            """)
    List<DsTask> tasks(Long projectCode);
}
