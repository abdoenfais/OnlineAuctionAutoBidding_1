# دليل التشغيل والمناقشة

## 1. التشغيل على macOS مع NetBeans 21
1. فك الضغط في **مجلد جديد** بمسار لاتيني (مثل `~/Projects`)، ولا تفك فوق النسخة القديمة.
2. أغلق المشروع القديم، ثم File → Open Project ← اختر مجلد `OnlineAuctionAutoBidding` (وليس `src`).
3. Clean and Build (زر المطرقة والمكنسة) ← Run (F6). أدخل الأرقام في نافذة Output.
4. من قائمة Run اختر Test Project لتشغيل الاختبارات.

لا تحتاج إلى تسجيل أي منصة: المشروع يستخدم JDK الافتراضي لـNetBeans (مثل JDK 11).
لاختيار 17 أو 21: سجّلها في Tools → Java Platforms، ثم Properties → Libraries → Java Platform.
ويبقى مستوى الترجمة 11 في كل الحالات.

**إذا ظهرت العربية `????` أو رموزاً غريبة:** افتح ملف `netbeans.conf` (داخل تطبيق NetBeans في
`Contents/Resources/netbeans/etc/`)، وأضف `-J-Dfile.encoding=UTF-8` داخل علامتي الاقتباس في
`netbeans_default_options`، ثم أعد تشغيل NetBeans. احتفظ بنسخة من الملف قبل تعديله.

**دون NetBeans:**
```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 11)   # أو 17 أو 21
bash scripts/run-tests.sh
ant run          # إن كان Ant مثبتاً
```

## 2. سيناريو عرض (نُفّذ فعلياً)
| الخطوة | المدخلات | النتيجة المتوقعة |
|---|---|---|
| سقف آلي | `3`، `AUC-1001`، `B001`، `1600` | أحمد متصدر بـ1275.00 |
| منافسة يدوية | `2`، `AUC-1001`، `B002`، `1500` | رد آلي: أحمد بـ1530.00، ولا حجز على سارة |
| السجل | `4`، `AUC-1001` | 1275 آلية، 1500 يدوية، 1530 آلية |
| خطأ متعمد | `2`، `AUC-1001`، `B003`، `1000` | رفض: الأدنى 1560.60، ويُسجّل في error_log |
| فلترة Lambda | `5`، ثم `1` | يظهر `AUC-1007` (ينتهي خلال 45 دقيقة من التشغيل) |
| المحافظ | `6` | حجز أحمد 1616.00 (سقفه + تأمين 1%) |
| التسوية | `7`، `AUC-1001` | السعر 1530، العمولة 45.90، التأمين 15.30، المشتري 1545.30، البائع 1484.10 |
| منع التكرار | `7`، `AUC-1001` | «مغلق بالفعل» دون خصم ثانٍ |
| خروج | `0` | يُحفظ `data/output.txt` |

ثم افتح `data/error_log.txt`: ثلاثة أسطر تالفة من `input.csv` إضافة إلى أخطاء التشغيل.

## 3. ماذا تشرح للدكتور؟
- **Polymorphism:** المحرك يستدعي `item.minimumIncrement()` دون أن يعرف الفئة، ولا يوجد `instanceof`.
- **Generics:** `AuctionHouse<T extends AuctionItem>`، و`Repository<E extends Identifiable>` يخدم المزادات والمزايدين معاً.
- **Collections:** ‏`Map` للبحث بالمعرّف في O(1)، و`Deque` لسجل زمني، و`Set` لكشف المعرّفات المكررة، و`List` للعرض.
- **Lambda:** ‏`Predicate` (الفلاتر)، `Consumer` (الإشعارات)، `Function` (سطر التقرير)، `Comparator` (الترتيب)، ومراجع البُناة `ElectronicsItem::new`.
- **لماذا لا توجد حلقة مزايدة؟** نتيجة الحرب بين سقفين معروفة مباشرة: الأعلى يفوز بسعر = سقف الخاسر + زيادة. زمن ثابت ولا احتمال لحلقة لا تنتهي.
- **لماذا `BigDecimal`؟** لأن `double` لا يمثل الكسور العشرية المالية بدقة.
- **Checked/Unchecked:** نقص الرصيد والمزايدة المرفوضة حالات متوقعة يجب معالجتها (Checked)، والمزاد المنتهي Unchecked.

## 4. تعديلات قد تُطلب أثناء المناقشة (جُرّبت)
**فلتر جديد:** أضف في `AuctionFilters`:
```java
public static Predicate<AuctionItem> category(String label) {
    return item -> item.getCategoryLabel().equals(label);
}
```
ثم في `ConsoleUI`: `case 5: return AuctionFilters.category("عقار");` داخل `readFilter`، قبل `default`.

**فئة جديدة:** أنشئ `model/VehicleItem extends AuctionItem` بنسخ `ElectronicsItem` وتغيير الاسم والنسب (يجب أن تبقى الزيادة أكبر من صفر)، ثم أضف في خريطة `ITEM_FACTORIES` داخل `AuctionFileService`: `"VEHICLE", VehicleItem::new` مع `import`، وسطراً من نوع `VEHICLE` في `input.csv`. لا يتغير المحرك.
