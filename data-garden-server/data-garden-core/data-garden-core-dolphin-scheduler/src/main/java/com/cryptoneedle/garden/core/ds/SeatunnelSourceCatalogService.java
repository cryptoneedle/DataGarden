package com.cryptoneedle.garden.core.ds;

import com.cryptoneedle.garden.core.crud.source.AddSourceService;
import com.cryptoneedle.garden.core.crud.source.SelectSourceService;
import com.cryptoneedle.garden.infrastructure.entity.source.SourceCatalog;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * <p>description: Seatunnel-source_catalog目录创建服务 </p>
 *
 * @author CryptoNeedle
 * @date 2026-12-09
 */
@Slf4j
@Service
public class SeatunnelSourceCatalogService {
    
    private final AddSourceService add;
    private final SelectSourceService select;
    
    public SeatunnelSourceCatalogService(AddSourceService add, SelectSourceService select) {
        this.add = add;
        this.select = select;
    }
    
    /**
     * 幂等创建目录。使用独立事务，确保并发同步时目录先提交再被其他事务读取。
     *
     * @param candidate 待创建目录
     * @return 已存在或新建的目录
     */
    @Transactional(rollbackFor = Exception.class,
            transactionManager = "primaryTransactionManager",
            propagation = Propagation.REQUIRES_NEW)
    public SourceCatalog ensure(SourceCatalog candidate) {
        String catalogName = candidate.getId().getCatalogName();
        SourceCatalog existing = select.catalog(candidate.getId());
        if (existing != null) {
            log.info("[sync] source_catalog已存在，复用: {}", catalogName);
            return existing;
        }
        
        add.catalog(candidate);
        log.info("[sync] source_catalog创建成功: {}", catalogName);
        return candidate;
    }
}
