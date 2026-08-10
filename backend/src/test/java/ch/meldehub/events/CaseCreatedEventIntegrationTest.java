package ch.meldehub.events;

import ch.meldehub.domain.Case;
import ch.meldehub.domain.CaseCategory;
import ch.meldehub.service.CaseService;
import ch.meldehub.support.ContainerizedIntegrationTest;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.support.serializer.JsonDeserializer;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Event'in topic'e gerçek Kafka Testcontainer üzerinden basıldığının kanıtı.
 * Mock, embedded broker veya localhost bağımlılığı olmadan producer → broker → consumer
 * tam yolculuk ölçülür.
 */
class CaseCreatedEventIntegrationTest extends ContainerizedIntegrationTest {

    @Value("${spring.kafka.bootstrap-servers}")
    private String kafkaBootstrapServers;

    @Autowired
    private CaseService caseService;

    // CASE-252: create() artık Kafka'ya senkron basmaz; event outbox'a yazılır,
    // relay asenkron basar. Testte relay ELLE tetiklenir (scheduler testte fiilen
    // kapalı — bkz. test application.yml, relay-delay-ms: 600000).
    @Autowired
    private OutboxRelay outboxRelay;

    @Test
    void vakaYaratilincaCaseCreatedEventiTopicteOlur() {
        try (Consumer<String, CaseCreatedEvent> consumer = caseCreatedConsumer()) {

            Case created = caseService.create("Çöp kutusu taşmış", "Park yanındaki kutu dolu",
                    CaseCategory.WASTE, "Seepromenade 4", "vatandas@example.ch");
            outboxRelay.publishPending();   // outbox → Kafka, senkron ack ile

            List<ConsumerRecord<String, CaseCreatedEvent>> all = recordsForCase(consumer, created.getId());
            assertThat(all).anySatisfy(record -> {
                assertThat(record.key()).isEqualTo(created.getId().toString());
                assertThat(record.value().caseId()).isEqualTo(created.getId());
                assertThat(record.value().category()).isEqualTo(CaseCategory.WASTE);
                assertThat(record.value().location()).isEqualTo("Seepromenade 4");
            });
        }
    }

    private Consumer<String, CaseCreatedEvent> caseCreatedConsumer() {
        Map<String, Object> properties = new HashMap<>();
        properties.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafkaBootstrapServers);
        properties.put(ConsumerConfig.GROUP_ID_CONFIG, "event-verification-" + UUID.randomUUID());
        properties.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        properties.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        properties.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, JsonDeserializer.class);
        properties.put(JsonDeserializer.TRUSTED_PACKAGES, "ch.meldehub.events");
        properties.put(JsonDeserializer.VALUE_DEFAULT_TYPE, CaseCreatedEvent.class.getName());
        properties.put(JsonDeserializer.USE_TYPE_INFO_HEADERS, false);

        Consumer<String, CaseCreatedEvent> consumer = new KafkaConsumer<>(properties);
        consumer.subscribe(List.of("case-created"));
        awaitAssignment(consumer);
        return consumer;
    }

    private void awaitAssignment(Consumer<String, CaseCreatedEvent> consumer) {
        long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        while (consumer.assignment().isEmpty() && System.nanoTime() < deadline) {
            consumer.poll(Duration.ofMillis(100));
        }
        assertThat(consumer.assignment()).isNotEmpty();
    }

    private List<ConsumerRecord<String, CaseCreatedEvent>> recordsForCase(
            Consumer<String, CaseCreatedEvent> consumer, UUID caseId) {
        long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        List<ConsumerRecord<String, CaseCreatedEvent>> records = new ArrayList<>();
        while (System.nanoTime() < deadline) {
            ConsumerRecords<String, CaseCreatedEvent> polled = consumer.poll(Duration.ofMillis(250));
            polled.forEach(records::add);
            if (records.stream().anyMatch(record -> record.value().caseId().equals(caseId))) {
                return records;
            }
        }
        return records;
    }
}
