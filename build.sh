#!/usr/bin/env bash
set -euo pipefail
ROOT=/tmp/masareefy
BT=/tmp/sdk/bt/android-14
PLATFORM=/tmp/sdk/pf/android-35/android.jar
JAVA=/tmp/jdk-17.0.21.1+2/bin/java
JAVAC=/tmp/jdk-17.0.21.1+2/bin/javac
# The keystore and its password are held outside this tree; the build reads them from the environment.
KS="${MASAREEFY_KS:?set MASAREEFY_KS to the keystore path outside this tree}"
KSPASS="${MASAREEFY_KS_PASS:?set MASAREEFY_KS_PASS to the keystore password}"
VERSION_CODE=${1:-1}
VERSION_NAME=${2:-1.0}
OUT=$ROOT/build
rm -rf $OUT/gen $OUT/classes $OUT/dex $OUT/base.apk $OUT/aligned.apk $OUT/masareefy.apk
mkdir -p $OUT/gen $OUT/classes $OUT/dex

echo "[1/6] aapt2 compile"
$BT/aapt2 compile --dir $ROOT/res -o $OUT/res.zip

echo "[2/6] aapt2 link"
$BT/aapt2 link -o $OUT/base.apk -I $PLATFORM \
  --manifest $ROOT/AndroidManifest.xml \
  -R $OUT/res.zip -A $ROOT/assets --java $OUT/gen \
  --min-sdk-version 24 --target-sdk-version 35 \
  --version-code $VERSION_CODE --version-name $VERSION_NAME \
  --auto-add-overlay

echo "[3/6] javac"
find $ROOT/src $OUT/gen -name '*.java' > $OUT/sources.txt
set -o pipefail
$JAVAC -encoding UTF-8 -nowarn -source 8 -target 8 -bootclasspath $PLATFORM \
  -d $OUT/classes @$OUT/sources.txt 2>&1 | grep -v 'bootstrap class path' || { echo "BUILD FAILED: javac"; exit 1; }

echo "[4/6] d8"
find $OUT/classes -name '*.class' > $OUT/classes.txt
$JAVA -cp $BT/lib/d8.jar com.android.tools.r8.D8 --release --min-api 24 \
  --lib $PLATFORM --output $OUT/dex @$OUT/classes.txt

echo "[5/6] package"
cd $OUT/dex && zip -q $OUT/base.apk classes.dex && cd $ROOT
$BT/zipalign -f -p 4 $OUT/base.apk $OUT/aligned.apk

echo "[6/6] sign"
$JAVA -cp $BT/lib/apksigner.jar com.android.apksigner.ApkSignerTool sign \
  --ks $KS --ks-key-alias masareefy --ks-pass pass:$KSPASS --key-pass pass:$KSPASS \
  --v1-signing-enabled true --v2-signing-enabled true \
  --out $OUT/masareefy.apk $OUT/aligned.apk
$JAVA -cp $BT/lib/apksigner.jar com.android.apksigner.ApkSignerTool verify --print-certs $OUT/masareefy.apk | head -6
ls -la $OUT/masareefy.apk
sha256sum $OUT/masareefy.apk
