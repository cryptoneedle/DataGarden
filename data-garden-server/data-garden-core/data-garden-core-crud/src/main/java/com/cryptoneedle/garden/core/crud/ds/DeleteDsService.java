package com.cryptoneedle.garden.core.crud.ds;

import com.cryptoneedle.garden.common.key.ds.DsProjectKey;
import com.cryptoneedle.garden.common.key.ds.DsTaskKey;
import com.cryptoneedle.garden.common.key.ds.DsWorkflowKey;
import com.cryptoneedle.garden.infrastructure.entity.ds.DsProject;
import com.cryptoneedle.garden.infrastructure.entity.ds.DsSeatunnelJdbc;
import com.cryptoneedle.garden.infrastructure.entity.ds.DsTask;
import com.cryptoneedle.garden.infrastructure.entity.ds.DsWorkflow;
import com.cryptoneedle.garden.infrastructure.repository.ds.DsProjectRepository;
import com.cryptoneedle.garden.infrastructure.repository.ds.DsSeatunnelJdbcRepository;
import com.cryptoneedle.garden.infrastructure.repository.ds.DsTaskRepository;
import com.cryptoneedle.garden.infrastructure.repository.ds.DsWorkflowRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * <p>description: 删除DolphinScheduler数据服务 </p>
 *
 * @author CryptoNeedle
 * @date 2026-12-08
 */
@Service
@Transactional(rollbackFor = Exception.class, transactionManager = "primaryTransactionManager")
public class DeleteDsService {
    
    private final DsProjectRepository dsProjectRepository;
    private final DsWorkflowRepository dsWorkflowRepository;
    private final DsTaskRepository dsTaskRepository;
    private final DsSeatunnelJdbcRepository dsSeatunnelJdbcRepository;
    
    public DeleteDsService(DsProjectRepository dsProjectRepository,
                           DsWorkflowRepository dsWorkflowRepository,
                           DsTaskRepository dsTaskRepository,
                           DsSeatunnelJdbcRepository dsSeatunnelJdbcRepository) {
        this.dsProjectRepository = dsProjectRepository;
        this.dsWorkflowRepository = dsWorkflowRepository;
        this.dsTaskRepository = dsTaskRepository;
        this.dsSeatunnelJdbcRepository = dsSeatunnelJdbcRepository;
    }
    
    /**
     * DsProject
     */
    public void project(DsProjectKey key) {
        dsProjectRepository.deleteById(key);
    }
    
    public void project(DsProject entity) {
        dsProjectRepository.delete(entity);
    }
    
    public void projects(List<DsProject> list) {
        dsProjectRepository.deleteAll(list);
    }
    
    /**
     * DsWorkflow
     */
    public void workflow(DsWorkflowKey key) {
        dsWorkflowRepository.deleteById(key);
    }
    
    public void workflow(DsWorkflow entity) {
        dsWorkflowRepository.delete(entity);
    }
    
    public void workflows(List<DsWorkflow> list) {
        dsWorkflowRepository.deleteAll(list);
    }
    
    /**
     * DsTask
     */
    public void task(DsTaskKey key) {
        dsTaskRepository.deleteById(key);
    }
    
    public void task(DsTask entity) {
        dsTaskRepository.delete(entity);
    }
    
    public void tasks(List<DsTask> list) {
        dsTaskRepository.deleteAll(list);
    }
    
    /**
     * DsSeatunnelJdbc
     */
    public void seatunnelJdbc(DsTaskKey key) {
        dsSeatunnelJdbcRepository.deleteById(key);
    }
    
    public void seatunnelJdbc(DsSeatunnelJdbc entity) {
        dsSeatunnelJdbcRepository.delete(entity);
    }
    
    public void seatunnelJdbcs(List<DsSeatunnelJdbc> list) {
        dsSeatunnelJdbcRepository.deleteAll(list);
    }
}
