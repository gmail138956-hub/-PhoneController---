# Phone Controller Android (Java Pure - جاهز لـ AIDE)

تمت إعادة كتابة المشروع بالكامل بلغة **Java الصافية** (بدون Chaquopy أو مكتبات خارجية معقدة) لكي تتمكن من فتحه وبناء ملف **APK** مباشرة على هاتفك باستخدام تطبيق **AIDE** (أو Android Studio).

---

## 🚀 كيفية بناء التطبيق على الهاتف عبر AIDE:

1. **انسخ مجلد `Phone_Controller_Android`** إلى ذاكرة هاتفك الداخلية (مثلاً في: `/sdcard/AppProjects/Phone_Controller_Android`).
2. **افتح ملف `BotService.java`**:
   `app/src/main/java/com/example/phonecontroller/BotService.java`
   وضع التوكن الخاص ببوت التيليجرام في السطر 20:
   ```java
   private static final String BOT_TOKEN = "ضع_التوكن_هنا";
   ```
3. **افتح تطبيق AIDE** على هاتفك واختر **Open Project** ثم توجه إلى مجلد المشروع.
4. اضغط على زر **Run / Build** لبناء ملف الـ APK وتثبيته مباشرة على هاتفك!

---

## 📱 الأوامر المدعومة (25+ أمر):
* `/location` - تحديد موقع GPS
* `/alarm` / `/stopalarm` - تشغيل/إيقاف الإنذار بأقصى صوت
* `/vibrate` - هز الهاتف
* `/photo` / `/photo front` - التقاط صورة بالكاميرا الخلفية أو الأمامية
* `/record` - تسجيل مقطع صوتي من الميكروفون
* `/battery` - تقرير البطارية التفصيلي
* `/torch on` / `/torch off` - الكشاف
* `/volume 80` / `/brightness 70` - الصوت والسطوع
* `/readsms` / `/sms` - قراءة وإرسال رسائل SMS
* `/calls` / `/contacts` - سجل المكالمات وجهات الاتصال
* `/ls` / `/pull` / `/delfile` - إدارة ملفات الهاتف
* `/apps` - التطبيقات المثبتة
* `/wifi` / `/ip` / `/info` - الشبكة ومعلومات الجهاز
* `/getclip` / `/copy` - قراءة والنسخ للحافظة
