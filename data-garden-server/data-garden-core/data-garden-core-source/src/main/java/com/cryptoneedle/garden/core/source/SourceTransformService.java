package com.cryptoneedle.garden.core.source;

import cn.hutool.v7.extra.pinyin.PinyinUtil;
import com.cryptoneedle.garden.common.PinYinUtil;
import com.cryptoneedle.garden.core.crud.*;
import com.cryptoneedle.garden.infrastructure.entity.source.SourceCatalog;
import com.cryptoneedle.garden.infrastructure.entity.source.SourceColumn;
import com.cryptoneedle.garden.infrastructure.entity.source.SourceDatabase;
import com.cryptoneedle.garden.infrastructure.entity.source.SourceTable;
import com.cryptoneedle.garden.spi.DataSourceProvider;
import com.cryptoneedle.garden.spi.DataSourceSpiLoader;
import com.hankcs.hanlp.HanLP;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * <p>description:  </p>
 *
 * @author CryptoNeedle
 * @date 2026-01-21
 */
@Slf4j
@Service
@Transactional(rollbackFor = Exception.class, transactionManager = "primaryTransactionManager")
public class SourceTransformService {
    
    public final SourceTransformService service;
    public final AddService add;
    public final SelectService select;
    public final SaveService save;
    public final DeleteService delete;
    public final PatchService patch;
    
    
    public SourceTransformService(@Lazy SourceTransformService sourceTransformService,
                                  AddService addService,
                                  SelectService selectService,
                                  SaveService saveService,
                                  DeleteService deleteService,
                                  PatchService patchService) {
        this.service = sourceTransformService;
        this.add = addService;
        this.select = selectService;
        this.save = saveService;
        this.delete = deleteService;
        this.patch = patchService;
    }
    
    public void transTable(SourceCatalog catalog, SourceDatabase database, SourceTable table) {
        log.info("[sync] TransTable");
        List<SourceTable> tables;
        if (database == null) {
            tables = select.source.tables(catalog.getId().getCatalogName());
        } else {
            if (table == null) {
                tables = select.source.tables(database.getId().getCatalogName(), database != null ?
                                                                                 database.getId().getDatabaseName() :
                                                                                 null);
            } else {
                tables = List.of(select.source.table(table.getId()));
            }
        }
        
        String ods = select.config.dorisTablePrefixOds();
        String odsSuffix = select.config.dorisTableSuffixOds();
        for (SourceTable sourceTable : tables) {
            if (!sourceTable.getTransTableLocked()) {
                String transTableName = StringUtils.lowerCase("%s_%s_%s_%s".formatted(ods, sourceTable.getSystemCode(), sourceTable.getId()
                                                                                                                                     .getTableName(), odsSuffix));
                transTableName = PinYinUtil.convertChinese(transTableName);
                sourceTable.setTransTableName(transTableName);
            }
            if (!sourceTable.getTransCommentLocked()) {
                sourceTable.setTransComment(sourceTable.getComment());
            }
            sourceTable.setTransBucketNum("AUTO");
        }
        save.source.tables(tables);
        
        for (SourceTable sourceTable : tables) {
            DataSourceProvider provider = DataSourceSpiLoader.getProvider(catalog.getDatabaseType());
            service.transColumns(sourceTable, provider);
        }
        log.info("[sync] TransTable Finish");
    }
    
    public void transColumns(SourceDatabase sourceDatabase, DataSourceProvider provider) {
        List<SourceColumn> columns = select.source.columns(sourceDatabase.getId().getCatalogName(), sourceDatabase.getId()
                                                                                                            .getDatabaseName());
        for (SourceColumn column : columns) {
            column.setDorisCatalog(sourceDatabase.getDorisCatalog());
            column.setSystemCode(sourceDatabase.getSystemCode());
            
            if (provider != null) {
                provider.transform(column);
            }
            
            column.setTransDataTypeFormat(column.transFullDataType());
            
            if (!column.getTransColumnLocked()) {
                String columnName = column.getId().getColumnName();
                // 去除开头_
                String transformColumnName = Strings.CI.removeStart(columnName, "_");
                // 去除结尾_
                transformColumnName = Strings.CI.removeEnd(transformColumnName, "_");
                // 去除连续_
                transformColumnName = transformColumnName.replaceAll("_{2,}", "_");
                // 小写
                transformColumnName = StringUtils.lowerCase(transformColumnName);
                // 中文转换
                transformColumnName = PinYinUtil.convertChinese(transformColumnName);
                column.setTransColumnName(transformColumnName);
            }
            
            if (!column.getTransCommentLocked()) {
                column.setTransComment(column.getComment());
            }
            if (column.getTransComment() == null) {
                column.setTransComment("");
            }
        }
        log.info("[sync] TransColumns Save");
        save.source.columns(columns);
        log.info("[sync] TransColumns Finish");
    }
    
    public void transColumns(SourceTable sourceTable, DataSourceProvider provider) {
        log.info("[sync] TransColumn");
        List<SourceColumn> columns = select.source.columns(sourceTable.getId().getCatalogName(), sourceTable.getId()
                                                                                                            .getDatabaseName(), sourceTable.getId()
                                                                                                                                           .getTableName());
        for (SourceColumn column : columns) {
            column.setDorisCatalog(sourceTable.getDorisCatalog());
            column.setSystemCode(sourceTable.getSystemCode());
            
            column.setTransTableName(sourceTable.getTransTableName());
            if (provider != null) {
                provider.transform(column);
            }
            
            column.setTransDataTypeFormat(column.transFullDataType());
            
            if (!column.getTransColumnLocked()) {
                String columnName = column.getId().getColumnName();
                // 去除开头_
                String transformColumnName = Strings.CI.removeStart(columnName, "_");
                // 去除结尾_
                transformColumnName = Strings.CI.removeEnd(transformColumnName, "_");
                // 去除连续_
                transformColumnName = transformColumnName.replaceAll("_{2,}", "_");
                // 小写
                transformColumnName = StringUtils.lowerCase(transformColumnName);
                // 中文转换
                transformColumnName = PinYinUtil.convertChinese(transformColumnName);
                column.setTransColumnName(transformColumnName);
            }
            
            if (!column.getTransCommentLocked()) {
                column.setTransComment(column.getComment());
            }
            if (column.getTransComment() == null) {
                column.setTransComment("");
            }
        }
        save.source.columns(columns);
    }
}