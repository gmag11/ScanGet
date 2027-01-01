#!/usr/bin/env bash
# Sets the GitHub secrets that sign the release APKs, from ../keys/key.properties and the keystore
# it names. Only reads those files, and never prints their values.
#
#   scripts/set_release_secrets.sh [--check] [owner/repo]
#
# --check: only check that the keystore opens with those values, without sending anything.
set -euo pipefail

check=false
if [[ "${1:-}" == "--check" ]]; then check=true; shift; fi
repo="${1:-gmag11/ScanGet}"
keys="$(cd "$(dirname "${BASH_SOURCE[0]}")/../../keys" && pwd)"

entry() {
    local value
    value="$(sed -n "s/^[[:space:]]*$1[[:space:]]*=[[:space:]]*//p" "$keys/key.properties" | tr -d '\r' | head -n 1)"
    [[ -n "$value" ]] || { echo "key.properties has no '$1' entry" >&2; return 1; }
    printf '%s' "$value"
}

store_file="$(entry storeFile)"
[[ "$store_file" == /* ]] || store_file="$keys/$store_file"
STORE_PASSWORD="$(entry storePassword)"
KEY_PASSWORD="$(entry keyPassword)"
key_alias="$(entry keyAlias)"
export STORE_PASSWORD KEY_PASSWORD

# Signing a request needs the store password, the alias and the key password
if ! keytool -certreq -keystore "$store_file" -alias "$key_alias" \
    -storepass:env STORE_PASSWORD -keypass:env KEY_PASSWORD > /dev/null 2>&1; then
    echo "The keystore cannot be used with the values of key.properties: nothing was sent" >&2
    exit 1
fi
echo "The keystore opens with the values of key.properties"
if $check; then exit 0; fi

base64 < "$store_file" | tr -d '\n' | gh secret set KEYSTORE_BASE64 --repo "$repo"
printf '%s' "$STORE_PASSWORD" | gh secret set KEYSTORE_PASSWORD --repo "$repo"
printf '%s' "$key_alias" | gh secret set KEY_ALIAS --repo "$repo"
printf '%s' "$KEY_PASSWORD" | gh secret set KEY_PASSWORD --repo "$repo"
gh secret list --repo "$repo"
