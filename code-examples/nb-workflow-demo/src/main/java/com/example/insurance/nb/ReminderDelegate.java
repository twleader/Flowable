package com.example.insurance.nb;

import java.time.ZoneOffset;
import java.util.Date;
import org.flowable.engine.ProcessEngineConfiguration;
import org.flowable.engine.delegate.DelegateExecution;
import org.flowable.engine.delegate.JavaDelegate;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component("reminderDelegate")
public class ReminderDelegate implements JavaDelegate {
    private final JdbcTemplate db;
    private final ObjectProvider<ProcessEngineConfiguration> config;

    public ReminderDelegate(JdbcTemplate db, ObjectProvider<ProcessEngineConfiguration> config) {
        this.db = db;
        this.config = config;
    }

    @Override
    public void execute(DelegateExecution e) {
        Date due = (Date) e.getVariable("dueAt");
        if (!config.getObject().getClock().getCurrentTime().before(due)) return;
        String eventId = e.getProcessInstanceBusinessKey() + ":REMIND:" + e.getVariable("round");
        db.update("""
                insert into nb_outbox(event_id, process_id, event_type, valid_until)
                values (?,?,?,?)
                """, eventId, e.getProcessInstanceId(), "DOC_REMINDER", due.toInstant().atOffset(ZoneOffset.UTC));
        // 本例停在 outbox 寫入，未連接訊息供應商。
    }
}
