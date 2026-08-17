# Kubernetes Faz 03 — Namespace Temeli

## Amaç

MeldeHub'ın yerel Docker Desktop Kubernetes kümesinde çalışacak kaynakları için
tekrarlanabilir ve sürüm kontrollü bir başlangıç noktası oluşturmak.

## Kapsam

- `k8s/base/namespace.yaml` manifestini eklemek.
- Yerel geliştirme kaynaklarını `meldehub-dev` namespace'i altında
  izole etmeye başlamak.
- Manifest klasörü sözleşmesini ADR, code-map ve glossary'de kaydetmek.

## Kapsam dışı

- Backend, frontend, PostgreSQL veya Kafka'yı Kubernetes'e dağıtmak.
- Secret, Service, Ingress, autoscaling ya da production GitOps kurmak.
- Production kümesine erişmek veya deploy yapmak.

## Kabul kriterleri

1. Namespace manifesti geçerli Kubernetes YAML'ıdır ve sunucu taraflı dry-run
   doğrulamasından geçer.
2. Uygulandığında `meldehub-dev` namespace'i, MeldeHub ve development
   etiketleriyle görünür.
3. Yeni klasör yapısı repository memory içinde belgelenmiştir.
4. Bu değişikliğin doğrulama kanıtı task sonunda `engineering-graph/checkpoints/evidence.md`
   dosyasına yazılır.

## Çalıştırma sözleşmesi

Bu fazdaki `kubectl apply`, yalnızca geliştiricinin Docker Desktop üzerindeki
yerel kümesine yapılır. Production ortamında manifestler onaylı pull request ve
GitOps teslim hattı üzerinden uygulanacaktır.
