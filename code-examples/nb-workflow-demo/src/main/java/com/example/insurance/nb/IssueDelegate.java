package com.example.insurance.nb;

import org.flowable.engine.delegate.BpmnError;
import org.flowable.engine.delegate.DelegateExecution;
import org.flowable.engine.delegate.JavaDelegate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component("issueDelegate")
public class IssueDelegate implements JavaDelegate {
    private final SimulatedCore core;
    private final JdbcTemplate db;

    public IssueDelegate(SimulatedCore core, JdbcTemplate db) {
        this.core = core;
        this.db = db;
    }

    @Override
    public void execute(DelegateExecution e) {
        String no = e.getProcessInstanceBusinessKey();
        try {
            String policy = core.issue(no + ":ISSUE:1");
            int changed = db.update("""
                    update nb_case set policy_no=?
                    where application_no=? and process_id=? and (policy_no is null or policy_no=?)
                    """, policy, no, e.getProcessInstanceId(), policy);
            if (changed != 1) throw new IllegalStateException("case mismatch");
            e.setVariable("policyNo", policy);
        } catch (SimulatedCore.Refused ex) {
            throw new BpmnError("ISSUE_REFUSED");
        }
    }
}
