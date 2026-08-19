# ADR 0014 — Kubernetes probe uç noktaları için anonim erişim kuralı

- **Durum (Status):** Kabul edildi
- **Tarih:** 2026-08-19

## Bağlam

Kubernetes kubelet'i backend Pod'unun `/livez` ve `/readyz` uçlarına HTTP
probe gönderir; bu isteklerde kullanıcı JWT'si bulunmaz. MeldeHub Security
filter chain'i yalnızca `/actuator/health` yolunu açık bıraktığı için canlı
cluster'da probe'lar `401 Unauthorized` aldı. Process çalışmasına rağmen Pod
Ready olmadı ve Service endpoint'ine eklenmedi.

## Karar

1. `/actuator/health`, `/livez` ve `/readyz` anonim erişime açıktır.
2. Bu uçlar yalnızca sağlık durumu döndürür; iş verisi, yönetim işlemi veya
   actuator'ın tüm yüzeyi açılmaz.
3. Güvenlik entegrasyon testi üç endpoint'in de tokensız `200` döndüğünü
   doğrular. Test kaynak konfigürasyonu, main dosyayı gölgelediği için probe
   path ayarlarını ayrıca içerir.
4. Uygulama API'leri JWT ve rol yetkisiyle korunmaya devam eder.

## Sonuçlar

- (+) Kubelet doğru health sinyalini alır; Ready Pod'lar Service endpoint'ine
  girer.
- (+) DB kesintisi readiness'i düşürürken liveness yanlışlıkla restart
  fırtınası başlatmaz.
- (-) Sağlık sonucu ağdan görülebilir; response detayı minimal tutulur ve
  gelecekte NetworkPolicy/Ingress sınırı ile erişim daraltılır.

## Alternatifler

- **Kubernetes probe'una JWT eklemek:** Reddedildi. Kubelet kullanıcı oturumu
  değildir; token yenileme/dağıtma operasyonel ve güvenlik açısından yanlıştır.
- **Probe'u kaldırmak:** Reddedildi. Running process ile trafik almaya hazır
  uygulamayı ayırt etme yeteneği kaybolur.
- **Tüm actuator endpoint'lerini açmak:** Reddedildi. Gereksiz bilgi ve yönetim
  yüzeyi açar.
