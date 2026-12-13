package com.example.insurance.nb;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Set;

import org.flowable.engine.*;
import org.flowable.job.api.Job;
import org.flowable.task.api.Task;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import com.example.insurance.nb.NewBusinessWorkflow.Actor;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = "flowable.async-executor-activate=false")
abstract class WorkflowLab {
    static final Actor UW = new Actor("mei", Set.of("uw", "chief"));
    static final Actor CHIEF = new Actor("chen", Set.of("chief"));
    static final Actor OPS = new Actor("lin", Set.of("ops"));
    static final Instant T0 = Instant.parse("2026-01-05T01:00:00Z");

    @Autowired NewBusinessWorkflow workflow;
    @Autowired RuntimeService runtime;
    @Autowired TaskService tasks;
    @Autowired HistoryService history;
    @Autowired ManagementService jobs;
    @Autowired ProcessEngineConfiguration engine;
    @Autowired JdbcTemplate db;
    @Autowired SimulatedCore core;

    @BeforeEach void freeze() { atHour(0); }
    @AfterEach void reset() { engine.getClock().reset(); }

    void atHour(int hours) {
        engine.getClock().setCurrentTime(Date.from(T0.plus(hours, ChronoUnit.HOURS)));
    }

    Task task(String id, String step) {
        Task t = tasks.createTaskQuery().processInstanceId(id).taskDefinitionKey(step).singleResult();
        assertNotNull(t, step);
        return t;
    }

    void decide(String id, String step, Actor actor, String choice) {
        workflow.decide(id, task(id, step).getId(), actor, choice);
    }

    void execute(String id) {
        Job job = jobs.createJobQuery().processInstanceId(id).singleResult();
        assertNotNull(job, "expected executable job");
        jobs.executeJob(job.getId());
    }

    void fire(String id, int hours) {
        atHour(hours);
        Date now = engine.getClock().getCurrentTime();
        Job timer = jobs.createTimerJobQuery().processInstanceId(id).list().stream()
                .filter(j -> !j.getDuedate().after(now))
                .min(java.util.Comparator.comparing(Job::getDuedate)).orElseThrow();
        Job ready = jobs.moveTimerToExecutableJob(timer.getId());
        jobs.executeJob(ready.getId());
    }

    void ended(String id, String end) {
        assertEquals(0, runtime.createProcessInstanceQuery().processInstanceId(id).count());
        var pi = history.createHistoricProcessInstanceQuery().processInstanceId(id).finished().singleResult();
        assertNotNull(pi);
        assertEquals(end, pi.getEndActivityId());
        assertEquals(0, jobs.createTimerJobQuery().processInstanceId(id).count());
        assertEquals(0, jobs.createJobQuery().processInstanceId(id).count());
        assertEquals(0, jobs.createDeadLetterJobQuery().processInstanceId(id).count());
        String policy = db.queryForObject("select policy_no from nb_case where process_id=?", String.class, id);
        if ("issued".equals(end)) {
            assertNotNull(policy);
            assertEquals(policy, core.lookup(pi.getBusinessKey() + ":ISSUE:1"));
        } else {
            assertNull(policy);
            assertNull(core.lookup(pi.getBusinessKey() + ":ISSUE:1"));
        }
    }
}
