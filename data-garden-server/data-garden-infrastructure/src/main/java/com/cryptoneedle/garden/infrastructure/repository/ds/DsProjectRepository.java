package com.cryptoneedle.garden.infrastructure.repository.ds;

import com.bubbles.engine.data.core.repository.BaseRepository;
import com.cryptoneedle.garden.common.key.ds.DsProjectKey;
import com.cryptoneedle.garden.infrastructure.entity.ds.DsProject;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * <p>description: DolphinScheduler-项目-存储 </p>
 *
 * @author CryptoNeedle
 * @date 2026-12-08
 */
@Repository
public interface DsProjectRepository extends BaseRepository<DsProject, DsProjectKey> {
    
    @Query("""
             FROM DsProject
            ORDER BY id.projectCode
            """)
    List<DsProject> projects();
}
