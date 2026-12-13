package com.example.insurance.nb.security;

import java.util.*;
import com.example.insurance.nb.NewBusinessWorkflow;
import com.example.insurance.nb.security.CurrentUserProvider.User;
import org.flowable.engine.TaskService;
import org.flowable.task.api.Task;
import org.springframework.context.annotation.Profile;
import org.springframework.context.annotation.DependsOn;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@DependsOn("webMode")
@Profile("demo | keycloak")
public class CaseDesk {
    public record Application(String no, Long amount, Boolean disclosureFlag) {}
    public record Work(String id, String taskId, String no, long amount,
                       String step, String title, List<String> choices) {}
    public record Status(String id, String no, String route, String policyNo) {}
    private record Scope(String no, long amount, String route) {}

    private final CurrentUserProvider users;
    private final NewBusinessWorkflow workflow;
    private final TaskService tasks;
    private final JdbcTemplate db;

    public CaseDesk(CurrentUserProvider users, NewBusinessWorkflow workflow, TaskService tasks, JdbcTemplate db) {
        this.users = users;
        this.workflow = workflow;
        this.tasks = tasks;
        this.db = db;
    }

    @Transactional
    public String start(Application input) {
        User user = users.current().human();
        user.require("submit");
        if (input.amount() == null) throw new IllegalArgumentException();
        String id = workflow.submit(input.no(), input.amount(), input.disclosureFlag());
        db.update("insert into nb_scope(process_id,branch,amount,started_by) values(?,?,?,?)",
                id, user.branch(), input.amount(), user.actor().id());
        return id;
    }

    public List<Status> mine() {
        User user = users.current().human();
        user.require("submit");
        return db.query("""
                select c.process_id,c.application_no,c.route,c.policy_no
                from nb_case c join nb_scope s on c.process_id=s.process_id
                where s.branch=? and s.started_by=? order by s.started_at desc
                """, (r,n) -> new Status(r.getString(1), r.getString(2), r.getString(3), r.getString(4)),
                user.branch(), user.actor().id());
    }

    private Optional<Scope> scope(String id, User user) {
        return db.query("""
                select c.application_no,s.amount,c.route from nb_scope s
                join nb_case c on s.process_id=c.process_id where s.process_id=? and s.branch=?
                """, (r,n) -> new Scope(r.getString(1), r.getLong(2), r.getString(3)),
                id, user.branch()).stream().findFirst();
    }

    // 一般人工件超過一千萬時，核保員須改送主管。雙軌件的核准本來就會進主管站。
    private boolean overLimit(Task t, Scope s, String choice) {
        return "review".equals(t.getTaskDefinitionKey()) && "MANUAL".equals(s.route())
                && s.amount() > 10_000_000L && "APPROVED".equals(choice);
    }

    @Transactional(readOnly = true)
    public List<Work> inbox() {
        User user = users.current().human();
        var groups = user.actor().groups();
        if (groups.isEmpty()) return List.of();
        var result = new ArrayList<Work>();
        var candidates = tasks.createTaskQuery().processDefinitionKey("nbMasterProcess")
                .active().taskUnassigned().taskCandidateGroupIn(List.copyOf(groups)).list();
        for (Task task : candidates) {
            String id = task.getProcessInstanceId();
            scope(id, user).ifPresent(s -> {
                var choices = workflow.choicesFor(task, user.actor()).stream()
                        .filter(c -> !overLimit(task, s, c)).sorted().toList();
                if (!choices.isEmpty()) result.add(new Work(id, task.getId(), s.no(), s.amount(),
                        task.getTaskDefinitionKey(), task.getName(), choices));
            });
        }
        return result;
    }

    @Transactional
    public void decide(String id, String taskId, String choice) {
        User user = users.current().human();
        Scope s = scope(id, user).orElseThrow(SecurityException::new);
        var task = tasks.createTaskQuery().processInstanceId(id).taskId(taskId).active().singleResult();
        if (task == null || task.getAssignee() != null) throw new IllegalStateException("stale task");
        if (overLimit(task, s, choice)) throw new SecurityException();
        // 即使有人直接呼叫 API，服務依舊會重查候選群組、所有核保紀錄與允許的決定。
        workflow.decide(id, taskId, user.actor(), choice);
    }

    public Map<String, Object> audit(String id) {
        User user = users.current().human();
        user.require("audit");
        var header = db.queryForList("""
                select started_by,started_at,amount from nb_scope where process_id=? and branch=?
                """, id, user.branch());
        if (header.isEmpty()) throw new SecurityException();
        return Map.of("dispatch", db.queryForList(
                "select op_id,outcome from dispatch where process_id=? order by op_id",id),
                "submission", header.getFirst(), "decisions", db.queryForList("""
                select task_id,step,actor,decision,recorded_at from nb_decision
                where process_id=? order by recorded_at,task_id
                """, id));
    }
}
