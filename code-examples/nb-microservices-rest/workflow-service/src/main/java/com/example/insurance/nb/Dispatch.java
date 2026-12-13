package com.example.insurance.nb;

import org.flowable.engine.delegate.DelegateExecution;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
class Dispatch {
    private final JdbcTemplate db;
    private final ObjectMapper json;
    Dispatch(JdbcTemplate db, ObjectMapper json) { this.db = db; this.json = json; }

    Note create(DelegateExecution e, String op) {
        var c = Note.command(e.getProcessInstanceBusinessKey(), op, (long)e.getVariable("amount"),
                (String)e.getVariable("route"), (String)e.getVariable("chiefResult"));
        c.validate();
        db.update("insert into dispatch values(?,?,?,'WAIT')", c.id(), e.getProcessInstanceId(),
                json.writeValueAsString(c));
        return c;
    }

    void applied(String processId, Note c, Note answer) {
        c.verifyReply(answer);
        int n = db.update("update dispatch set outcome=? where op_id=? and process_id=? and outcome='WAIT'",
                answer.result(), c.id(), processId);
        if (n != 1) throw new IllegalStateException("unexpected state");
        if ("ISSUE".equals(c.op()) && answer.result().startsWith("LAB-")) {
            int changed = db.update("""
                    update nb_case set policy_no=? where application_no=? and process_id=? and policy_no is null
                    """, answer.result(), c.no(), processId);
            if (changed != 1) throw new IllegalStateException("case mismatch");
        }
    }
}
