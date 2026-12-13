#!/usr/bin/env bash
# Doble Parsi - create the custom release keystore (once).
# Copyright (c) 2026 QW-AI-Code - https://github.com/QW-AI-Code
#
#   bash scripts/create-keystore.sh [file.jks] [alias]
#
# Writes:
#   <file.jks>            the release keystore   (KEEP IT SAFE, NEVER COMMIT IT)
#   keystore.properties   for local "gradle assembleRelease" (git-ignored)
#   keystore.base64.txt   the value of the KEYSTORE_BASE64 GitHub secret (git-ignored)
#
# Every future update must be signed with this same keystore, otherwise Android
# refuses to install it over the installed version.
set -euo pipefail

STORE="${1:-dobleparsi-release.jks}"
ALIAS="${2:-dobleparsi}"

if ! command -v keytool >/dev/null 2>&1; then
  echo "keytool was not found. Install a JDK 17 (or use Android Studio's JBR) and add its bin folder to PATH." >&2
  exit 1
fi
if [ -e "$STORE" ]; then
  echo "$STORE already exists. Refusing to overwrite a release key." >&2
  exit 1
fi

read -r -s -p "Keystore password (at least 8 characters): " PASS; echo
read -r -s -p "Repeat the password: " PASS2; echo
if [ "$PASS" != "$PASS2" ] || [ "${#PASS}" -lt 8 ]; then
  echo "The passwords differ or are shorter than 8 characters." >&2
  exit 1
fi
read -r -p "Your name or organisation for the certificate [QW-AI-Code]: " ORG
ORG="${ORG:-QW-AI-Code}"

# PKCS12 uses one password for the store and the key.
keytool -genkeypair -v \
  -keystore "$STORE" -storetype PKCS12 \
  -alias "$ALIAS" -keyalg RSA -keysize 4096 -validity 36500 \
  -storepass "$PASS" -keypass "$PASS" \
  -dname "CN=Doble Parsi Release, OU=$ORG, O=$ORG, C=IR"

umask 077
cat > keystore.properties <<EOF
storeFile=$STORE
storePassword=$PASS
keyAlias=$ALIAS
keyPassword=$PASS
EOF

if base64 --help 2>&1 | grep -q -- '-w'; then
  base64 -w 0 "$STORE" > keystore.base64.txt
else
  base64 -i "$STORE" | tr -d '\n' > keystore.base64.txt
fi

SHA=$(keytool -list -v -keystore "$STORE" -storepass "$PASS" -alias "$ALIAS" | sed -n 's/.*SHA256: //p' | head -n 1)

cat <<EOF

Done. Release keystore: $STORE (alias: $ALIAS)
Certificate SHA-256: $SHA

1) Back up $STORE and its password in two safe places. Losing it means no more updates.
2) Local signed release:    gradle assembleRelease   (reads keystore.properties)
3) GitHub: Settings -> Secrets and variables -> Actions -> New repository secret
     KEYSTORE_BASE64   = the content of keystore.base64.txt
     KEYSTORE_PASSWORD = your password
     KEY_ALIAS         = $ALIAS
     KEY_PASSWORD      = your password
   and, under Variables, EXPECTED_CERT_SHA256 = $SHA (the workflow then refuses any other key)
   With the GitHub CLI:  gh secret set KEYSTORE_BASE64 < keystore.base64.txt
4) Delete keystore.base64.txt once the secret is saved.
EOF
