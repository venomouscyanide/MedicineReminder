#!/bin/bash
# Builds medcheck.apk with Ubuntu packages: aapt apksigner zipalign dalvik-exchange android-sdk-platform-23
# Signing: keeps medcheck.keystore + keystore.pass next to this script (created on first run, not for git).
set -euo pipefail
cd "$(dirname "$0")"
JAR=/usr/lib/android-sdk/platforms/android-23/android.jar
rm -rf build && mkdir -p build/gen build/classes
aapt2 compile --dir res -o build/res.zip
aapt2 link -o build/unsigned.apk -I "$JAR" --manifest AndroidManifest.xml \
  --min-sdk-version 26 --target-sdk-version 35 --java build/gen build/res.zip
javac -nowarn -source 8 -target 8 -bootclasspath "$JAR" -d build/classes build/gen/com/medcheck/app/R.java src/com/medcheck/app/*.java
dalvik-exchange --dex --min-sdk-version=26 --output=build/classes.dex build/classes
(cd build && zip -q unsigned.apk classes.dex)
zipalign -f 4 build/unsigned.apk build/aligned.apk
if [ ! -f medcheck.keystore ]; then
  head -c 24 /dev/urandom | base64 | tr -d '+/=' > keystore.pass
  keytool -genkeypair -keystore medcheck.keystore -storepass "$(cat keystore.pass)" -keypass "$(cat keystore.pass)" \
    -alias medcheck -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Med Check"
fi
apksigner sign --ks medcheck.keystore --ks-pass file:keystore.pass --out build/medcheck.apk build/aligned.apk
apksigner verify build/medcheck.apk
echo "Built build/medcheck.apk"
