package com.cryptoneedle.garden;

import com.cryptoneedle.garden.common.key.source.SourceCatalogKey;
import com.cryptoneedle.garden.core.ds.SeatunnelCatalogMatcher;
import com.cryptoneedle.garden.infrastructure.entity.ds.DsSeatunnelJdbc;
import com.cryptoneedle.garden.infrastructure.entity.source.SourceCatalog;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * <p>description: Seatunnel-source_catalog匹配测试 </p>
 *
 * @author CryptoNeedle
 * @date 2026-12-09
 */
class SeatunnelCatalogMatcherTest {
    
    @Test
    @DisplayName("按指定格式生成catalog_name，不包含route")
    void generateCatalogName() {
        DsSeatunnelJdbc row = row("10.212.30.71", 1521, "ORACLE", "SID", "prd", "HU_SJH", "old-password");
        
        assertEquals("10.212.30.71:1521:ORACLE:SID:HU_SJH", SeatunnelCatalogMatcher.catalogName(row));
    }
    
    @Test
    @DisplayName("达梦：生成catalog_name并匹配")
    void matchDameng() {
        DsSeatunnelJdbc row = row("10.212.0.44", 5236, "DM", "DIRECT", "ZHGLJCSJ_DJX", "SYSDBA", "pwd");
        
        assertEquals("10.212.0.44:5236:DM:DIRECT:SYSDBA", SeatunnelCatalogMatcher.catalogName(row));
        
        SourceCatalog catalog = catalog("达梦", "10.212.0.44", 5236, "DM", "DIRECT", "OTHER_SCHEMA", "SYSDBA", "pwd");
        assertTrue(SeatunnelCatalogMatcher.matches(catalog, row));
    }
    
    @Test
    @DisplayName("连接信息一致时匹配")
    void matchSameConnection() {
        DsSeatunnelJdbc row = row("10.212.30.71", 1521, "ORACLE", "SID", "prd", "HU_SJH", "new-password");
        SourceCatalog catalog = catalog("MES", "10.212.30.71", 1521, "ORACLE", "SID", "prd", "HU_SJH", "old-password");
        
        assertTrue(SeatunnelCatalogMatcher.matches(catalog, row));
    }
    
    @Test
    @DisplayName("route不同不影响匹配")
    void routeIgnored() {
        DsSeatunnelJdbc row = row("10.212.9.17", 3306, "MYSQL", "DIRECT", "hap_cbs_hhht", "dl_ingest", "pwd");
        SourceCatalog catalog = catalog("智能巡检", "10.212.9.17", 3306, "MYSQL", "DIRECT", null, "dl_ingest", "pwd");
        
        assertTrue(SeatunnelCatalogMatcher.matches(catalog, row));
    }
    
    @Test
    @DisplayName("用户名不同不匹配")
    void usernameMustMatch() {
        DsSeatunnelJdbc row = row("10.212.30.81", 1521, "ORACLE", "SID", "HUSHLIMS", "other_user", "pwd");
        SourceCatalog catalog = catalog("LIMS", "10.212.30.81", 1521, "ORACLE", "SID", "HUSHLIMS", "limsquery", "pwd");
        
        assertFalse(SeatunnelCatalogMatcher.matches(catalog, row));
    }
    
    @Test
    @DisplayName("密码不同不影响匹配")
    void passwordIgnored() {
        DsSeatunnelJdbc row = row("10.30.34.42", 13306, "MYSQL", "DIRECT", "seai_db", "readonly_user", "new");
        SourceCatalog catalog = catalog("动设备", "10.30.34.42", 13306, "MYSQL", "DIRECT", "seai_db", "readonly_user", "old");
        
        assertTrue(SeatunnelCatalogMatcher.matches(catalog, row));
    }
    
    private DsSeatunnelJdbc row(String host,
                                Integer port,
                                String databaseType,
                                String connectType,
                                String route,
                                String username,
                                String password) {
        return DsSeatunnelJdbc.builder()
                              .host(host)
                              .port(port)
                              .databaseType(databaseType)
                              .connectType(connectType)
                              .route(route)
                              .username(username)
                              .password(password)
                              .build();
    }
    
    private SourceCatalog catalog(String catalogName,
                                  String host,
                                  Integer port,
                                  String databaseType,
                                  String connectType,
                                  String route,
                                  String username,
                                  String password) {
        return SourceCatalog.builder()
                            .id(SourceCatalogKey.builder().catalogName(catalogName).build())
                            .host(host)
                            .port(port)
                            .databaseType(databaseType)
                            .connectType(connectType)
                            .route(route)
                            .username(username)
                            .password(password)
                            .build();
    }
}
