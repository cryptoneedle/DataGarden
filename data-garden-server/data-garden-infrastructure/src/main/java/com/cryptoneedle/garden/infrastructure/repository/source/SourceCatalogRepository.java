package com.cryptoneedle.garden.infrastructure.repository.source;

import com.bubbles.engine.data.core.repository.BaseRepository;
import com.cryptoneedle.garden.common.key.source.SourceCatalogKey;
import com.cryptoneedle.garden.infrastructure.entity.source.SourceCatalog;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * <p>description: 数据源-目录-存储 </p>
 *
 * @author CryptoNeedle
 * @date 2025-11-20
 */
@Repository
public interface SourceCatalogRepository extends BaseRepository<SourceCatalog, SourceCatalogKey> {
    
    @Query("""
             FROM SourceCatalog
            WHERE dorisCatalog = :dorisCatalog
            """)
    SourceCatalog catalogByDoris(String dorisCatalog);
    
    @Query("""
             FROM SourceCatalog
            ORDER BY enabled DESC, id.catalogName
            """)
    List<SourceCatalog> catalogs();
    
    @Query("""
             FROM SourceCatalog
            WHERE enabled = TRUE
            ORDER BY enabled DESC, id.catalogName
            """)
    List<SourceCatalog> catalogsEnabled();
    
    @Query("""
             FROM SourceCatalog
            WHERE host = :host
              AND port = :port
            ORDER BY enabled DESC, id.catalogName
            """)
    List<SourceCatalog> catalogsByServer(String host, Integer port);
    
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            UPDATE {h-schema}source_catalog
               SET catalog_name = :newCatalogName
             WHERE catalog_name = :oldCatalogName
            """, nativeQuery = true)
    int renameCatalog(@Param("oldCatalogName") String oldCatalogName,
                      @Param("newCatalogName") String newCatalogName);
}