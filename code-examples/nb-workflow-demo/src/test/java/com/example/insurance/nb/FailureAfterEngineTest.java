package com.example.insurance.nb;

import com.example.insurance.nb.security.CaseDesk;
import org.flowable.engine.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.Set;
import org.springframework.transaction.TransactionDefinition;
import static org.junit.jupiter.api.Assertions.*;

@ActiveProfiles("demo")
@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:tx_probe","flowable.async-executor-activate=false"})
class FailureAfterEngineTest {
    @Autowired CaseDesk desk;
    @Autowired MockHttpServletRequest request;
    @Autowired NewBusinessWorkflow workflow;
    @Autowired TaskService tasks;
    @Autowired RuntimeService runtime;
    @Autowired HistoryService history;
    @Autowired ManagementService jobs;
    @Autowired JdbcTemplate db;
    @Autowired PlatformTransactionManager tm;

    @Test
    // 實驗一，只讓後面的 SQL 失敗。
    void scopeInsertFailsAfterStart() {
        db.execute("alter table nb_scope add constraint block_test_amount check(amount <> 8200000)");
        request.addHeader("X-Demo-User","amy");
        var error=assertThrows(DataIntegrityViolationException.class, ()->desk.start(new CaseDesk.Application("TX-1",8200000L,true)));
        assertTrue(error.getMostSpecificCause().getMessage().contains("BLOCK_TEST_AMOUNT"));
        assertEquals(0,db.queryForObject("select count(*) from nb_case where application_no='TX-1'",Integer.class));
        assertEquals(0,db.queryForObject("select count(*) from nb_scope where amount=8200000",Integer.class));
        assertEquals(0,runtime.createProcessInstanceQuery().processInstanceBusinessKey("TX-1").count());
        assertEquals(0,history.createHistoricProcessInstanceQuery().processInstanceBusinessKey("TX-1").count());
        assertEquals(0,tasks.createTaskQuery().processInstanceBusinessKey("TX-1").count());
    }

    private void approve(String id,String tid){
        workflow.decide(id,tid,new NewBusinessWorkflow.Actor("ben",Set.of("uw")),"APPROVED");
        assertEquals(0,tasks.createTaskQuery().processInstanceId(id).count());
        assertEquals(1,jobs.createJobQuery().processInstanceId(id).count());
        assertEquals(1,decisions(id));
    }

    private int decisions(String id){
        return db.queryForObject("select count(*) from nb_decision where process_id=?",Integer.class,id);
    }

    private void failAfterApproval(String id){
        db.update("insert into nb_scope(process_id,branch,amount,started_by) values(?,NULL,8100000,'amy')",id);
    }

    @Test
    void approvalWithinTransaction() {
        var id=workflow.submit("TX-2",8100000L,true);
        var tid=tasks.createTaskQuery().processInstanceId(id).singleResult().getId();
        assertThrows(DataIntegrityViolationException.class, ()->new TransactionTemplate(tm).executeWithoutResult(tx->{
            approve(id,tid);
            failAfterApproval(id);
        }));
        var original=tasks.createTaskQuery().processInstanceId(id).singleResult();
        assertEquals(tid,original.getId());
        assertNull(original.getAssignee());
        assertEquals(0,jobs.createJobQuery().processInstanceId(id).count());
        assertEquals(0,decisions(id));
    }

    @Test
    void approvalCommitsSeparately() {
        var id=workflow.submit("TX-3",8100000L,true);
        var tid=tasks.createTaskQuery().processInstanceId(id).singleResult().getId();
        approve(id,tid);
        assertThrows(DataIntegrityViolationException.class, ()->failAfterApproval(id));
        assertEquals(0,tasks.createTaskQuery().processInstanceId(id).count());
        assertEquals(1,jobs.createJobQuery().processInstanceId(id).count());
        assertEquals(1,decisions(id));
    }

    @Test
    void requiresNewSurvivesOuterRollback() {
        var nested = new TransactionTemplate(tm);
        nested.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        new TransactionTemplate(tm).executeWithoutResult(outer -> {
            workflow.submit("TX-4",8100000L,true);
            // 兩件獨立案件，不互相讀取尚未提交的資料。
            nested.executeWithoutResult(inner -> workflow.submit("TX-5",8100000L,true));
            outer.setRollbackOnly();
        });
        assertEquals(0,tasks.createTaskQuery().processInstanceBusinessKey("TX-4").count());
        assertEquals(1,tasks.createTaskQuery().processInstanceBusinessKey("TX-5").count());
    }
}
