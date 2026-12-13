package com.example.insurance.nb;

import java.util.Map;
import org.flowable.engine.RuntimeService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 第 7 章，獨立於主流程的關聯實驗。輸入假設已驗證來源且只有兩個欄位。 */
@Service
public class ReceiptLab {
    static final String MESSAGE = "NB_DOCS_READY_V1";
    private final RuntimeService runtime;
    private final JdbcTemplate db;

    public ReceiptLab(RuntimeService runtime, JdbcTemplate db) {
        this.runtime = runtime;
        this.db = db;
    }

    @Transactional
    public String open(String ref) {
        String id = runtime.startProcessInstanceByKey("receiptLab", ref).getId();
        db.update("insert into lab_request(request_ref, process_id) values (?,?)", ref, id);
        return id;
    }

    @Transactional
    public void accept(String event, String ref) {
        db.update("insert into lab_inbox(event_id, request_ref, state) values (?,?,'NEW')", event, ref);
    }

    // 唯一鍵衝突回滾後再用另一筆交易比較，不能將同 ID、不同內容當成功。
    public boolean sameEvent(String event, String ref) {
        return db.queryForObject("select count(*) from lab_inbox where event_id=? and request_ref=?",
                Integer.class, event, ref) == 1;
    }

    @Transactional
    public String apply(String event) {
        var item = db.queryForObject("select request_ref,state from lab_inbox where event_id=? for update",
                (rs, row) -> new Item(rs.getString(1), rs.getString(2)), event);
        if (!"NEW".equals(item.state())) return item.state();
        var requests = db.query("select process_id,received_event from lab_request where request_ref=? for update",
                (rs, row) -> new Request(rs.getString(1), rs.getString(2)), item.ref());
        if (requests.isEmpty()) return "PENDING";
        Request request = requests.getFirst();
        if (request.receivedEvent() != null) return mark(event, "STALE");

        var waiting = runtime.createExecutionQuery().processInstanceId(request.id())
                .messageEventSubscriptionName(MESSAGE).singleResult();
        if (waiting == null) return "PENDING";

        runtime.messageEventReceived(MESSAGE, waiting.getId(), Map.of("receiptEvent", event));
        db.update("update lab_request set received_event=? where request_ref=?", event, item.ref());
        return mark(event, "APPLIED");
    }

    private String mark(String event, String state) {
        db.update("update lab_inbox set state=? where event_id=?", state, event);
        return state;
    }

    private record Item(String ref, String state) {}
    private record Request(String id, String receivedEvent) {}
}
