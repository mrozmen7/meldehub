# Test ortamında Kafka context izolasyonu

## Amaç

MeldeHub'ın context ve web testlerini Docker, ağ veya harici Kafka broker'ı
gerektirmeden çalıştırmak; Kafka davranışını doğrulayan entegrasyon testlerinin
ise kendi `@EmbeddedKafka` broker'ını kullanmaya devam etmesini sağlamak.

## Kapsam

- Yalnızca `backend/src/test/resources/application.yml` içinde Kafka topic
  yönetiminin test bağlamında otomatik başlatılmasını kapatmak.
- Yerel ve GitHub Actions kalite kapısının sıfır harici Kafka önkoşuluyla
  çalışmasını doğrulamak.

## Kapsam dışı

- Production Kafka ayarını, Docker Compose ağını veya uygulama kodunu
  değiştirmek.
- `@EmbeddedKafka` entegrasyon testlerini mock ile değiştirmek.

## Kabul kriterleri

1. Bağlam testi hosttaki `localhost:9092` Kafka'sı olmadan geçer.
2. Tüm kalite kapısı (`clean verify`, frontend build/test) yeşildir.
3. Kafka olay entegrasyon testleri gerçek embedded broker ile çalışmayı sürdürür.
