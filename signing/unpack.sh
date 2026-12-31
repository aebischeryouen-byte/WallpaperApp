#!/bin/sh
# Unpacks the secret SIGNING ("password.keystore in base64") for the steps that follow. Aliases: play (upload key for the Play Store), apk (the APK on GitHub).
set -e
if [ -z "$SIGNING" ]; then echo "The secret SIGNING is missing."; exit 1; fi
echo "::add-mask::${SIGNING%%.*}"
printf %s "${SIGNING#*.}" | base64 -d > "$RUNNER_TEMP/pp.keystore"
{ echo "SIGNING_KEYSTORE=$RUNNER_TEMP/pp.keystore"; echo "SIGNING_PASSWORD=${SIGNING%%.*}"; } >> "$GITHUB_ENV"
