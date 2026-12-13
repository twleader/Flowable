package com.example.insurance.nb;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import static org.junit.jupiter.api.Assertions.*;

class ReceiptTest extends WorkflowLab {
    @Autowired ReceiptLab lab;

    @Test void earlyMessageSurvivesAndDeliveryIsIdempotent() {
        lab.accept("E1", "REF-A");
        assertEquals("PENDING", lab.apply("E1"));
        String id = lab.open("REF-A");
        assertEquals("PENDING", lab.apply("E1"));
        tasks.complete(task(id, "prepare").getId());
        assertEquals(0, tasks.createTaskQuery().processInstanceId(id).count());
        assertEquals("APPLIED", lab.apply("E1"));
        assertEquals("E1", runtime.getVariable(id, "receiptEvent"));
        String verify = task(id, "verify").getId();
        assertEquals("APPLIED", lab.apply("E1"));
        assertEquals(verify, task(id, "verify").getId());
        tasks.complete(verify);
    }

    @Test void oldRoundDoesNotWakeNewSubscription() {
        String old = lab.open("REF-B-1");
        tasks.complete(task(old, "prepare").getId());
        lab.accept("E2", "REF-B-1");
        assertEquals("APPLIED", lab.apply("E2"));
        tasks.complete(task(old, "verify").getId());

        String current = lab.open("REF-B-2");
        tasks.complete(task(current, "prepare").getId());
        lab.accept("E3", "REF-B-1");
        assertEquals("STALE", lab.apply("E3"));
        assertEquals(1, runtime.createExecutionQuery().processInstanceId(current)
                .messageEventSubscriptionName(ReceiptLab.MESSAGE).count());
        lab.accept("E4", "REF-B-2");
        assertEquals("APPLIED", lab.apply("E4"));
        tasks.complete(task(current, "verify").getId());
    }

    @Test void duplicateIdRequiresMatchingContents() {
        lab.accept("E5", "REF-C");
        assertThrows(DuplicateKeyException.class, () -> lab.accept("E5", "REF-C"));
        assertTrue(lab.sameEvent("E5", "REF-C"));
        assertThrows(DuplicateKeyException.class, () -> lab.accept("E5", "REF-D"));
        assertFalse(lab.sameEvent("E5", "REF-D"));
    }
}
