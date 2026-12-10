package com.cryptoneedle.garden.core.crud.ds;

import com.cryptoneedle.garden.common.exception.EntityNotFoundException;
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
 * <p>description: 查询DolphinScheduler数据服务 </p>
 *
 * @author CryptoNeedle
 * @date 2026-12-08
 */
@Service
@Transactional(readOnly = true, rollbackFor = Exception.class, transactionManager = "primaryTransactionManager")
public class SelectDsService {
    
    private final DsProjectRepository dsProjectRepository;
    private final DsWorkflowRepository dsWorkflowRepository;
    private final DsTaskRepository dsTaskRepository;
    private final DsSeatunnelJdbcRepository dsSeatunnelJdbcRepository;
    
    public SelectDsService(DsProjectRepository dsProjectRepository,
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
    public DsProject project(DsProjectKey id) {
        return dsProjectRepository.findById(id).orElse(null);
    }
    
    public DsProject project(Long projectCode) {
        return project(DsProjectKey.builder().projectCode(projectCode).build());
    }
    
    public DsProject projectCheck(DsProjectKey id) throws EntityNotFoundException {
        return dsProjectRepository.findById(id)
                                  .orElseThrow(() -> new EntityNotFoundException("DsProject", id.toString()));
    }
    
    public List<DsProject> projects() {
        return dsProjectRepository.projects();
    }
    
    /**
     * DsWorkflow
     */
    public DsWorkflow workflow(DsWorkflowKey id) {
        return dsWorkflowRepository.findById(id).orElse(null);
    }
    
    public DsWorkflow workflow(Long projectCode, Long workflowCode) {
        return workflow(DsWorkflowKey.builder()
                                     .projectCode(projectCode)
                                     .workflowCode(workflowCode)
                                     .build());
    }
    
    public DsWorkflow workflowCheck(DsWorkflowKey id) throws EntityNotFoundException {
        return dsWorkflowRepository.findById(id)
                                   .orElseThrow(() -> new EntityNotFoundException("DsWorkflow", id.toString()));
    }
    
    public List<DsWorkflow> workflows() {
        return dsWorkflowRepository.workflows();
    }
    
    public List<DsWorkflow> workflows(Long projectCode) {
        return dsWorkflowRepository.workflows(projectCode);
    }
    
    /**
     * DsTask
     */
    public DsTask task(DsTaskKey id) {
        return dsTaskRepository.findById(id).orElse(null);
    }
    
    public DsTask task(Long projectCode, Long workflowCode, Long taskCode) {
        return task(DsTaskKey.builder()
                             .projectCode(projectCode)
                             .workflowCode(workflowCode)
                             .taskCode(taskCode)
                             .build());
    }
    
    public DsTask taskCheck(DsTaskKey id) throws EntityNotFoundException {
        return dsTaskRepository.findById(id)
                               .orElseThrow(() -> new EntityNotFoundException("DsTask", id.toString()));
    }
    
    public List<DsTask> tasks() {
        return dsTaskRepository.tasks();
    }
    
    public List<DsTask> tasks(Long projectCode) {
        return dsTaskRepository.tasks(projectCode);
    }
    
    public List<DsTask> tasks(Long projectCode, Long workflowCode) {
        return dsTaskRepository.tasks(projectCode, workflowCode);
    }
    
    /**
     * DsSeatunnelJdbc
     */
    public DsSeatunnelJdbc seatunnelJdbc(DsTaskKey id) {
        return dsSeatunnelJdbcRepository.findById(id).orElse(null);
    }
    
    public DsSeatunnelJdbc seatunnelJdbc(Long projectCode, Long workflowCode, Long taskCode) {
        return seatunnelJdbc(DsTaskKey.builder()
                                      .projectCode(projectCode)
                                      .workflowCode(workflowCode)
                                      .taskCode(taskCode)
                                      .build());
    }
    
    public List<DsSeatunnelJdbc> seatunnelJdbcs() {
        return dsSeatunnelJdbcRepository.seatunnelJdbcs();
    }
    
    public List<DsSeatunnelJdbc> seatunnelJdbcs(String catalogName) {
        return dsSeatunnelJdbcRepository.seatunnelJdbcs(catalogName);
    }
}
