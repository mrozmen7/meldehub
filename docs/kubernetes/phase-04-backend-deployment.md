# Kubernetes Faz 04 — Backend Deployment ve sağlık sözleşmesi

## Amaç

MeldeHub Spring Boot backend'i için tekrarlanabilir bir Kubernetes Deployment
tanımı ve doğru liveness/readiness probe sözleşmesi oluşturmak.

## Kapsam

- Spring Boot Actuator'a `/livez` ve `/readyz` sağlık uçlarını eklemek.
- İki stateless backend kopyasını, rolling update, kaynak sınırları ve pod
  güvenlik ayarlarıyla tanımlamak.
- PostgreSQL ve Kafka'nın ileride aynı namespace'teki Service DNS adlarıyla
  kullanılacağını açıkça tanımlamak.

## Kapsam dışı

- PostgreSQL, Kafka, Secret, Service veya Ingress kaynaklarını oluşturmak.
- Eksik bağımlılıklarla backend Pod'unu local cluster'a uygulamak.
- Production kapasite değerleri veya autoscaling kararı almak.

## Kabul kriterleri

1. `backend-deployment.yaml` Kubernetes API server-side dry-run doğrulamasından geçer.
2. Liveness, readiness ve startup probe farklı amaçlarla tanımlıdır.
3. Liveness dış bağımlılık kesintisinde Pod'u yeniden başlatmaz; readiness ise
   DB yokken Pod'a trafik gönderilmesini engeller. Kafka kesintisi outbox
   tarafından telafi edildiği için backend'i trafikten çıkarmaz.
4. Deployment, non-root kullanıcı, kaynak request/limit ve rolling update
   stratejisi tanımlar.
5. Tüm Java ve Angular kalite kapıları ile security scan yeşildir.

## Uygulama sırası

Bu manifest ancak Faz 06'da PostgreSQL, Kafka ve runtime Secret'ları
`meldehub-dev` içinde hazır olduğunda uygulanır. Kubernetes'te YAML'ın kabul
edilmesi, uygulamanın iş bağımlılıkları olmadan çalıştığı anlamına gelmez.
Yerel image etiketi yalnızca eğitim içindir; production'da CI'ın ürettiği
commit SHA veya image digest'i kullanılır, `latest` kullanılmaz.
