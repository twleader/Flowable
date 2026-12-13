package com.example.insurance.nb;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Date;
import java.util.Map;
import java.util.Set;

import org.flowable.engine.ProcessEngineConfiguration;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.TaskService;
import org.flowable.task.api.Task;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NewBusinessWorkflow {
    // 由可信任的身分來源建立。請求本文不接受 actor 或 groups。
    public record Actor(String id, Set<String> groups) {
        public Actor {
            if (id == null || !id.matches("[a-z0-9_]{1,64}")) throw new IllegalArgumentException("actor");
            groups = Set.copyOf(groups);
        }
    }

    private static final Map<String, String> GROUP = Map.of(
            "medical", "med", "financial", "fin", "review", "uw",
            "chief", "chief", "waitDocs", "ops", "reconcile", "ops");
    private static final Map<String, Set<String>> ALLOWED = Map.of(
            "medical", Set.of("CLEAR", "CONCERN"),
            "financial", Set.of("CLEAR", "CONCERN"),
            "review", Set.of("APPROVED", "REJECTED", "NEED_DOCS", "ESCALATE"),
            "chief", Set.of("APPROVED", "REJECTED"),
            "waitDocs", Set.of("RECEIVED"),
            "reconcile", Set.of("CONFIRMED_NO_POLICY"));

    private final RuntimeService runtime;
    private final TaskService tasks;
    private final JdbcTemplate db;
    private final ProcessEngineConfiguration engine;

    public NewBusinessWorkflow(RuntimeService runtime, TaskService tasks, JdbcTemplate db,
                               ProcessEngineConfiguration engine) {
        this.runtime = runtime;
        this.tasks = tasks;
        this.db = db;
        this.engine = engine;
    }

    // 單位為新臺幣元。僅示範路由，不能作為商品的核保規則。
    static String route(long amount, Boolean disclosureFlag) {
        if (amount <= 0 || disclosureFlag == null) throw new IllegalArgumentException("incomplete");
        if (amount >= 20_000_000L) return "DUAL";
        if (amount <= 5_000_000L && !disclosureFlag) return "STP";
        return "MANUAL";
    }

    @Transactional
    public String submit(String no, long amount, Boolean disclosureFlag) {
        if (no == null || !no.matches("[A-Z0-9-]{1,40}")) throw new IllegalArgumentException("application");
        String route = route(amount, disclosureFlag);
        db.update("insert into nb_case(application_no, rule_version, route) values (?, ?, ?)",
                no, "TRAINING-1", route);
        String id = runtime.startProcessInstanceByKey("nbMasterProcess", no,
                Map.of("amount", amount, "route", route, "round", 0, "uwDecision", "PENDING", "chiefResult", "PENDING"))
                .getId();
        db.update("update nb_case set process_id=? where application_no=?", id, no);
        return id;
    }

    // 待辦查詢與寫入共用。提交時仍須用最新任務再算一次。
    public Set<String> choicesFor(Task task, Actor actor) {
        if (task.getAssignee() != null) return Set.of();
        String step = task.getTaskDefinitionKey();
        String group = GROUP.get(step);
        if (group == null || !actor.groups().contains(group) ||
                tasks.createTaskQuery().taskId(task.getId()).taskCandidateGroup(group).count() != 1)
            return Set.of();
        if (step.equals("chief") && db.queryForObject(
                "select count(*) from nb_decision where process_id=? and step='review' and actor=?",
                Integer.class, task.getProcessInstanceId(), actor.id()) > 0)
            return Set.of();

        return ALLOWED.get(step);
    }

    // 收件、認領、紀錄與完成在同一個本地交易。教學版不支援跨日預先認領。
    @Transactional
    public void decide(String id, String taskId, Actor actor, String choice) {
        if (id == null || taskId == null || actor == null || choice == null)
            throw new IllegalArgumentException("required");
        Task task = tasks.createTaskQuery().processInstanceId(id).taskId(taskId).active().singleResult();
        if (task == null || task.getAssignee() != null) throw new IllegalStateException("stale task");
        String step = task.getTaskDefinitionKey();
        Set<String> choices = choicesFor(task, actor);
        if (choices.isEmpty()) throw new SecurityException("not eligible");
        if (!choices.contains(choice)) throw new IllegalArgumentException("decision");

        tasks.claim(taskId, actor.id());
        Instant now = engine.getClock().getCurrentTime().toInstant();
        Map<String, Object> vars = switch (step) {
            case "medical" -> Map.of("medicalOpinion", choice);
            case "financial" -> Map.of("financialOpinion", choice);
            case "chief" -> Map.of("chiefResult", choice);
            case "review" -> reviewVars(id, choice, now);
            case "waitDocs" -> {
                Date due = (Date) runtime.getVariable(id, "dueAt");
                if (!now.isBefore(due.toInstant())) throw new IllegalStateException("too late");
                yield Map.of("uwDecision", "PENDING");
            }
            case "reconcile" -> Map.of("coreCheck", choice);
            default -> throw new IllegalStateException("unsupported step");
        };
        db.update("""
                insert into nb_decision(task_id, process_id, step, actor, decision, recorded_at)
                values (?,?,?,?,?,?)
                """, taskId, id, step, actor.id(), choice, now.atOffset(ZoneOffset.UTC));
        tasks.complete(taskId, actor.id(), vars);
    }

    private Map<String, Object> reviewVars(String id, String choice, Instant now) {
        if (!choice.equals("NEED_DOCS")) return Map.of("uwDecision", choice);
        int round = (Integer) runtime.getVariable(id, "round") + 1;
        return Map.of("uwDecision", choice, "round", round,
                "remindAt", Date.from(now.plus(Duration.ofHours(72))),
                "dueAt", Date.from(now.plus(Duration.ofHours(168))));
    }
}
