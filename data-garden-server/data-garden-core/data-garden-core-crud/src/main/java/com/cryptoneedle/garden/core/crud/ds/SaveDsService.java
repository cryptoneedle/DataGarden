package com.cryptoneedle.garden.core.crud.ds;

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
 * <p>description: 保存DolphinScheduler数据服务 </p>
 *
 * @author CryptoNeedle
 * @date 2026-12-08
 */
@Service
@Transactional(rollbackFor = Exception.class, transactionManager = "primaryTransactionManager")
public class SaveDsService {
    
    private final DsProjectRepository dsProjectRepository;
    private final DsWorkflowRepository dsWorkflowRepository;
    private final DsTaskRepository dsTaskRepository;
    private final DsSeatunnelJdbcRepository dsSeatunnelJdbcRepository;
    
    public SaveDsService(DsProjectRepository dsProjectRepository,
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
    public void project(DsProject entity) {
        dsProjectRepository.save(entity);
    }
    
    public void projects(List<DsProject> list) {
        dsProjectRepository.saveAll(list);
    }
    
    /**
     * DsWorkflow
     */
    public void workflow(DsWorkflow entity) {
        dsWorkflowRepository.save(entity);
    }
    
    public void workflows(List<DsWorkflow> list) {
        dsWorkflowRepository.saveAll(list);
    }
    
    /**
     * DsTask
     */
    public void task(DsTask entity) {
        dsTaskRepository.save(entity);
    }
    
    public void tasks(List<DsTask> list) {
        dsTaskRepository.saveAll(list);
    }
    
    /**
     * DsSeatunnelJdbc
     */
    public void seatunnelJdbc(DsSeatunnelJdbc entity) {
        dsSeatunnelJdbcRepository.save(entity);
    }
    
    public void seatunnelJdbcs(List<DsSeatunnelJdbc> list) {
        dsSeatunnelJdbcRepository.saveAll(list);
    }
}
