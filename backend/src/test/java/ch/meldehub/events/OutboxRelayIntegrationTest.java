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
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.beans.factory.annotation.Value;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Transactional Outbox'un uçtan uca kanıtı (CASE-252).
 *
 * (1) create() vaka + outbox satırını TEK transaction'da yazar → dual-write
 * kaybı imkânsız: vaka varsa yayınlanmamış outbox satırı da vardır.
 * (2) Relay, bekleyen satırı Kafka'ya basar, broker ack'inden SONRA satırı
 * published işaretler; event topic'e caseId key'i ile ulaşır.
 * Scheduler testte fiilen kapalıdır (relay-delay-ms: 600000) — relay elle tetiklenir.
 * Broker gerçek Kafka Testcontainer'dır; embedded broker veya localhost bağımlılığı yoktur.
 */
class OutboxRelayIntegrationTest extends ContainerizedIntegrationTest {

    @Value("${spring.kafka.bootstrap-servers}")
    private String kafkaBootstrapServers;

    @Autowired
    private CaseService caseService;

    @Autowired
    private OutboxRelay outboxRelay;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @Test
    void vakaYaratilincaAtomikOlarakOutboxSatiriDaOlusur() {
        outboxEventRepository.deleteAll();   // izolasyon: sadece bu testin satırını ölç

        Case created = caseService.create("Sokak lambası yanmıyor", "3 gündür karanlık",
                CaseCategory.LIGHTING, "Bahnhofstrasse 10", "vatandas@example.ch");

        List<OutboxEvent> rows = outboxEventRepository.findAll();
        assertThat(rows).hasSize(1);
        OutboxEvent row = rows.get(0);
        assertThat(row.isPublished()).isFalse();
        assertThat(row.getPublishedAt()).isNull();
        assertThat(row.getEventType()).isEqualTo("CaseCreated");
        assertThat(row.getAggregateId()).isEqualTo(created.getId());
        assertThat(row.getPayload()).contains("LIGHTING");
        assertThat(row.getCreatedAt()).isNotNull();
    }

    @Test
    void relayBekleyenEventiTopiceBasarVeSatiriPublishedIsaretler() {
        try (Consumer<String, CaseCreatedEvent> consumer = caseCreatedConsumer()) {

            outboxEventRepository.deleteAll();
            Case created = caseService.create("Çöp kutusu taşmış", "Park yanındaki kutu dolu",
                    CaseCategory.WASTE, "Seepromenade 4", "vatandas@example.ch");

            outboxRelay.publishPending();

            // Satır, ancak broker ack'inden sonra published olur (at-least-once)
            OutboxEvent row = outboxEventRepository.findAll().get(0);
            assertThat(row.isPublished()).isTrue();
            assertThat(row.getPublishedAt()).isNotNull();

            // Event topic'e ulaştı, key = caseId string'i (vaka bazında sıra garantisi).
            // NOT: paylaşılan Testcontainer broker'da önceki testlerden event'ler olabilir.
            // Bu yüzden "ilk kayıt" değil, BU TESTİN vakasına ait kayıt filtrelenir
            // (order-independent).
            List<ConsumerRecord<String, CaseCreatedEvent>> all = recordsForCase(consumer, created.getId());
            assertThat(all).anySatisfy(record -> {
                assertThat(record.key()).isEqualTo(created.getId().toString());
                assertThat(record.value().caseId()).isEqualTo(created.getId());
                assertThat(record.value().category()).isEqualTo(CaseCategory.WASTE);
            });
        }
    }

    private Consumer<String, CaseCreatedEvent> caseCreatedConsumer() {
        Map<String, Object> properties = new HashMap<>();
        properties.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafkaBootstrapServers);
        properties.put(ConsumerConfig.GROUP_ID_CONFIG, "outbox-verification-" + UUID.randomUUID());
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
