package com.example.insurance.nb;

import java.util.concurrent.*;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.*;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;

/** 第 11 章。獨立的練習主題，不會推進任何保單或工作流程。 */
@Configuration(proxyBeanMethods=false)
@ConditionalOnProperty(name="lab.lesson", havingValue="true")
class FirstMessage {
    private final CompletableFuture<Long> received = new CompletableFuture<>();

    @Bean NewTopic practice(@Value("${LAB_ID}") String lab) {
        return TopicBuilder.name(lab+".practice").partitions(1).replicas(1).build();
    }

    @KafkaListener(topics="${LAB_ID}.practice", groupId="${LAB_ID}.reader")
    public void read(ConsumerRecord<String,String> r) {
        if ("NB-1101".equals(r.key()) && "READY".equals(r.value())) received.complete(r.offset());
    }

    @Bean CommandLineRunner firstSend(KafkaTemplate<String,String> producer, NewTopic practice) {
        return args -> {
            var meta = producer.send(practice.name(), "NB-1101", "READY")
                    .get(15, TimeUnit.SECONDS).getRecordMetadata();
            long offset = received.get(30, TimeUnit.SECONDS);
            if (offset != meta.offset()) throw new IllegalStateException("offset mismatch");
            System.out.printf("LESSON_OK topic=%s partition=%d offset=%d key=NB-1101 value=READY%n",
                    meta.topic(), meta.partition(), offset);
        };
    }
}
