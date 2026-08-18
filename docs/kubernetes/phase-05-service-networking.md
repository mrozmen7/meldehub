# Kubernetes Faz 05 — Backend Service ve küme içi ağ sözleşmesi

## Amaç

MeldeHub backend Pod'larına sabit bir küme içi isim üzerinden erişilmesini
sağlamak. Pod IP'leri geçicidir; frontend/proxy ve ilerideki diğer servisler
Pod IP'sine değil `meldehub-backend` Service'ine bağlanır.

## Kapsam

- `meldehub-dev` içinde `meldehub-backend` adlı `ClusterIP` Service tanımı.
- Service selector'ının backend Deployment Pod etiketleriyle eşleşmesi.
- Adlandırılmış `http` portunun (`8080`) Service üzerinden yayınlanması.
- Kubernetes DNS, EndpointSlice ve selector arızası için teşhis komutlarının
  belgelenmesi.

## Kapsam dışı

- Backend Deployment'ını bağımlılıklar olmadan cluster'a uygulamak.
- Service'i internetten yayınlamak (`NodePort`, `LoadBalancer`, Ingress).
- Frontend nginx konfigürasyonunu değiştirmek.
- PostgreSQL, Kafka ve runtime Secret oluşturmak; bunlar Faz 06'nın işidir.

## Kabul kriterleri

1. `backend-service.yaml`, Kubernetes API server-side dry-run doğrulamasından
   geçer.
2. Service `ClusterIP` türündedir; dış dünyaya port açmaz.
3. Service selector'ı Deployment'ın Pod şablonundaki
   `app.kubernetes.io/name: meldehub-backend` etiketiyle aynıdır.
4. `targetPort: http`, Deployment'taki adlandırılmış `http` container portuna
   gider; sayısal port kopyalamak yerine sözleşme adı kullanılır.
5. Manifestte sır, sabit Pod IP'si veya `latest` image etiketi bulunmaz.

## Ağ akışı

```text
Tarayıcı
  -> frontend/nginx (ileride Ingress)
  -> Service: meldehub-backend:8080
  -> yalnızca Ready backend Pod endpoint'leri
  -> Spring Boot container portu: http (8080)
```

Service, Pod yaratmaz ve Pod'u iyileştirmez. Deployment Pod yaratır;
readiness probe Pod'un endpoint olup olmayacağını belirler; Service yalnızca
hazır endpoint'ler arasında trafik yönlendirir.

## Normal doğrulama ve arıza teşhisi

```bash
# YAML biçimi ve Kubernetes alanları geçerli mi?
kubectl apply --dry-run=server -f k8s/base/backend-service.yaml

# Service hangi selector ile Pod arıyor?
kubectl -n meldehub-dev describe service meldehub-backend

# Deployment Pod'larının gerçek etiketleri neler?
kubectl -n meldehub-dev get pods --show-labels

# Service'in bulduğu ve trafik gönderebileceği Ready adresler
kubectl -n meldehub-dev get endpointslice \
  -l kubernetes.io/service-name=meldehub-backend
```

Faz 06'da backend Pod'ları Ready olduğunda, kontrollü selector arızası şöyle
çalışılacaktır: Service selector'ı geçici olarak yanlış bir değere alınır;
EndpointSlice'ın boş kaldığı görülür; `describe service` ve Pod etiketleri
karşılaştırılır; ardından doğru selector geri uygulanır. Bu deney production
manifestini kirletmeden, ayrı bir geçici manifest veya geri alınabilir patch
ile yapılacaktır.

## Production notu

`ClusterIP`, Service'in varsayılan ve yalnızca cluster içinden erişilebilen
türüdür. Production'da tarayıcı trafiği doğrudan backend Service'ine değil,
TLS, hostname ve yönlendirme politikasını yöneten Ingress/Gateway katmanına
gelir. CI image'ı registry'ye değişmez digest ile yayınlar; GitOps denetleyicisi
onaylı manifesti kümeye uygular. Yereldeki `kubectl apply` yalnızca eğitim
doğrulamasıdır.
