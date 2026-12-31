#!/bin/sh
# sign.sh app.apk keystore: first key plus the secret one. SIGNING_PASSWORD holds the password.
set -e
SIGNER=$(ls "$ANDROID_HOME"/build-tools/*/apksigner | sort -V | tail -1); HERE=$(dirname "$0")
"$SIGNER" sign --lineage "$HERE/lineage.bin" --ks "$HERE/app.keystore" --ks-key-alias app --ks-pass pass:stmoritz --next-signer --ks "$2" --ks-key-alias apk --ks-pass env:SIGNING_PASSWORD "$1"
"$SIGNER" verify "$1" && echo signed
