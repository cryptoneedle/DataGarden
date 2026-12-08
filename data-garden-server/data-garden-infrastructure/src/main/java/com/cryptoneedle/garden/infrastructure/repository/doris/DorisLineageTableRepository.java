package com.cryptoneedle.garden.infrastructure.repository.doris;

import com.bubbles.engine.data.core.repository.BaseRepository;
import com.cryptoneedle.garden.common.key.doris.DorisLineageTableKey;
import com.cryptoneedle.garden.infrastructure.entity.doris.DorisLineageTable;
import org.springframework.stereotype.Repository;

/**
 * <p>description: DORIS-血缘-表-存储 </p>
 *
 * @author CryptoNeedle
 * @date 2026-05-26
 */
@Repository
public interface DorisLineageTableRepository extends BaseRepository<DorisLineageTable, DorisLineageTableKey> {
}
