package com.example.insurance.nb;

import java.nio.file.*;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.*;
import tools.jackson.databind.ObjectMapper;

/** 一個服務只開一個發布器。所有 enqueue 與 first 都要加入呼叫端的本地交易。 */
@Component
class Bus {
    private final JdbcTemplate db;
    private final ObjectMapper json;
    private final KafkaTemplate<String,String> producer;
    private final String lab;

    Bus(JdbcTemplate db, ObjectMapper json, KafkaTemplate<String,String> producer, @Value("${LAB_ID}") String lab) {
        this.db=db; this.json=json; this.producer=producer; this.lab=lab;
    }

    @Transactional(propagation=Propagation.MANDATORY)
    public void enqueue(String target, Note note) {
        db.update("insert into bus_outbox(message_id,topic,app_no,payload) values(?,?,?,?)",
                note.id(), lab+"."+target, note.no(), json.writeValueAsString(note));
    }

    @Transactional(propagation=Propagation.MANDATORY)
    public boolean first(Note note) {
        var seen = db.query("select payload from bus_inbox where message_id=?",
                (rs,n) -> json.readValue(rs.getString(1), Note.class), note.id());
        if (!seen.isEmpty()) {
            if (!seen.getFirst().equals(note)) throw new IllegalArgumentException("conflicting duplicate");
            if ("yes".equals(System.getenv("LAB_FAULTS")))
                System.out.println("DUPLICATE " + note.id());
            return false;
        }
        db.update("insert into bus_inbox(message_id,payload) values(?,?)",
                note.id(), json.writeValueAsString(note));
        return true;
    }

    record Row(String id, String topic, String no, String body) {}

    @Scheduled(fixedDelay=350)
    public void publish() {
        if (Files.exists(Path.of("pause-publisher"))) return; // 故障測試專用
        var rows = db.query("""
                select message_id,topic,app_no,payload from bus_outbox
                where sent_at is null order by queued_at,message_id limit 20
                """, (rs,n) -> new Row(rs.getString(1),rs.getString(2),rs.getString(3),rs.getString(4)));
        for (var row : rows) {
            try {
                producer.send(row.topic(), row.no(), row.body()).get(8, TimeUnit.SECONDS);
                db.update("update bus_outbox set sent_at=current_timestamp where message_id=?", row.id());
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                return;
            } catch (Exception ex) {
                System.err.println("PUBLISH_PENDING " + row.id() + " " + ex.getClass().getSimpleName());
                return;
            }
        }
    }
}
