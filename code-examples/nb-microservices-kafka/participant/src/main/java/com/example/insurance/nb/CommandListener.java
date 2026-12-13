package com.example.insurance.nb;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Component
class CommandListener {
    private final ObjectMapper json;
    private final Bus bus;
    private final Journal journal;
    CommandListener(ObjectMapper json, Bus bus, Journal journal) {
        this.json=json; this.bus=bus; this.journal=journal;
    }

    @KafkaListener(topics="${LAB_ID}.${spring.application.name}")
    @Transactional
    public void accept(ConsumerRecord<String,String> record) {
        Note c = json.readValue(record.value(), Note.class);
        c.validate();
        if (!c.no().equals(record.key())) throw new IllegalArgumentException("key");
        if (bus.first(c)) bus.enqueue("workflow", journal.execute(c));
    }
}
