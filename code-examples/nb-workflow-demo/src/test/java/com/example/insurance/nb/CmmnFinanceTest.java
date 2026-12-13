package com.example.insurance.nb;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.flowable.cmmn.api.runtime.CaseInstanceState;
import org.flowable.cmmn.engine.CmmnEngine;
import org.flowable.cmmn.engine.CmmnEngineConfiguration;
import org.flowable.task.api.Task;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.core.io.ClassPathResource;
import static org.junit.jupiter.api.Assertions.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class CmmnFinanceTest {
    private CmmnEngine engine;

    @BeforeAll void deploy() {
        assertEquals("8.0.0", CmmnEngine.class.getPackage().getImplementationVersion());
        var config = CmmnEngineConfiguration.createStandaloneInMemCmmnEngineConfiguration();
        config.setJdbcUrl("jdbc:h2:mem:nb_cmmn");
        config.setAsyncExecutorActivate(false);
        engine = config.buildCmmnEngine();
        engine.getCmmnRepositoryService().createDeployment()
                .addClasspathResource("appendices/finance.cmmn.xml").deploy();
    }

    @AfterAll void close() {
        if (engine != null) engine.close();
    }

    String open(String ref) {
        var c = engine.getCmmnRuntimeService().createCaseInstanceBuilder()
                .caseDefinitionKey("financeCase").businessKey(ref)
                .variable("assessment", "PENDING").start();
        assertEquals(List.of("核對補交證明"), active(c.getId()));
        return c.getId();
    }

    List<String> active(String id) {
        return engine.getCmmnTaskService().createTaskQuery().caseInstanceId(id).list().stream()
                .map(Task::getName).sorted().toList();
    }

    void finish(String id, String name, Map<String, Object> values) {
        var tasks = engine.getCmmnTaskService();
        Task task = tasks.createTaskQuery().caseInstanceId(id).taskName(name).singleResult();
        assertNotNull(task, name);
        tasks.complete(task.getId(), values);
    }

    void assess(String id, String result) {
        if (!Set.of("CLEAR", "INVESTIGATE").contains(result))
            throw new IllegalArgumentException("assessment");
        finish(id, "核對補交證明", Map.of("assessment", result));
    }

    long milestones(String id) {
        return engine.getCmmnHistoryService().createHistoricMilestoneInstanceQuery()
                .milestoneInstanceCaseInstanceId(id).count();
    }

    void assertEnd(String id, String state) {
        assertTrue(active(id).isEmpty());
        assertEquals(0, engine.getCmmnRuntimeService().createCaseInstanceQuery().caseInstanceId(id).count());
        var past = engine.getCmmnHistoryService().createHistoricCaseInstanceQuery()
                .caseInstanceId(id).singleResult();
        assertEquals(state, past.getState());
        assertNotNull(past.getEndTime());
    }

    void reportAndClose(String id) {
        assertEquals(1, milestones(id));
        assertEquals(List.of("提交財務意見"), active(id));
        finish(id, "提交財務意見", Map.of("opinion", "REFER_TO_UW"));
        assertEnd(id, CaseInstanceState.COMPLETED);
        assertEquals(1, milestones(id));
    }

    @Test void evidenceAloneSuffices() {
        String id = open("NB-800-F1");
        assess(id, "CLEAR");
        reportAndClose(id);
    }

    @ParameterizedTest
    @ValueSource(strings = {"訪談", "專家審查"})
    void bothInvestigationsAreNeededInEitherOrder(String first) {
        String id = open("NB-800-F2-" + first);
        assess(id, "INVESTIGATE");
        assertEquals(List.of("專家審查", "訪談"), active(id));
        assertEquals(0, milestones(id));
        String second = first.equals("訪談") ? "專家審查" : "訪談";
        finish(id, first, Map.of());
        assertEquals(List.of(second), active(id));
        assertEquals(0, milestones(id));
        finish(id, second, Map.of());
        reportAndClose(id);
    }

    @Test void unknownAssessmentLeavesCheckOpen() {
        String id = open("NB-800-F3");
        assertThrows(IllegalArgumentException.class, () -> assess(id, "UNKNOWN"));
        assertEquals(List.of("核對補交證明"), active(id));
        assertEquals(0, milestones(id));
        assess(id, "CLEAR");
        reportAndClose(id);
    }

    @Test void optionalItemsCanKeepAnEmptyCaseOpen() throws IOException {
        String xml = new ClassPathResource("appendices/finance.cmmn.xml")
                .getContentAsString(StandardCharsets.UTF_8)
                .replace("financeCase", "manualCloseLab")
                .replace("autoComplete=\"true\"", "autoComplete=\"false\"");
        engine.getCmmnRepositoryService().createDeployment()
                .addString("manual-close.cmmn.xml", xml).deploy();
        var runtime = engine.getCmmnRuntimeService();
        String id = runtime.createCaseInstanceBuilder().caseDefinitionKey("manualCloseLab")
                .variable("assessment", "PENDING").start().getId();
        assess(id, "CLEAR");
        finish(id, "提交財務意見", Map.of("opinion", "REFER_TO_UW"));
        assertTrue(active(id).isEmpty());
        assertEquals(1, runtime.createCaseInstanceQuery().caseInstanceId(id).count());
        var available = runtime.createPlanItemInstanceQuery().caseInstanceId(id)
                .planItemInstanceStateAvailable().list().stream().map(i -> i.getElementId()).sorted().toList();
        assertEquals(List.of("piExpert", "piInterview"), available);
        runtime.completeCaseInstance(id);
        assertEnd(id, CaseInstanceState.COMPLETED);
    }

    @Test void withdrawalBeforeExpertReview() {
        String id = open("NB-800-F4");
        assess(id, "INVESTIGATE");
        finish(id, "訪談", Map.of());
        engine.getCmmnRuntimeService().terminateCaseInstance(id);
        assertEnd(id, CaseInstanceState.TERMINATED);
        assertEquals(0, milestones(id));
    }
}
