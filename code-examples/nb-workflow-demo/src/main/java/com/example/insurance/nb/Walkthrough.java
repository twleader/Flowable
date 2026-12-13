package com.example.insurance.nb;

import java.util.Set;
import org.flowable.engine.*;
import org.flowable.task.api.Task;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import com.example.insurance.nb.NewBusinessWorkflow.Actor;

/** 本機示範，只操作本次建立的虛構案件。 */
@Component
@Profile("walkthrough")
public class Walkthrough implements CommandLineRunner {
    private final NewBusinessWorkflow workflow;
    private final TaskService tasks;
    private final ManagementService jobs;
    private final HistoryService history;
    private final JdbcTemplate db;

    public Walkthrough(NewBusinessWorkflow workflow, TaskService tasks, ManagementService jobs,
                       HistoryService history, JdbcTemplate db) {
        this.workflow = workflow;
        this.tasks = tasks;
        this.jobs = jobs;
        this.history = history;
        this.db = db;
    }

    @Override
    public void run(String... args) {
        String id = workflow.submit("NB-800", 20_000_000L, true);
        show(id, "進件");
        complete(id, "medical", "wu", "med", "CLEAR");
        complete(id, "financial", "yu", "fin", "CONCERN");
        complete(id, "review", "mei", "uw", "NEED_DOCS");
        complete(id, "waitDocs", "lin", "ops", "RECEIVED");
        complete(id, "review", "mei", "uw", "APPROVED");
        complete(id, "chief", "chen", "chief", "APPROVED");
        jobs.executeJob(jobs.createJobQuery().processInstanceId(id).singleResult().getId());
        show(id, "出單回覆");
        var finished = history.createHistoricProcessInstanceQuery().processInstanceId(id).finished().singleResult();
        String policy = db.queryForObject("select policy_no from nb_case where process_id=?", String.class, id);
        if (finished == null || !"issued".equals(finished.getEndActivityId()) || policy == null)
            throw new IllegalStateException("incomplete");
        System.out.printf("NB-800 | 終點=%s | 模擬保單=%s%n", finished.getEndActivityId(), policy);
    }

    private void complete(String id, String step, String user, String role, String decision) {
        Task next = tasks.createTaskQuery().processInstanceId(id).taskDefinitionKey(step).singleResult();
        workflow.decide(id, next.getId(), new Actor(user, Set.of(role)), decision);
        show(id, step + " " + decision);
    }

    private void show(String id, String action) {
        var active = tasks.createTaskQuery().processInstanceId(id).list().stream()
                .map(Task::getTaskDefinitionKey).sorted().toList();
        long timers = jobs.createTimerJobQuery().processInstanceId(id).count();
        long ready = jobs.createJobQuery().processInstanceId(id).count();
        System.out.printf("%s | 待辦=%s | 計時=%d | 可執行=%d%n", action, active, timers, ready);
    }
}
