#!/bin/sh
# Creates the public release key outside the repository. Run once, in a terminal.
set -e
dir="$HOME/.cinema-home-signing"
key="$dir/release.keystore"
[ -e "$key" ] && { echo "$key already exists; not replacing it." >&2; exit 1; }
keytool="${JAVA_HOME:+$JAVA_HOME/bin/}keytool"
umask 077
mkdir -p "$dir"
"$keytool" -genkeypair -keystore "$key" -storetype PKCS12 -alias cinema-home \
  -keyalg RSA -keysize 4096 -validity 10000 -dname "CN=Cinema Home"
echo "Created $key. Back up the file and its password."
