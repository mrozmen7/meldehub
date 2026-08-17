# ADR 0010 — Kubernetes manifest temeli ve yerel namespace

- **Durum (Status):** Kabul edildi
- **Tarih:** 2026-08-17

## Bağlam (Context)

MeldeHub Docker Compose ile yerelde çalışabiliyor. Kubernetes eğitiminde ve
sonraki platformlaşma adımlarında kaynakların tekrarlanabilir, gözden
geçirilebilir ve sürüm kontrollü tanımları gerekir. Docker Desktop üzerinde
tek düğümlü bir Kubernetes kümesi mevcuttur; bu küme production yüksek
erişilebilirlik ortamı değildir.

## Karar (Decision)

1. Kubernetes tanımları repository kökünde `k8s/` altında tutulacak; yeniden
   kullanılabilir temel kaynaklar `k8s/base/` altında başlayacak.
2. İlk yerel çalışma alanı `meldehub-dev` namespace'idir. MeldeHub'a ait
   kaynaklar bu namespace'e açıkça yerleştirilecek; varsayılan (`default`)
   namespace kullanılmayacak.
3. Namespace, Kubernetes'in önerilen uygulama etiketleriyle
   (`app.kubernetes.io/name`, `app.kubernetes.io/part-of`) ve
   `environment: development` etiketiyle tanımlanacak.
4. Bu fazda `kubectl apply` yalnızca Docker Desktop'taki yerel eğitim kümesine
   yapılabilir. Production'a dağıtım, image registry, onaylı pull request,
   CI kontrolleri ve GitOps teslimi kurulmadan yapılmayacak.
5. Backend Deployment, Service, Secret, PostgreSQL ve Kafka bu kararın
   kapsamı dışındadır; sonraki fazlarda ayrı manifest ve ayrı ADR gerekçesiyle
   ele alınacaktır.

## Sonuçlar (Consequences)

- (+) Kubernetes kaynağı makinedeki gizli GUI ayarı değil, incelenebilir kod
  olur; ekipte aynı sonucu üretmek kolaylaşır.
- (+) `meldehub-dev` kaynakları sistem kaynaklarından ve ilerideki ortam
  kaynaklarından isim düzeyinde ayrılır.
- (+) Etiketler, ileride Service seçicileri, gözlemlenebilirlik ve maliyet/
  kaynak raporları için ortak kimlik sağlar.
- (-) Yerel `kubectl apply` ile repository'deki istenen durum kısa süreliğine
  farklılaşabilir. Bu nedenle her uygulama manifestten ve doğrulama komutuyla
  yapılır; production için GitOps hedeflenir.
- (-) Tek node'lu Docker Desktop kümesi node kaybına dayanıklı değildir;
  burada öğrenilen manifestler production topolojisi kanıtı sayılmaz.

## Alternatifler

- **`default` namespace kullanmak:** Reddedildi. Küçük denemelerde hızlıdır
  fakat uygulama sınırını belirsizleştirir ve gerçek ekip ortamlarında hata
  ayıklamayı zorlaştırır.
- **Manifestsiz, sadece Docker Desktop GUI ile kaynak oluşturmak:** Reddedildi.
  Tekrarlanabilirlik, code review ve Git geçmişi kaybolur.
- **İlk adımdan Helm chart kullanmak:** Ertelendi. Helm üretimde yararlı
  olabilir; önce yalın Kubernetes nesnelerinin ne yaptığını öğrenmek ve
  küçük yüzey alanını doğrulamak daha güvenlidir.
