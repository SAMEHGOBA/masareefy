# مصاريفي — ملاحظات البناء (لأي تشغيل جاي)

## اللي موجود هنا
- `src/`, `res/`, `assets/`, `AndroidManifest.xml` — السورس الكامل.
- `build.sh` — بناء مباشر بـaapt2/d8/apksigner (من غير Gradle، ومن غير أي اعتمادية خارجية في التطبيق).
- `masareefy-1.0.apk` — النسخة المنشورة (sha256 b756d1b802bb6b4e3e7ce759b64eafa1fad53204fc3336dced4c5e326f8590d7).
- `test/LogicTest.java` — 34 اختبار منطق على الـJVM (فلوس وتواريخ وفترات).
- `gradle-tests/` — إعداد Gradle + Robolectric (للاختبار بس، مش للبناء).

## البناء
    cd /tmp/masareefy && bash build.sh <versionCode> <versionName>
بيحتاج: /tmp/sdk/bt/android-14 (build-tools 34)، /tmp/sdk/pf/android-35/android.jar،
/tmp/jdk-17.0.21.1+2.
المفتاح وكلمة السر محفوظين بره الشجرة، والبناء بياخدهم من متغيرات البيئة `MASAREEFY_KS` و `MASAREEFY_KS_PASS`.

## اختبارات المنطق
    cd /tmp/jvmtest && javac -encoding UTF-8 -cp <android.jar> -d . <Money/DateUtil/Prefs/Models>.java LogicTest.java
    java -cp .:<android.jar> LogicTest        # المتوقع: PASS=34 FAIL=0

## اختبارات الشاشات (Robolectric)
    cd /tmp/gradleproj && JAVA_HOME=/tmp/jdk-17.0.21.1+2 ANDROID_HOME=/tmp/asdk \
      /tmp/gradle-8.9/bin/gradle --no-daemon :app:testDebugUnitTest
لازم تنسخ السورس من /tmp/masareefy/src إلى /tmp/gradleproj/app/src/main/java قبل التشغيل.
النتيجة المعروفة: 10 اختبارات، 0 فشل، 1 متخطي (PDF — Robolectric مبيمثلش PdfDocument).

## قواعد ثابتة
- المبالغ بالقرش (long)، مفيش float.
- الخط: Almarai (عربي + لاتيني + رموز). أي خط عربي بس هيعمل مربعات في الأرقام والـ%.
- البصمة في جسم الـrelease لازم تكون بصمة الـAPK المرفوع نفسه.
- المفتاح والباسورد برة الشجرة دايمًا.
