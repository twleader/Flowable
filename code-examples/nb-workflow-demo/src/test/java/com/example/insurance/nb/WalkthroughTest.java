package com.example.insurance.nb;

import org.flowable.engine.HistoryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("walkthrough")
class WalkthroughTest {
    @Autowired HistoryService history;
    @Autowired JdbcTemplate db;

    @Test void completeCaseRetainsTwoReviewsAndOneIssue() {
        var pi = history.createHistoricProcessInstanceQuery().processInstanceBusinessKey("NB-800")
                .finished().singleResult();
        assertEquals("issued", pi.getEndActivityId());
        assertEquals(2, history.createHistoricActivityInstanceQuery().processInstanceId(pi.getId())
                .activityId("review").finished().count());
        assertEquals(1, history.createHistoricActivityInstanceQuery().processInstanceId(pi.getId())
                .activityId("issue").finished().count());
        assertEquals(6, db.queryForObject("select count(*) from nb_decision where process_id=?",
                Integer.class, pi.getId()));
    }
}
