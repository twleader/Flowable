package com.example.insurance.nb;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.flowable.engine.RepositoryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import static org.junit.jupiter.api.Assertions.*;

class GovernanceTest extends WorkflowLab {
    @Autowired RepositoryService repository;
    @Autowired PlatformTransactionManager transactionManager;

    @Test void oldInstanceRetainsDefinition() throws IOException {
        String xml = new ClassPathResource("processes/simple-nb-underwriting.bpmn20.xml")
                .getContentAsString(StandardCharsets.UTF_8)
                .replace("simpleNbUnderwriting", "trainingRevision");
        repository.createDeployment().name("v1").addString("v1.bpmn20.xml", xml).deploy();
        var old = runtime.startProcessInstanceByKey("trainingRevision", "V-1");
        repository.createDeployment().name("v2")
                .addString("v2.bpmn20.xml", xml.replace("uw_alice", "uw_bob")).deploy();
        var next = runtime.startProcessInstanceByKey("trainingRevision", "V-2");
        var pinned = runtime.startProcessInstanceById(old.getProcessDefinitionId(), "V-3");
        assertNotEquals(old.getProcessDefinitionId(), next.getProcessDefinitionId());
        assertEquals(old.getProcessDefinitionId(), pinned.getProcessDefinitionId());
        assertEquals("uw_alice", task(old.getId(), "uwReviewTask").getAssignee());
        assertEquals("uw_bob", task(next.getId(), "uwReviewTask").getAssignee());
        assertEquals("uw_alice", task(pinned.getId(), "uwReviewTask").getAssignee());
        for (var pi : java.util.List.of(old, next, pinned)) {
            tasks.complete(task(pi.getId(), "uwReviewTask").getId());
        }
    }

    @Test void businessAndEngineRollBackTogether() {
        String id = workflow.submit("TX-1", 7_000_000L, false);
        String original = task(id, "review").getId();
        new TransactionTemplate(transactionManager).executeWithoutResult(tx -> {
            workflow.decide(id, original, UW, "APPROVED");
            assertEquals(1, jobs.createJobQuery().processInstanceId(id).count());
            tx.setRollbackOnly();
        });
        assertEquals(0, db.queryForObject("select count(*) from nb_decision where process_id=?", Integer.class, id));
        assertEquals(0, jobs.createJobQuery().processInstanceId(id).count());
        assertEquals(original, task(id, "review").getId());
        assertNull(task(id, "review").getAssignee());
        decide(id, "review", UW, "REJECTED");
        ended(id, "declined");
    }

    @Test void auditKeepsCurrentValueButDecisionTableKeepsBothActions() {
        String id = workflow.submit("TX-2", 7_000_000L, false);
        decide(id, "review", UW, "NEED_DOCS");
        atHour(12);
        decide(id, "waitDocs", OPS, "RECEIVED");
        atHour(13);
        decide(id, "review", UW, "REJECTED");
        ended(id, "declined");
        assertEquals("REJECTED", history.createHistoricVariableInstanceQuery()
                .processInstanceId(id).variableName("uwDecision").singleResult().getValue());
        assertEquals(java.util.List.of("NEED_DOCS", "REJECTED"), db.queryForList(
                "select decision from nb_decision where process_id=? and step='review' order by recorded_at",
                String.class, id));
    }
}
