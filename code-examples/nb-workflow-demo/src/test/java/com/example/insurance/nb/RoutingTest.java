package com.example.insurance.nb;

import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.dao.DuplicateKeyException;
import com.example.insurance.nb.NewBusinessWorkflow.Actor;

import static org.junit.jupiter.api.Assertions.*;

class RoutingTest extends WorkflowLab {
    @ParameterizedTest
    @CsvSource({"4999999,false,STP", "5000000,false,STP", "5000000,true,MANUAL",
            "5000001,false,MANUAL", "19999999,false,MANUAL", "20000000,false,DUAL",
            "20000001,true,DUAL"})
    void threshold(long amount, boolean flagged, String route) {
        assertEquals(route, NewBusinessWorkflow.route(amount, flagged));
    }

    @Test void invalidInputDoesNotStart() {
        assertThrows(IllegalArgumentException.class, () -> workflow.submit("I-1", 10L, null));
        assertThrows(IllegalArgumentException.class, () -> workflow.submit("I-1", 0L, false));
        assertEquals(0, db.queryForObject("select count(*) from nb_case where application_no='I-1'", Integer.class));
    }

    @Test void duplicateSubmission() {
        String id = workflow.submit("D-1", 5_000_001L, false);
        assertThrows(DuplicateKeyException.class, () -> workflow.submit("D-1", 1L, false));
        assertEquals(1, runtime.createProcessInstanceQuery().processInstanceBusinessKey("D-1").count());
        decide(id, "review", UW, "REJECTED");
        ended(id, "declined");
    }

    @Test void parallelJoinAndCountersign() {
        String id = workflow.submit("P-1", 20_000_000L, false);
        assertEquals(2, tasks.createTaskQuery().processInstanceId(id).count());
        decide(id, "financial", new Actor("yu", Set.of("fin")), "CONCERN");
        assertEquals(0, tasks.createTaskQuery().processInstanceId(id).taskDefinitionKey("review").count());
        decide(id, "medical", new Actor("wu", Set.of("med")), "CLEAR");
        assertEquals("CONCERN", runtime.getVariable(id, "financialOpinion"));
        assertEquals("CLEAR", runtime.getVariable(id, "medicalOpinion"));
        decide(id, "review", UW, "APPROVED");
        assertThrows(SecurityException.class, () -> decide(id, "chief", UW, "APPROVED"));
        assertNull(task(id, "chief").getAssignee());
        decide(id, "chief", CHIEF, "APPROVED");
        execute(id);
        ended(id, "issued");
    }

    @Test void escalationCanBeDeclined() {
        String id = workflow.submit("P-2", 10_000_000L, false);
        decide(id, "review", UW, "ESCALATE");
        decide(id, "chief", CHIEF, "REJECTED");
        ended(id, "declined");
    }

    @Test void rejectsWrongRoleBadCodeAndStaleRequest() {
        String id = workflow.submit("R-1", 3_000_000L, true);
        String taskId = task(id, "review").getId();
        assertThrows(SecurityException.class, () -> workflow.decide(id, taskId, OPS, "APPROVED"));
        assertThrows(IllegalArgumentException.class, () -> workflow.decide(id, taskId, UW, "APRROVED"));
        workflow.decide(id, taskId, UW, "REJECTED");
        assertThrows(IllegalStateException.class, () -> workflow.decide(id, taskId, UW, "APPROVED"));
        ended(id, "declined");
    }

    @Test void unknownCodeCannotIssueEvenIfCallerBypassesService() {
        String id = workflow.submit("R-2", 8_000_000L, false);
        tasks.complete(task(id, "review").getId(), Map.of("uwDecision", "LEGACY"));
        task(id, "hold");
        assertEquals(0, jobs.createJobQuery().processInstanceId(id).count());
        assertNull(core.lookup("R-2:ISSUE:1"));
    }
}
