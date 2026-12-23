#!/bin/sh
# Disposable certificate and isolated trust store for the loopback tests.
set -eu
cd "$(dirname "$0")/.."
stage=$(mktemp -d)
trap 'rm -rf "$stage"' EXIT
export ANONET_KEYSTORE="$stage/loopback.p12"
export ANONET_KEYSTORE_PASSWORD="temporary-loopback-only"
unset ANONET_KEYSTORE_PASSWORD_FILE
export ANONET_TEST_TLS=yes
keytool -genkeypair -alias test -keyalg EC -storetype PKCS12 -keystore "$ANONET_KEYSTORE" \
  -dname CN=localhost -ext SAN=ip:127.0.0.1 -validity 1 -storepass:env ANONET_KEYSTORE_PASSWORD
sh mvnw -B -Dtest=RelayIT,DatagramIT \
  -Djavax.net.ssl.trustStore="$ANONET_KEYSTORE" \
  -Djavax.net.ssl.trustStorePassword="$ANONET_KEYSTORE_PASSWORD" test
