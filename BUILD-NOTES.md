# مصاريفي — ملاحظات البناء (لأي تشغيل جاي)

## اللي موجود هنا
- `src/`, `res/`, `assets/`, `AndroidManifest.xml` — السورس الكامل.
- `build.sh` — بناء مباشر بـaapt2/d8/apksigner (من غير Gradle، ومن غير أي اعتمادية خارجية في التطبيق).
- النسخة المنشورة 1.0.1: sha256 88748c7fd524ab5c5ba2438e835fa10824003a60245b06dc49c0a2ac0a588923 (280,247 بايت).
- `test/LogicTest.java` — 34 اختبار منطق على الـJVM (فلوس وتواريخ وفترات).
- `gradle-tests/` — إعداد Gradle + Robolectric (للاختبار بس، مش للبناء).

## الإصدار
الشجرة دي هي **1.0.1** (versionCode 2). الرقم مكتوب في AndroidManifest.xml،
وفي build.sh كقيمة افتراضية، وفي السطر اللي فوق. أي إصدار جديد يتغيّر في التلاتة.

## البناء
    MASAREEFY_KS=<مسار المفتاح> MASAREEFY_KS_PASS=<كلمة السر> bash build.sh
مفتاح التوقيع وكلمة سرّه **برة الشجرة** ومش موجودين في أي أرشيف بيطلع منها؛
البناء بيقراهم من البيئة بس. لو المتغيرين مش موجودين، البناء بيقف ويقول كده.
بيحتاج كمان Android SDK (platform 35 + build-tools 34) وJDK 17.

## اختبارات المنطق
    cd /tmp/jvmtest && javac -encoding UTF-8 -cp <android.jar> -d . <Money/DateUtil/Prefs/Models>.java LogicTest.java
    java -cp .:<android.jar> LogicTest        # المتوقع: PASS=34 FAIL=0

## اختبارات الشاشات (Robolectric)
    cd /tmp/gradleproj && JAVA_HOME=/tmp/jdk-17.0.21.1+2 ANDROID_HOME=/tmp/asdk \
      /tmp/gradle-8.9/bin/gradle --no-daemon :app:testDebugUnitTest
لازم تنسخ السورس من /tmp/masareefy/src إلى /tmp/gradleproj/app/src/main/java قبل التشغيل.
النتيجة المعروفة: 19 اختبار، 0 فشل، 1 متخطي (PDF — Robolectric مبيمثلش PdfDocument).

## قواعد ثابتة
- المبالغ بالقرش (long)، مفيش float.
- الخط: Almarai (عربي + لاتيني + رموز). أي خط عربي بس هيعمل مربعات في الأرقام والـ%.
- البصمة في جسم الـrelease لازم تكون بصمة الـAPK المرفوع نفسه.
- المفتاح والباسورد برة الشجرة دايمًا.
