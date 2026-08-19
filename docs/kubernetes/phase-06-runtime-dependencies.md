# Kubernetes Faz 06 — Runtime Secret, PostgreSQL ve Kafka bağımlılıkları

## Amaç

MeldeHub backend'inin çalışması için gereken runtime ayarlarını, güvenli
secret'ları, PostgreSQL kalıcı verisini ve Kafka mesajlaşma altyapısını yerel
Kubernetes cluster'ında tekrarlanabilir biçimde tanımlamak.

## Kapsam

- Gizli olmayan bağlantı ayarları için `meldehub-runtime-config` ConfigMap.
- Git'e yazılmayan `meldehub-backend-runtime` Secret'ın yerel oluşturma betiği.
- Tek kopyalı, PVC bağlı PostgreSQL StatefulSet ve client/headless Service'leri.
- Tek broker KRaft Kafka StatefulSet ve client/headless Service'leri.
- Backend Deployment'ın DB/Kafka adreslerini ConfigMap'ten alması.

## Kapsam dışı

- Production PostgreSQL veya Kafka yüksek erişilebilirlik topolojisi.
- Secret değerini Git, image, log veya dokümana koymak.
- Ingress, TLS, dış dünyaya port açma ve NetworkPolicy.
- Backend Deployment'ını bağımlılıkların canlı doğrulaması tamamlanmadan
  uygulamak.

## Kabul kriterleri

1. Tüm manifestler Kubernetes API server-side dry-run doğrulamasından geçer.
2. Runtime Secret manifestte veya Git geçmişinde gerçek değer taşımaz;
   betik değerleri ekrana basmadan cluster'a yazar.
3. PostgreSQL ve Kafka için kalıcı disk isteği (`PersistentVolumeClaim`)
   StatefulSet ile tanımlıdır.
4. Backend DNS isimlerini (`meldehub-postgres`, `meldehub-kafka`) ConfigMap
   üzerinden alır; `localhost` veya Pod IP'si kullanılmaz.
5. PostgreSQL/Kafka Pod'ları Ready olur, ilgili Service EndpointSlice'ları
   dolu görünür. Ancak bunun ardından backend Service/Deployment uygulanır.
6. PostgreSQL probe'ları kullanıcı veya veritabanı adını sabit YAML değeri
   olarak tekrar etmez; aynı runtime environment değerlerini kullanır.

## Production sınırı

Bu manifestler Docker Desktop üzerindeki tek node'lu öğrenme ortamı içindir.
Production'da PostgreSQL için yönetilen RDS/Aurora ya da işletilen HA cluster,
Kafka için MSK/Confluent Cloud veya uzman ekipçe işletilen çok broker'lı Strimzi
cluster tercih edilir. Tek PostgreSQL Pod'u ve replication factor `1`, node veya
disk kaybına dayanıklı değildir.

## Uygulama sırası

```text
1. Namespace
2. Runtime ConfigMap
3. Runtime Secret (Git dışından)
4. PostgreSQL Service + StatefulSet + PVC
5. Kafka Service + StatefulSet + PVC
6. PostgreSQL/Kafka Ready ve EndpointSlice doğrulaması
7. Backend Service + Deployment
8. Backend Ready ve EndpointSlice doğrulaması
```

Bir Service'in oluşması, uygulamanın çalıştığı anlamına gelmez. Service'in
trafik göndereceği Ready endpoint ancak Pod çalışıp readiness probe'u geçince
oluşur.

## Canlı teşhis komutları

```bash
kubectl -n meldehub-dev get configmap,secret
kubectl -n meldehub-dev get statefulset,pod,pvc
kubectl -n meldehub-dev get service,endpointslice
kubectl -n meldehub-dev describe pod meldehub-postgres-0
kubectl -n meldehub-dev logs statefulset/meldehub-kafka
```

Secret'i doğrularken değerleri terminale yazdırmayız. Doğru soru şudur:

```bash
kubectl -n meldehub-dev get secret meldehub-backend-runtime
```

Bu komut Secret'ın var olduğunu gösterir; `kubectl get secret -o yaml` ise
base64 kodlu değerleri gösterebileceği için normal hata ayıklama akışında
kullanılmaz.

## Canlı kanıt ve selector arıza laboratuvarı

Yerel Docker Desktop cluster'ında PostgreSQL ve Kafka Pod'ları Ready oldu;
her iki Service'in EndpointSlice'ı ilgili Pod IP/portunu içerdi. PostgreSQL
Pod'u probe güncellemesiyle yeniden doğduğunda IP'si değişti fakat backend'in
kullandığı `meldehub-postgres` Service DNS adı değişmedi.

Backend iki replica ile Ready oldu. `meldehub-backend` EndpointSlice'ında iki
ayrı backend Pod adresi görüldü ve bir backend Pod içinden
`http://meldehub-backend:8080/readyz` çağrısı `{"status":"UP"}` döndü.

Service selector, eğitim için geçici olarak yanlış label'a alındı. Sonuç:

```text
Pod'lar: Running ve Ready
Service selector: yanlış
EndpointSlice: boş
Service çağrısı: HTTP=000 / connection failed
```

Ardından `kubectl apply -f k8s/base/backend-service.yaml` ile sürüm
kontrollü doğru selector geri yüklendi ve iki endpoint yeniden göründü. Bu,
Service'in Pod çalıştırmadığını; yalnızca label ile seçtiği Ready endpoint'lere
trafik yönlendirdiğini kanıtlar.

## Probe erişim sözleşmesi

Kubelet probe çağrılarında kullanıcı JWT'si taşımaz. Bu nedenle Spring
Security yalnızca `/actuator/health`, `/livez` ve `/readyz` sağlık uçlarına
anonim erişim verir. İş API'leri ve actuator'ın diğer endpoint'leri açık
değildir. Kararın ayrıntısı ADR-0014'tedir.
