package com.cryptoneedle.garden.core.source;

import com.cryptoneedle.garden.infrastructure.repository.ds.DsSeatunnelJdbcRepository;
import com.cryptoneedle.garden.infrastructure.repository.source.SourceCatalogRepository;
import com.cryptoneedle.garden.infrastructure.repository.source.SourceColumnRepository;
import com.cryptoneedle.garden.infrastructure.repository.source.SourceDatabaseRepository;
import com.cryptoneedle.garden.infrastructure.repository.source.SourceDimensionRepository;
import com.cryptoneedle.garden.infrastructure.repository.source.SourceTableRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * <p>description: 数据源目录改名服务 </p>
 *
 * @author CryptoNeedle
 * @date 2026-12-09
 */
@Slf4j
@Service
@Transactional(rollbackFor = Exception.class, transactionManager = "primaryTransactionManager")
public class SourceCatalogRenameService {
    
    private final SourceCatalogRepository sourceCatalogRepository;
    private final SourceDatabaseRepository sourceDatabaseRepository;
    private final SourceTableRepository sourceTableRepository;
    private final SourceColumnRepository sourceColumnRepository;
    private final SourceDimensionRepository sourceDimensionRepository;
    private final DsSeatunnelJdbcRepository dsSeatunnelJdbcRepository;
    
    public SourceCatalogRenameService(SourceCatalogRepository sourceCatalogRepository,
                                      SourceDatabaseRepository sourceDatabaseRepository,
                                      SourceTableRepository sourceTableRepository,
                                      SourceColumnRepository sourceColumnRepository,
                                      SourceDimensionRepository sourceDimensionRepository,
                                      DsSeatunnelJdbcRepository dsSeatunnelJdbcRepository) {
        this.sourceCatalogRepository = sourceCatalogRepository;
        this.sourceDatabaseRepository = sourceDatabaseRepository;
        this.sourceTableRepository = sourceTableRepository;
        this.sourceColumnRepository = sourceColumnRepository;
        this.sourceDimensionRepository = sourceDimensionRepository;
        this.dsSeatunnelJdbcRepository = dsSeatunnelJdbcRepository;
    }
    
    /**
     * 级联修改目录名。source_catalog及其子表、ds_seatunnel_jdbc使用同一事务更新。
     *
     * @param oldCatalogName 旧目录名
     * @param newCatalogName 新目录名
     */
    public void rename(String oldCatalogName, String newCatalogName) {
        // SQL中使用Hibernate {h-schema}占位符，确保与hibernate.default_schema保持一致
        int catalogNum = sourceCatalogRepository.renameCatalog(oldCatalogName, newCatalogName);
        int databaseNum = sourceDatabaseRepository.renameCatalog(oldCatalogName, newCatalogName);
        int tableNum = sourceTableRepository.renameCatalog(oldCatalogName, newCatalogName);
        int columnNum = sourceColumnRepository.renameCatalog(oldCatalogName, newCatalogName);
        int dimensionNum = sourceDimensionRepository.renameCatalog(oldCatalogName, newCatalogName);
        int seatunnelNum = dsSeatunnelJdbcRepository.renameCatalog(oldCatalogName, newCatalogName);
        log.info("[rename] 数据源目录改名完成: {} -> {}, catalog={}, database={}, table={}, column={}, dimension={}, seatunnel={}",
                oldCatalogName, newCatalogName, catalogNum, databaseNum, tableNum, columnNum, dimensionNum, seatunnelNum);
    }
}
