# ADR 0012 — Backend Service ve küme içi ağ sözleşmesi

- **Durum (Status):** Kabul edildi
- **Tarih:** 2026-08-18

## Bağlam

MeldeHub backend Deployment'ı iki geçici Pod IP'si üretecektir. Pod yeniden
başlatıldığında veya scale edildiğinde IP değişebilir. Nginx/proxy ya da başka
bir uygulamanın bu IP'leri bilmesi, arızada erişimin kopmasına neden olur.

## Karar

1. Backend için `meldehub-dev` namespace'inde `meldehub-backend` adlı
   `ClusterIP` Service tanımlanır.
2. Service, backend Pod'larını yalnızca
   `app.kubernetes.io/name: meldehub-backend` selector'ı ile bulur. Bu etiket,
   Deployment selector'ı ve Pod template etiketiyle aynı sözleşmedir.
3. Service portu `8080`, hedefi ise Deployment'taki adlandırılmış `http`
   container portudur. Service tüketicileri Pod IP'si yerine kısa Kubernetes
   DNS adını (`meldehub-backend`) kullanır.
4. Readiness başarısız Pod Service endpoint'ine dahil edilmez. Service health
   kontrolü veya Pod yeniden başlatma sorumluluğu üstlenmez.
5. Bu fazda Service yalnızca manifest olarak hazırlanır ve dry-run ile
   doğrulanır. Backend bağımlılıkları Faz 06'da hazır olmadan gerçek trafik
   kanıtı iddia edilmez.

## Sonuçlar

- (+) Replica sayısı ve Pod IP'leri değişse de tüketicilerin adresi sabit kalır.
- (+) Ready olmayan backend Pod'larına yeni trafik gitmez.
- (+) `ClusterIP` gereksiz dış saldırı yüzeyi açmaz.
- (-) Selector veya Pod label'ı uyuşmazsa Service'in endpoint'i boş kalır;
  Pod'lar çalışıyor görünse bile erişim olmaz. Bu durum `EndpointSlice`,
  `describe service` ve `get pods --show-labels` ile teşhis edilir.
- (-) Service tek başına TLS, kullanıcı erişimi veya HTTP path routing sağlamaz;
  bunlar ileride Ingress/Gateway katmanının sorumluluğudur.

## Alternatifler

- **Pod IP'sine doğrudan bağlanmak:** Reddedildi. IP yaşam döngüsü geçicidir
  ve replikalarda yük dağıtımı sağlamaz.
- **NodePort ile backend'i açmak:** Reddedildi. Yerel debug için yararlı olsa da
  her node'da port açar; normal servisler arası iletişimde gereksizdir.
- **LoadBalancer ile backend'i doğrudan internete açmak:** Reddedildi. Bulut
  sağlayıcısı kaynağı ve maliyeti getirir; TLS/routing politikası için doğru
  giriş katmanı değildir.
