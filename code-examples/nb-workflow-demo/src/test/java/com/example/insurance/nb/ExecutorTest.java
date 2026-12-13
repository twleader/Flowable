package com.example.insurance.nb;

import java.time.Duration;
import org.flowable.engine.HistoryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:nb_executor",
        "flowable.async-executor-activate=true"})
class ExecutorTest {
    @Autowired NewBusinessWorkflow workflow;
    @Autowired HistoryService history;

    @Test void runsWithoutManualJobExecution() {
        String id = workflow.submit("BG-1", 3_000_000L, false);
        await().atMost(Duration.ofSeconds(20)).untilAsserted(() ->
                assertEquals(1, history.createHistoricActivityInstanceQuery()
                        .processInstanceId(id).activityId("issued").finished().count()));
    }
}
