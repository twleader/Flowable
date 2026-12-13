package com.example.insurance.nb;

import java.util.Date;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class IssueTest extends WorkflowLab {
    @Test void stpSchedulesBeforeItIssues() {
        String id = workflow.submit("S-1", 5_000_000L, false);
        assertEquals(0, tasks.createTaskQuery().processInstanceId(id).count());
        assertEquals(1, jobs.createJobQuery().processInstanceId(id).count());
        assertEquals(1, runtime.createProcessInstanceQuery().processInstanceId(id).count());
        assertNull(core.lookup("S-1:ISSUE:1"));
        execute(id);
        ended(id, "issued");
    }

    @Test void explicitRefusalNeedsConfirmation() {
        String id = workflow.submit("S-2", 500L, false);
        core.refuse("S-2:ISSUE:1");
        execute(id);
        assertEquals(0, jobs.createTimerJobQuery().processInstanceId(id).count());
        decide(id, "reconcile", OPS, "CONFIRMED_NO_POLICY");
        ended(id, "notIssued");
    }

    @Test void lostReplyUsesSamePolicy() {
        String id = workflow.submit("S-3", 7_000_000L, false);
        decide(id, "review", UW, "APPROVED");
        core.loseReplyOnce("S-3:ISSUE:1");
        assertThrows(RuntimeException.class, () -> execute(id));
        String created = core.lookup("S-3:ISSUE:1");
        assertNotNull(created);
        assertNull(db.queryForObject("select policy_no from nb_case where process_id=?", String.class, id));
        assertEquals(0, tasks.createTaskQuery().processInstanceId(id).count());
        runRetry(id, 1);
        ended(id, "issued");
        assertEquals(created, core.lookup("S-3:ISSUE:1"));
    }

    private void runRetry(String id, int minute) {
        var timer = jobs.createTimerJobQuery().processInstanceId(id).singleResult();
        assertNotNull(timer);
        assertEquals(3 - minute, timer.getRetries());
        Date due = Date.from(T0.plusSeconds(60L * minute));
        assertEquals(due.toInstant(), timer.getDuedate().toInstant());
        engine.getClock().setCurrentTime(due);
        jobs.executeJob(jobs.moveTimerToExecutableJob(timer.getId()).getId());
    }

    @Test void deadLetterAndControlledReplay() {
        String id = workflow.submit("S-4", 1_000_000L, false);
        String key = "S-4:ISSUE:1";
        core.loseReplyOnce(key);
        assertThrows(RuntimeException.class, () -> execute(id));
        String firstPolicy = core.lookup(key);
        assertNotNull(firstPolicy);
        core.loseReplyOnce(key);
        assertThrows(RuntimeException.class, () -> runRetry(id, 1));
        core.loseReplyOnce(key);
        assertThrows(RuntimeException.class, () -> runRetry(id, 2));
        var dead = jobs.createDeadLetterJobQuery().processInstanceId(id).singleResult();
        assertNotNull(dead);
        assertEquals(0, dead.getRetries());
        assertEquals(firstPolicy, core.lookup(key));
        // 已查到同一筆，且替身保證同鍵回傳原單，才准在此測試重送。
        var replay = jobs.moveDeadLetterJobToExecutableJob(dead.getId(), 1);
        jobs.executeJob(replay.getId());
        ended(id, "issued");
        assertEquals(firstPolicy, core.lookup(key));
    }
}
