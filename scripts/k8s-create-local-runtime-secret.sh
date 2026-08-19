#!/usr/bin/env bash
# Yerel eğitim kümesi için runtime Secret oluşturur veya günceller.
# Secret değerleri Git'e yazılmaz ve terminale basılmaz.
set -euo pipefail

kubectl_bin="${KUBECTL_BIN:-kubectl}"
namespace="${K8S_NAMESPACE:-meldehub-dev}"

read -r -p "PostgreSQL kullanıcısı [meldehub]: " db_username
db_username="${db_username:-meldehub}"

read -r -s -p "PostgreSQL parolası (boş bırakırsan güvenli rastgele değer üretilir): " db_credential
printf '\n'
if [[ -z "${db_credential}" ]]; then
  db_credential="$(openssl rand -base64 36 | tr -d '\n')"
fi

read -r -s -p "JWT imzalama anahtarı (boş bırakırsan güvenli rastgele değer üretilir): " signing_material
printf '\n'
if [[ -z "${signing_material}" ]]; then
  signing_material="$(openssl rand -base64 48 | tr -d '\n')"
fi

"${kubectl_bin}" -n "${namespace}" create secret generic meldehub-backend-runtime \
  --from-literal="db-username=${db_username}" \
  --from-literal="db-password=${db_credential}" \
  --from-literal="jwt-secret=${signing_material}" \
  --dry-run=client -o yaml | "${kubectl_bin}" apply -f -

unset db_credential signing_material
printf 'Secret %s namespace içinde oluşturuldu/güncellendi. Değerler ekrana yazdırılmadı.\n' "${namespace}"
