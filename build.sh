#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
# أدوات البناء: بتتقرأ من البيئة وليها قيم افتراضية
SDK=${ANDROID_SDK:-/tmp/sdk}
JDK=${JAVA_HOME:-/tmp/jdk-17.0.21.1+2}
BT=$SDK/bt/android-14
PLATFORM=$SDK/pf/android-35/android.jar
JAVA=$JDK/bin/java
JAVAC=$JDK/bin/javac
# مفتاح التوقيع وكلمة سرّه برة الشجرة. بيتقرأوا من البيئة:
#   MASAREEFY_KS=<مسار المفتاح> MASAREEFY_KS_PASS=<كلمة السر> bash build.sh
KS=${MASAREEFY_KS:?لازم MASAREEFY_KS — المفتاح بيتحفظ برة الشجرة}
KSPASS=${MASAREEFY_KS_PASS:?لازم MASAREEFY_KS_PASS — كلمة السر مش في الشجرة}
VERSION_CODE=${1:-2}
VERSION_NAME=${2:-1.0.1}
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
