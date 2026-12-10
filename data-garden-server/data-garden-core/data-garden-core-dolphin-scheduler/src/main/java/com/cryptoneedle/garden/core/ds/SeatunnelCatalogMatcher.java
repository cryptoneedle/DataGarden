package com.cryptoneedle.garden.core.ds;

import com.cryptoneedle.garden.infrastructure.entity.ds.DsSeatunnelJdbc;
import com.cryptoneedle.garden.infrastructure.entity.source.SourceCatalog;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;

import java.util.Objects;

/**
 * <p>description: Seatunnel JDBC与source_catalog匹配工具 </p>
 *
 * @author CryptoNeedle
 * @date 2026-12-09
 */
public final class SeatunnelCatalogMatcher {
    
    private SeatunnelCatalogMatcher() {
    }
    
    /**
     * 生成source_catalog目录名：host:port:database_type:connect_type:username
     */
    public static String catalogName(DsSeatunnelJdbc row) {
        return String.join(":",
                StringUtils.defaultString(row.getHost()),
                row.getPort() == null ? "" : row.getPort().toString(),
                StringUtils.defaultString(row.getDatabaseType()),
                StringUtils.defaultString(row.getConnectType()),
                StringUtils.defaultString(row.getUsername()));
    }
    
    /**
     * 按连接信息匹配source_catalog。
     * route和密码不参与匹配。
     */
    public static boolean matches(SourceCatalog catalog, DsSeatunnelJdbc row) {
        return Strings.CI.equals(catalog.getHost(), row.getHost())
                && Objects.equals(catalog.getPort(), row.getPort())
                && Strings.CI.equals(catalog.getDatabaseType(), row.getDatabaseType())
                && Strings.CI.equals(catalog.getConnectType(), row.getConnectType())
                && Strings.CI.equals(catalog.getUsername(), row.getUsername());
    }
}
