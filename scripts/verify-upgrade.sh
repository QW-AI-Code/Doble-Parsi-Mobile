#!/usr/bin/env bash
# Doble Parsi - prove that a new APK installs over an old one without uninstalling.
# Copyright (c) 2026 QW-AI-Code - https://github.com/QW-AI-Code
#
#   bash scripts/verify-upgrade.sh OLD.apk NEW.apk     # same package, higher versionCode, same signer (or v3 rotation)
#   bash scripts/verify-upgrade.sh --print NEW.apk     # package, versionCode and certificate of one APK
#   bash scripts/verify-upgrade.sh --expect SHA NEW.apk  # the APK is signed with this exact certificate
#
# Android's rule: an update replaces the installed app only if the package name is
# the same, the versionCode is not lower, and the signing certificate is the same
# (or the new APK carries a signing-certificate lineage that includes the old one).
set -euo pipefail

tool() {
  if command -v "$1" >/dev/null 2>&1; then command -v "$1"; return 0; fi
  local sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
  local bt
  bt=$(ls -d "$sdk"/build-tools/* 2>/dev/null | sort -V | tail -n 1 || true)
  if [ -n "$bt" ] && [ -x "$bt/$1" ]; then echo "$bt/$1"; return 0; fi
  echo "$1 not found (install the Android build-tools)" >&2
  exit 2
}
APKSIGNER=$(tool apksigner)
AAPT2=$(tool aapt2)

certs() { "$APKSIGNER" verify --print-certs "$1" | sed -n 's/.*certificate SHA-256 digest: //p' | tr 'A-F' 'a-f' | sort -u; }
lineage() { { "$APKSIGNER" lineage --in "$1" --print-certs 2>/dev/null || true; } | sed -n 's/.*SHA-256 digest: //p' | tr 'A-F' 'a-f' | sort -u; }
# sed reads the whole stream (head would make aapt2 die of SIGPIPE under pipefail)
badging() { "$AAPT2" dump badging "$1" 2>/dev/null | sed -n '1p'; }
pkg() { badging "$1" | sed -n "s/.*name='\([^']*\)'.*/\1/p"; }
code() { badging "$1" | sed -n "s/.*versionCode='\([0-9]*\)'.*/\1/p"; }
name() { badging "$1" | sed -n "s/.*versionName='\([^']*\)'.*/\1/p"; }

describe() {
  echo "| APK | package | version | versionCode | signer SHA-256 |"
  echo "|---|---|---|---|---|"
  for apk in "$@"; do
    echo "| $(basename "$apk") | $(pkg "$apk") | $(name "$apk") | $(code "$apk") | \`$(certs "$apk" | sed -n '1p')\` |"
  done
}

case "${1:-}" in
  --print)
    describe "$2"
    exit 0
    ;;
  --throwaway)
    # The key the 1.2.0 workflow generated on every run when no secrets existed:
    # fixed DN, RSA 2048, private key discarded after the run. An APK signed with
    # it can never be updated in place by anything.
    info=$("$APKSIGNER" verify --verbose --print-certs "$2" 2>/dev/null || true)
    if printf '%s\n' "$info" | grep -q "certificate DN: CN=Doble Parsi, OU=QW-AI-Code, O=QW-AI-Code, C=IR" \
      && printf '%s\n' "$info" | grep -q "key size (bits): 2048"; then
      echo "$(basename "$2") is signed with the throw-away key of the 1.2.0 workflow."
      exit 0
    fi
    exit 1
    ;;
  --expect)
    want=$(echo "$2" | tr -d ': ' | tr 'A-F' 'a-f')
    if certs "$3" | grep -qx "$want"; then echo "Signed with the expected certificate."; exit 0; fi
    echo "Signed with another certificate than EXPECTED_CERT_SHA256." >&2
    exit 1
    ;;
esac

OLD="$1"
NEW="$2"
describe "$OLD" "$NEW"
echo ""
status=0

if [ "$(pkg "$OLD")" != "$(pkg "$NEW")" ]; then
  echo "FAIL: package name changed ($(pkg "$OLD") -> $(pkg "$NEW")); it would install as a second app."
  status=1
fi
if [ "$(code "$NEW")" -lt "$(code "$OLD")" ]; then
  echo "FAIL: versionCode went down ($(code "$OLD") -> $(code "$NEW")); Android refuses downgrades."
  status=1
fi

old_certs=$(certs "$OLD")
new_certs=$(certs "$NEW")
new_lineage=$(lineage "$NEW")
signed_ok=1
for cert in $old_certs; do
  if ! printf '%s\n%s\n' "$new_certs" "$new_lineage" | grep -qx "$cert"; then signed_ok=0; fi
done
if [ "$signed_ok" = 1 ]; then
  if printf '%s\n' "$new_certs" | grep -qx "$(printf '%s\n' "$old_certs" | sed -n '1p')"; then
    echo "OK: same signing certificate."
  else
    echo "OK: new key with a v3 rotation proof from the old certificate."
  fi
else
  echo "FAIL: the signing certificate changed and the new APK has no rotation proof from the old one."
  echo "      Users would have to uninstall the old version first."
  status=1
fi

[ "$status" = 0 ] && echo "RESULT: $(basename "$NEW") installs over $(basename "$OLD") without uninstalling."
exit "$status"
