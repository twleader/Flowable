package com.example.insurance.nb;

import java.util.Map;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.flowable.engine.RuntimeService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Component
class ResultListener {
    private final Bus bus;
    private final JdbcTemplate db;
    private final ObjectMapper json;
    private final RuntimeService runtime;
    private final Dispatch dispatch;

    ResultListener(Bus bus, JdbcTemplate db, ObjectMapper json, RuntimeService runtime, Dispatch dispatch) {
        this.bus=bus; this.db=db; this.json=json; this.runtime=runtime; this.dispatch=dispatch;
    }

    private final java.util.concurrent.atomic.AtomicBoolean first = new java.util.concurrent.atomic.AtomicBoolean(true);

    record Pending(String pid, Note command) {}

    @KafkaListener(topics="${LAB_ID}.workflow")
    @Transactional
    public void accept(ConsumerRecord<String,String> record) {
        var answer = json.readValue(record.value(), Note.class);
        if (!record.key().equals(answer.no())) throw new IllegalArgumentException("key");
        var p = db.queryForObject("select process_id,command_body from dispatch where op_id=? for update",
                (rs,n) -> new Pending(rs.getString(1), json.readValue(rs.getString(2), Note.class)),
                answer.no()+":"+answer.op()+":1");
        p.command().verifyReply(answer);
        if (!bus.first(answer)) return;
        dispatch.applied(p.pid(), p.command(), answer);
        // 逾時查詢只寫查核紀錄，不能代替正式出單結果推進流程。
        if (answer.op().equals("QUERY")) return;

        String name = "NB_" + answer.op() + "_RESULT_V1";
        var waiting = runtime.createExecutionQuery().processInstanceId(p.pid())
                .messageEventSubscriptionName(name).singleResult();
        if (waiting == null) throw new IllegalStateException("no matching subscription");
        var vars = answer.result().startsWith("LAB-")
                ? Map.<String,Object>of("outcome",answer.result(), "policyNo",answer.result())
                : Map.<String,Object>of("outcome",answer.result());
        runtime.messageEventReceived(name, waiting.getId(), vars);

        // 僅 verify 模式製造一次唯一鍵錯誤。下一次能再找到訂閱並成功寫入，才算復原。
        if ("yes".equals(System.getenv("LAB_FAULTS")) && "ROLLBACK".equals(answer.no())
                && "ISSUE".equals(answer.op()) && first.getAndSet(false)) {
            System.out.println("ROLLBACK_PROBE");
            db.update("insert into bus_inbox(message_id,payload) values(?,?)", answer.id(), "invalid");
        }
    }
}
