# ADR 0011 — Backend Deployment, probe ve bağımlılık sözleşmesi

- **Durum (Status):** Kabul edildi
- **Tarih:** 2026-08-17

## Bağlam

MeldeHub backend stateless JWT kullanır (ADR-0009) ve iki kopya halinde
çalışabilir. Ancak PostgreSQL ile Kafka olmadan işlevsel değildir. Tek
`/actuator/health` endpoint'ini hem liveness hem readiness için kullanmak,
bağımlılık kesintisinde sağlıklı process'lerin yeniden başlatılmasına ve
restart fırtınasına yol açabilir.

## Karar

1. Backend Deployment iki replica ve `RollingUpdate` (`maxUnavailable: 0`,
   `maxSurge: 1`) ile tanımlanır.
2. Spring Boot `/livez` yalnızca process canlılığını temsil eder; liveness ve
   startup probe bunu kullanır. `/readyz`, readiness state ile DB health'ini
   içerir; Service yalnızca hazır Pod'lara trafik yollar. Kafka outbox ile
   telafi edilebilir olduğundan Kafka health'i readiness'e alınmaz.
3. Pod, image'daki doğrulanmış `999:999` non-root kullanıcısıyla, varsayılan
   seccomp profili, düşürülmüş Linux capability'leri ve salt-okunur root
   dosya sistemiyle çalışır. Java için yazılabilir `/tmp` emptyDir sağlanır.
4. Runtime Secret commit edilmez. Deployment DB kullanıcı/parolası ve JWT
   anahtarını sonraki fazda oluşturulacak `meldehub-backend-runtime` Secret'ından
   alır. PostgreSQL ve Kafka için Kubernetes Service DNS adları kullanılır.
5. Bu Deployment bağımlılıklar hazır olmadan gerçek cluster'a uygulanmaz.

## Sonuçlar

- (+) Rolling update'te hazır backend sayısı düşmez; kullanıcı trafiği kesilmez.
- (+) DB kesintisi Pod öldürme döngüsüne değil, trafikten çıkarılmaya yol açar;
  Kafka kesintisinde outbox ile vaka kabulü devam eder.
- (+) Gizli değerler image, Git ve plain YAML içinde bulunmaz.
- (-) İki replica kaynak tüketimini artırır; request/limit değerleri yerel başlangıç
  profili olup production'da ölçüm ve load test ile yeniden ayarlanmalıdır.
- (-) Secret veya bağımlılık Service'leri eksikken Pod `CreateContainerConfigError`
  veya readiness başarısızlığı verir; bu bilinçli uygulama sırası ile önlenir.

## Alternatifler

- **Tek `/actuator/health` endpoint'ini tüm probe'larda kullanmak:** reddedildi;
  dış bağımlılık kesintisinde restart fırtınası riski yaratır.
- **Secret'ı manifestte `stringData` olarak saklamak:** reddedildi; Git geçmişi
  kalıcıdır ve Secret base64 şifreleme değildir.
- **Backend'i `localhost` PostgreSQL/Kafka'ya bağlamak:** reddedildi; Pod içindeki
  localhost yalnızca o Pod'dur, gerçek cluster DNS modelini bozar.
