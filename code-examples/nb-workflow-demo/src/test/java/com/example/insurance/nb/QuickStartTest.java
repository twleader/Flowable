package com.example.insurance.nb;

import java.util.Map;
import org.flowable.engine.*;
import org.flowable.task.api.Task;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = "flowable.async-executor-activate=false")
class QuickStartTest {
    @Autowired RepositoryService repository;
    @Autowired RuntimeService runtime;
    @Autowired TaskService tasks;
    @Autowired HistoryService history;

    @Test
    void humanWaitAndHistory() {
        var definition = repository.createProcessDefinitionQuery()
                .processDefinitionKey("simpleNbUnderwriting").latestVersion().singleResult();
        assertNotNull(definition);
        var model = repository.getBpmnModel(definition.getId());
        assertEquals(130.0, model.getGraphicInfo("uwReviewTask").getWidth());
        assertEquals(2, model.getFlowLocationGraphicInfo("flow1").size());
        var pi = runtime.startProcessInstanceById(definition.getId(), "LAB-001");
        String id = pi.getId();
        Task task = tasks.createTaskQuery().processInstanceId(id)
                .taskDefinitionKey("uwReviewTask").taskAssignee("uw_alice").singleResult();
        assertNotNull(task);
        assertEquals(1, history.createHistoricProcessInstanceQuery()
                .processInstanceId(id).unfinished().count());

        tasks.setVariableLocal(task.getId(), "draft", "TEMP");
        assertNull(runtime.getVariable(id, "draft"));
        tasks.complete(task.getId(), "uw_alice", Map.of("review", "DONE"));

        assertEquals(0, runtime.createProcessInstanceQuery().processInstanceId(id).count());
        assertEquals(0, tasks.createTaskQuery().processInstanceId(id).count());
        var finished = history.createHistoricProcessInstanceQuery()
                .processInstanceId(id).finished().singleResult();
        assertNotNull(finished);
        assertEquals("endEvent", finished.getEndActivityId());
        assertEquals("DONE", history.createHistoricVariableInstanceQuery()
                .processInstanceId(id).variableName("review").singleResult().getValue());
    }
}
