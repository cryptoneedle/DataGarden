package com.cryptoneedle.garden.infrastructure.repository.doris;

import com.bubbles.engine.data.core.repository.BaseRepository;
import com.cryptoneedle.garden.common.key.doris.DorisLineageColumnKey;
import com.cryptoneedle.garden.infrastructure.entity.doris.DorisLineageColumn;
import org.springframework.stereotype.Repository;

/**
 * <p>description: DORIS-血缘-列-存储 </p>
 *
 * @author CryptoNeedle
 * @date 2026-05-26
 */
@Repository
public interface DorisLineageColumnRepository extends BaseRepository<DorisLineageColumn, DorisLineageColumnKey> {
}
