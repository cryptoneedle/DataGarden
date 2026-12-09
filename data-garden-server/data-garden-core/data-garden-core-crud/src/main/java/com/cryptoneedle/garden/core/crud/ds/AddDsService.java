package com.cryptoneedle.garden.core.crud.ds;

import com.cryptoneedle.garden.infrastructure.entity.ds.DsProject;
import com.cryptoneedle.garden.infrastructure.entity.ds.DsSeatunnelJdbc;
import com.cryptoneedle.garden.infrastructure.entity.ds.DsTask;
import com.cryptoneedle.garden.infrastructure.entity.ds.DsWorkflow;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * <p>description: 新增DolphinScheduler数据服务 </p>
 *
 * @author CryptoNeedle
 * @date 2026-12-08
 */
@Service
@Transactional(rollbackFor = Exception.class, transactionManager = "primaryTransactionManager")
public class AddDsService {
    
    private final SaveDsService save;
    
    public AddDsService(SaveDsService saveDsService) {
        this.save = saveDsService;
    }
    
    /**
     * DsProject
     */
    public void project(DsProject entity) {
        save.project(entity);
    }
    
    public void projects(List<DsProject> list) {
        save.projects(list);
    }
    
    /**
     * DsWorkflow
     */
    public void workflow(DsWorkflow entity) {
        save.workflow(entity);
    }
    
    public void workflows(List<DsWorkflow> list) {
        save.workflows(list);
    }
    
    /**
     * DsTask
     */
    public void task(DsTask entity) {
        save.task(entity);
    }
    
    public void tasks(List<DsTask> list) {
        save.tasks(list);
    }
    
    /**
     * DsSeatunnelJdbc
     */
    public void seatunnelJdbc(DsSeatunnelJdbc entity) {
        save.seatunnelJdbc(entity);
    }
    
    public void seatunnelJdbcs(List<DsSeatunnelJdbc> list) {
        save.seatunnelJdbcs(list);
    }
}
