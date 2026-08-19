# ADR 0013 — Yerel cluster runtime bağımlılıkları ve secret teslimi

- **Durum (Status):** Kabul edildi
- **Tarih:** 2026-08-18

## Bağlam

Backend Deployment, PostgreSQL, Kafka ve üç gizli değere ihtiyaç duyar.
Pod içindeki `localhost` yalnızca Pod'un kendisidir; Docker Compose servis
isimleri Kubernetes DNS'inde yoktur. Veritabanı ve Kafka yeniden başladığında
verilerini korumalı, fakat sırlar Git'e girmemelidir.

## Karar

1. Gizli olmayan bağlantı sözleşmesi `meldehub-runtime-config` ConfigMap'te
   tutulur. Backend `meldehub-postgres` ve `meldehub-kafka` Service DNS
   isimlerini ConfigMap üzerinden alır.
2. `meldehub-backend-runtime` Secret, manifest yerine yerel etkileşimli betik
   ile oluşturulur. Betik DB parolası/JWT anahtarını terminale yazmaz; boş
   bırakılan değerleri `openssl rand` ile üretir.
3. PostgreSQL ve Kafka yerel eğitim cluster'ında birer StatefulSet ve PVC ile
   tanımlanır. Her ikisinin de bir headless Service'i (stabil StatefulSet
   kimliği) ve client `ClusterIP` Service'i (uygulama bağlantısı) vardır.
4. Kafka tek broker KRaft modunda çalışır ve replication factor `1` kullanır.
   Bu yalnızca öğrenme ortamıdır; production dayanıklılığı iddia edilmez.
5. Backend manifesti bağımlılıklar Ready olmadan uygulanmaz. Kafka kesintisi
   backend readiness'ini bozmaz; transactional outbox ile vaka kaydı
   PostgreSQL'e kabul edilmeye devam eder.

## Sonuçlar

- (+) Pod IP'leri veya yeniden başlatmalar backend bağlantı sözleşmesini bozmaz.
- (+) PostgreSQL/Kafka verisi Pod yaşam döngüsünden bağımsız PVC üzerinde kalır.
- (+) DB parolası ve JWT anahtarı Git/image/plain manifest içinde bulunmaz.
- (-) Yerel disk PVC'leri ve tek node, node/disk kaybına karşı dayanıklı değildir.
- (-) Kafka StatefulSet'i gerçek broker işletme süreçlerinin yalnızca küçük bir
  modelidir; TLS, ACL, çok broker quorum, rebalancing ve upgrade yönetimi yoktur.

## Alternatifler

- **Secret değerlerini `stringData` ile YAML'a koymak:** reddedildi; Git geçmişi
  kalıcıdır ve base64 şifreleme değildir.
- **PostgreSQL/Kafka'yı Deployment olarak tanımlamak:** reddedildi; kalıcı kimlik
  ve disk gereksinimlerini yanlış modeller.
- **Backend'in compose `postgres`/`kafka` isimlerini veya localhost'u kullanması:**
  reddedildi; Kubernetes DNS sınırını ve Pod ağ modelini ihlal eder.
- **Production için bu tek-node manifestlerini kullanmak:** reddedildi; yönetilen
  hizmet veya çok düğümlü, izlenen bir platform seçilmelidir.
