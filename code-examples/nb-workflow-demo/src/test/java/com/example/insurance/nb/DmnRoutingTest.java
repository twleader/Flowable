package com.example.insurance.nb;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.flowable.dmn.api.DecisionExecutionAuditContainer;
import org.flowable.dmn.engine.DmnEngine;
import org.flowable.dmn.engine.DmnEngineConfiguration;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.core.io.ClassPathResource;
import static org.junit.jupiter.api.Assertions.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class DmnRoutingTest {
    private static final String RULES = "appendices/routing.dmn.xml";
    private DmnEngine engine;

    @BeforeAll void deploy() {
        assertEquals("8.0.0", DmnEngine.class.getPackage().getImplementationVersion());
        var config = DmnEngineConfiguration.createStandaloneInMemDmnEngineConfiguration();
        config.setJdbcUrl("jdbc:h2:mem:nb_dmn");
        config.setDatabaseSchemaUpdate("true");
        config.setStrictMode(true);
        engine = config.buildDmnEngine();
        engine.getDmnRepositoryService().createDeployment().addClasspathResource(RULES).deploy();
    }

    @AfterAll void close() {
        if (engine != null) engine.close();
    }

    private DecisionExecutionAuditContainer evaluate(String key, long amount, boolean flag) {
        return engine.getDmnDecisionService().createExecuteDecisionBuilder()
                .decisionKey(key).variable("amount", amount).variable("disclosureFlag", flag)
                .executeDecisionWithAuditTrail();
    }

    private Map<String, Object> route(long amount, Boolean flag) {
        if (amount <= 0 || flag == null) throw new IllegalArgumentException("incomplete");
        var audit = evaluate("nbRouting", amount, flag);
        if (Boolean.TRUE.equals(audit.isFailed()) || audit.getDecisionResult().size() != 1)
            throw new IllegalStateException("decision needs review");
        return audit.getDecisionResult().getFirst();
    }

    @ParameterizedTest
    @CsvSource({
            "1,false,STP,LOW_CLEAR", "4999999,true,MANUAL,DISCLOSURE",
            "5000000,false,STP,LOW_CLEAR", "5000000,true,MANUAL,DISCLOSURE",
            "5000001,false,MANUAL,MID_RANGE", "19999999,true,MANUAL,MID_RANGE",
            "20000000,false,DUAL,HIGH_AMOUNT", "20000000,true,DUAL,HIGH_AMOUNT",
            "20000001,true,DUAL,HIGH_AMOUNT"
    })
    void sameRouteAsJava(long amount, boolean flag, String expected, String reason) {
        var row = route(amount, flag);
        assertEquals(expected, row.get("route"));
        assertEquals(reason, row.get("reason"));
        assertEquals(NewBusinessWorkflow.route(amount, flag), row.get("route"));
    }

    @Test void incompleteInputsAreRejectedBeforeEvaluation() {
        assertThrows(IllegalArgumentException.class, () -> route(100L, null));
        assertThrows(IllegalArgumentException.class, () -> route(0L, false));
        assertThrows(IllegalArgumentException.class, () -> route(-1L, false));
    }

    @Test void noMatchIsNotAnApproval() {
        var audit = evaluate("nbRouting", 0, false);
        assertTrue(audit.getDecisionResult().isEmpty());
    }

    @Test void overlappingRulesFailInStrictMode() throws IOException {
        String original = new ClassPathResource(RULES).getContentAsString(StandardCharsets.UTF_8);
        String invalid = original.replace("nbRouting", "overlapLab")
                .replace("amount < 20000000", "amount <= 20000000");
        engine.getDmnRepositoryService().createDeployment().addString("overlap.dmn.xml", invalid).deploy();
        var audit = evaluate("overlapLab", 20_000_000L, true);
        assertTrue(audit.isFailed());
        assertEquals(2, audit.getRuleExecutions().values().stream().filter(r -> r.isValid()).count());
    }
}
