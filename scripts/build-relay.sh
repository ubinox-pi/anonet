#!/bin/sh
# Build the headless service with the JDK alone, independent of JavaFX and Maven.
set -eu
cd "$(dirname "$0")/.."
out=${1:-target}
mkdir -p "$out"
stage=$(mktemp -d)
trap 'rm -rf "$stage"' EXIT
mkdir -p "$stage/src" "$stage/classes"
ln -s "$PWD/src/main/java/com" "$stage/src/com"
javac --release 25 -encoding UTF-8 -sourcepath "$stage/src" -d "$stage/classes" \
    "$stage/src/com/anonet/anonetclient/relay/RelayServerMain.java"
jar --create --file "$stage/anonet-relay.jar" \
    --main-class com.anonet.anonetclient.relay.RelayServerMain \
    -C "$stage/classes" com -C "$PWD" LICENSE
mv "$stage/anonet-relay.jar" "$out/anonet-relay.jar"
echo "Created $out/anonet-relay.jar"
