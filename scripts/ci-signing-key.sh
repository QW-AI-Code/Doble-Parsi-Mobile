#!/usr/bin/env bash
# Doble Parsi - release signing key for GitHub Actions, with no manual setup.
# Copyright (c) 2026 QW-AI-Code - https://github.com/QW-AI-Code
#
# Where the key comes from, in this order:
#   1. repository secrets KEYSTORE_BASE64 + KEYSTORE_PASSWORD + KEY_ALIAS (+ KEY_PASSWORD),
#      if you ever add them yourself;
#   2. the key kept in the private draft release "signing-key" of this repository;
#   3. nothing yet (first run): a new key is created, stored in that draft release
#      and used. Every later run reuses it, so every update installs in place.
#
# Draft releases and their files are visible only to people with write access to
# the repository. GitHub does not let a workflow create secrets itself, so a
# draft release is the private storage a workflow can write to on its own.
#
# Result: release.keystore in the working directory, KEYSTORE_FILE,
# KEYSTORE_PASSWORD, KEY_ALIAS and KEY_PASSWORD in $GITHUB_ENV (masked in logs),
# and the step outputs signed=true / source=...
set -euo pipefail

TAG="signing-key"
KS="release.keystore"
REPO="${GITHUB_REPOSITORY:?GITHUB_REPOSITORY is not set}"
export GH_REPO="$REPO"
OUT="${GITHUB_OUTPUT:-/dev/null}"
SUMMARY="${GITHUB_STEP_SUMMARY:-/dev/null}"

fail() {
  echo "::error title=Release signing key::$1"
  exit 1
}

use_key() {   # $1 store secret, $2 alias, $3 key secret, $4 where it came from
  echo "::add-mask::$1"
  [ "$3" = "$1" ] || echo "::add-mask::$3"
  keytool -list -keystore "$KS" -storepass "$1" -alias "$2" >/dev/null 2>&1 \
    || fail "The signing key ($4) does not open with its stored values."
  {
    echo "KEYSTORE_FILE=$KS"
    echo "KEYSTORE_PASSWORD=$1"
    echo "KEY_ALIAS=$2"
    echo "KEY_PASSWORD=$3"
  } >> "${GITHUB_ENV:?GITHUB_ENV is not set}"
  sha=$(keytool -list -v -keystore "$KS" -storepass "$1" -alias "$2" 2>/dev/null \
    | sed -n 's/^[[:space:]]*SHA256:[[:space:]]*//p' | sed -n '1p')
  echo "signed=true" >> "$OUT"
  echo "source=$4" >> "$OUT"
  {
    echo "### Release signing key"
    echo ""
    echo "Source: **$4**"
    echo ""
    echo "Certificate SHA-256: \`$sha\`"
  } >> "$SUMMARY"
  echo "Release signing key ready ($4). Certificate SHA-256: $sha"
}

# ── 1. repository secrets ────────────────────────────────────────────────
if [ -n "${KEYSTORE_BASE64:-}" ]; then
  if [ -z "${SECRET_KEYSTORE_PASSWORD:-}" ] || [ -z "${SECRET_KEY_ALIAS:-}" ]; then
    fail "KEYSTORE_BASE64 is set, but KEYSTORE_PASSWORD or KEY_ALIAS is missing. Add them, or delete KEYSTORE_BASE64 to use the automatic key."
  fi
  printf '%s' "$KEYSTORE_BASE64" | tr -d ' \r\n\t' | base64 -d > "$KS" 2>/dev/null \
    || fail "The KEYSTORE_BASE64 secret is not valid base64."
  use_key "$SECRET_KEYSTORE_PASSWORD" "$SECRET_KEY_ALIAS" "${SECRET_KEY_PASSWORD:-$SECRET_KEYSTORE_PASSWORD}" "repository secrets"
  exit 0
fi

: "${GH_TOKEN:?GH_TOKEN is not set}"

# ── 2. the key kept in the private draft release ─────────────────────────
found=$(gh api "repos/$REPO/releases?per_page=100" --paginate \
  --jq '.[] | select(.tag_name == "signing-key") | "\(.id) \(.draft)"' | sed -n '1p')

if [ -n "$found" ]; then
  release_id="${found%% *}"
  is_draft="${found##* }"
  if [ "$is_draft" != "true" ]; then
    fail "The \"$TAG\" release was published, so the signing key is public now. Delete that release on the Releases page and run the workflow again: a new key is made (users reinstall once)."
  fi
  asset_id() {
    gh api "repos/$REPO/releases/$release_id/assets?per_page=100" \
      --jq ".[] | select(.name == \"$1\") | .id" | sed -n '1p'
  }
  ks_id=$(asset_id signing.keystore)
  env_id=$(asset_id signing.env)
  if [ -z "$ks_id" ] || [ -z "$env_id" ]; then
    fail "The draft release \"$TAG\" is missing signing.keystore or signing.env. Upload both files again from your backup."
  fi
  gh api -H "Accept: application/octet-stream" "repos/$REPO/releases/assets/$ks_id" > "$KS"
  gh api -H "Accept: application/octet-stream" "repos/$REPO/releases/assets/$env_id" > signing.env
  store_value=$(sed -n 's/^STORE_PASSWORD=//p' signing.env | tr -d '\r')
  key_alias=$(sed -n 's/^KEY_ALIAS=//p' signing.env | tr -d '\r')
  rm -f signing.env
  if [ -z "$store_value" ] || [ -z "$key_alias" ]; then
    fail "signing.env in the draft release \"$TAG\" is damaged. Upload it again from your backup."
  fi
  use_key "$store_value" "$key_alias" "$store_value" "automatic key (private draft release \"$TAG\")"
  exit 0
fi

# ── 3. first run: create the key and keep it ─────────────────────────────
key_alias="dobleparsi"
store_value=$(openssl rand -hex 24)
echo "::add-mask::$store_value"
rm -f "$KS"
keytool -genkeypair -keystore "$KS" -storetype PKCS12 -alias "$key_alias" \
  -keyalg RSA -keysize 4096 -validity 36500 \
  -storepass "$store_value" -keypass "$store_value" \
  -dname "CN=Doble Parsi Release, OU=QW-AI-Code, O=QW-AI-Code, C=IR" >/dev/null 2>&1 \
  || fail "keytool could not create the signing key."

mkdir -p .signing-upload
cp "$KS" .signing-upload/signing.keystore
printf 'KEY_ALIAS=%s\nSTORE_PASSWORD=%s\n' "$key_alias" "$store_value" > .signing-upload/signing.env
notes="Private release signing key of this app, created automatically by the build workflow.

- Draft releases are visible only to people with write access to this repository.
- Never publish this release and never delete it: every future update must be signed with this key, otherwise users would have to uninstall the app.
- Download both files once and keep a backup somewhere safe."
gh release create "$TAG" --draft --title "Signing key (private, do not publish)" --notes "$notes" \
  .signing-upload/signing.keystore .signing-upload/signing.env >/dev/null \
  || { rm -rf .signing-upload; fail "Could not store the new key in a draft release. The workflow needs \"permissions: contents: write\"."; }
rm -rf .signing-upload
echo "::notice title=New signing key::A release signing key was created and stored in the private draft release \"$TAG\". Download its two files once and keep them as a backup."
{
  echo "> A new signing key was created and stored in the private draft release **$TAG** (Releases page)."
  echo "> Never publish or delete that draft. Download its two files once as a backup."
  echo ""
} >> "$SUMMARY"
use_key "$store_value" "$key_alias" "$store_value" "automatic key, created in this run"
