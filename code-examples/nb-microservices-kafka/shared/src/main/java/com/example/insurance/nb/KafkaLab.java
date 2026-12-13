package com.example.insurance.nb;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.*;
import org.springframework.kafka.listener.*;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.util.backoff.FixedBackOff;

@Configuration(proxyBeanMethods=false)
@EnableScheduling
class KafkaLab {
    @Bean KafkaAdmin.NewTopics topics(@Value("${LAB_ID}") String lab) {
        return new KafkaAdmin.NewTopics(java.util.stream.Stream.of(
                "application", "underwriting", "policy", "workflow", "dlt")
                .map(s -> TopicBuilder.name(lab+"."+s).partitions(1).replicas(1).build())
                .toArray(NewTopic[]::new));
    }

    @Bean CommonErrorHandler errors(KafkaTemplate<String,String> producer, @Value("${LAB_ID}") String lab) {
        var recoverer = new DeadLetterPublishingRecoverer(producer,
                (record, ex) -> new TopicPartition(lab+".dlt", 0));
        recoverer.setFailIfSendResultIsError(true);
        return new DefaultErrorHandler(recoverer, new FixedBackOff(500, 2));
    }
}
