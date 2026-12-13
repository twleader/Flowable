package com.example.insurance.nb;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TimerTest extends WorkflowLab {
    String waiting(String no) {
        String id = workflow.submit(no, 10_000_000L, true);
        decide(id, "review", UW, "NEED_DOCS");
        assertEquals(List.of(72L, 168L), jobs.createTimerJobQuery().processInstanceId(id).list()
                .stream().map(j -> java.time.Duration.between(T0, j.getDuedate().toInstant()).toHours())
                .sorted().toList());
        return id;
    }

    int reminders(String id) {
        return db.queryForObject("select count(*) from nb_outbox where process_id=?", Integer.class, id);
    }

    @Test void remindThenDayFour() {
        String id = waiting("T-1");
        String before = task(id, "waitDocs").getId();
        fire(id, 72);
        assertEquals(1, reminders(id));
        assertEquals(before, task(id, "waitDocs").getId());
        atHour(96);
        decide(id, "waitDocs", OPS, "RECEIVED");
        assertEquals(0, jobs.createTimerJobQuery().processInstanceId(id).count());
        assertEquals("PENDING", runtime.getVariable(id, "uwDecision"));
        decide(id, "review", UW, "APPROVED");
        assertEquals(3, db.queryForObject("select count(*) from nb_decision where process_id=?", Integer.class, id));
        execute(id);
        ended(id, "issued");
    }

    @Test void earlyReceiptCancelsBothTimers() {
        String id = waiting("T-2");
        atHour(24);
        decide(id, "waitDocs", OPS, "RECEIVED");
        assertEquals(0, jobs.createTimerJobQuery().processInstanceId(id).count());
        assertEquals(0, reminders(id));
        decide(id, "review", UW, "REJECTED");
        ended(id, "declined");
    }

    @Test void exactDeadlineRollsBackClaimEvenBeforeTimerRuns() {
        String id = waiting("T-3");
        fire(id, 72);
        atHour(168);
        assertThrows(IllegalStateException.class, () -> decide(id, "waitDocs", OPS, "RECEIVED"));
        assertNull(task(id, "waitDocs").getAssignee());
        fire(id, 168);
        ended(id, "expired");
    }

    @Test void twoRoundsAndStaleReceipt() {
        String id = waiting("T-4");
        String first = task(id, "waitDocs").getId();
        fire(id, 72);
        atHour(96);
        decide(id, "waitDocs", OPS, "RECEIVED");
        decide(id, "review", UW, "NEED_DOCS");
        assertThrows(IllegalStateException.class, () -> workflow.decide(id, first, OPS, "RECEIVED"));
        fire(id, 168);
        assertEquals(2, reminders(id));
        assertEquals(2, runtime.getVariable(id, "round"));
        fire(id, 264);
        ended(id, "expired");
    }

    @Test void suppressObsoleteReminderWhenBothTimersAreOverdue() {
        String id = waiting("T-5");
        fire(id, 192);
        assertEquals(0, reminders(id));
        fire(id, 192);
        ended(id, "expired");
    }
}
