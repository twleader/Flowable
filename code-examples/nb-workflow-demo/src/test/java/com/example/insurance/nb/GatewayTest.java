package com.example.insurance.nb;

import java.util.List;
import java.util.Map;
import org.flowable.task.api.Task;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import static org.junit.jupiter.api.Assertions.*;

class GatewayTest extends WorkflowLab {
    List<String> active(String id) {
        return tasks.createTaskQuery().processInstanceId(id).list().stream()
                .map(Task::getName).sorted().toList();
    }

    @ParameterizedTest(name = "{0} med={1} fin={2} -> {3}")
    @CsvSource({
            "labXor, false, false, Review", "labXor, true, false, Med",
            "labXor, false, true, Fin",     "labXor, true, true, Med",
            "labAnd, false, false, Both",   "labAnd, true, false, Both",
            "labAnd, false, true, Both",    "labAnd, true, true, Both",
            "labOr, false, false, Review",   "labOr, true, false, Med",
            "labOr, false, true, Fin",       "labOr, true, true, Both"
    })
    void splitAndJoin(String key, boolean med, boolean fin, String first) {
        var pi = runtime.startProcessInstanceByKey(key, Map.of("needMed", med, "needFin", fin));
        String id = pi.getId();
        if ("Both".equals(first)) {
            assertEquals(List.of("Fin", "Med"), active(id));
            tasks.complete(task(id, key + "Med").getId());
            assertEquals(List.of("Fin"), active(id));
            tasks.complete(task(id, key + "Fin").getId());
        } else if (!"Review".equals(first)) {
            assertEquals(List.of(first), active(id));
            tasks.complete(task(id, key + first).getId());
        }
        assertEquals(List.of("Review"), active(id));
        tasks.complete(task(id, key + "Review").getId());
        assertEquals(0, runtime.createProcessInstanceQuery().processInstanceId(id).count());
    }

    @Test void exclusiveMergeDoesNotSynchronize() {
        String id = runtime.startProcessInstanceByKey("labWrong").getId();
        tasks.complete(task(id, "labWrongMed").getId());
        assertEquals(List.of("Fin", "Review"), active(id));
        tasks.complete(task(id, "labWrongFin").getId());
        assertEquals(List.of("Review", "Review"), active(id));
        for (Task t : tasks.createTaskQuery().processInstanceId(id).list()) tasks.complete(t.getId());
        assertEquals(0, runtime.createProcessInstanceQuery().processInstanceId(id).count());
    }
}
