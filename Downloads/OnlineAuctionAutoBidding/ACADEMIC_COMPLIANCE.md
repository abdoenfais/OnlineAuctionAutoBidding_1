# مطابقة كراسة المواصفات

| المتطلب | مكان التنفيذ | المطابقة | النقص السابق | ما أُصلح / كيف يُصلح |
|---|---|---|---|---|
| 1. واجهة/فئة مجردة و3 فئات ملموسة، ربط ديناميكي دون instanceof | `AuctionItem`، `RealEstateItem`، `AntiqueItem`، `ElectronicsItem` | مطابق | لا يوجد | — |
| 2. فئة معممة وقيود نوعية | `Repository<E extends Identifiable>`، `AuctionHouse<T extends AuctionItem>`، `BidHistory<T>` | مطابق | تسجيل وبحث مكرران للمزادات والمزايدين | `Repository` معمّم |
| 3. نوعان من المجموعات على الأقل، عبر الواجهات | `Map`، `Deque`، `Set`، `List` | مطابق | خريطة أرصدة مكررة | أُزيلت |
| 4. Predicate وFunction وConsumer وComparator ولامدا ومراجع دوال | `AuctionFilters`، `ReportWriter`، `AuctionHouse`، `ConsoleUI`، `AuctionFileService` | مطابق | `Function` غير مستخدمة، وفلتر واحد | قائمة فلاتر و`Function` للتقرير |
| 5. ثلاثة استثناءات مخصصة، Checked وUnchecked | `InvalidBidException` و`BidTooLowException` و`InsufficientDepositException` و`DataFormatException` و`DataFileException` / `AuctionEndedException` | مطابق | رفض المزايدة على النفس كان يظهر كـ«مبلغ منخفض» | `InvalidBidException` |
| 5. تغليف السبب، وعدم الانهيار، وتسجيل التفاصيل | `AuctionFileService.logError`، `ConsoleUI.run` | مطابق | أخطاء التشغيل لا تُسجّل، وانهيار عند EOF أو أس ضخم | أُصلح |
| 6. قراءة بـBufferedReader/NIO مع التحقق من الملف | `AuctionFileService` | مطابق | — | — |
| 6. تجاوز الأسطر التالفة إلى `error_log.txt` | `loadAuctions`، `loadBidHistory` | مطابق | سطر بترميز تالف يوقف التحميل كله | يُرفض السطر وحده |
| 6. كتابة التقرير بـtry-with-resources | `writeReport`، `ReportWriter` | مطابق | قد يبقى تقرير ناقص عند الفشل | ملف مؤقت ثم استبدال |
| 7. حزم model/engine/exception/io/app دون الحزمة الافتراضية | `src/com/auction/` | مطابق مع ملاحظة | الكراسة تعرض `com/project` | فُهم كاسم نموذجي. إن طلبه الدكتور حرفياً: Refactor → Rename للحزمة |
| 7. تغليف وتحقق من البيانات | الحقول `private`، `Money`، `Wallet` خاصة بالمحرك | مطابق مع ملاحظة | المحفظة القابلة للتعديل مكشوفة للواجهة | صورة للقراءة فقط. يبقى `recordLeadingBid` و`close` عامّين لأن المحرك في حزمة أخرى |
| `data/`: ‏input.csv وerror_log.txt وoutput.txt | `data/` | مطابق | — | — |
| 10 سجلات على الأقل منها حالتان تالفتان | 10 صحيحة + 3 تالفة | مطابق | — | أضيف مثال رقمي تالف |
| تسليم zip فيه src وdata وREADME.md | جذر المشروع | مطابق | — | — |
| إضافة فلتر Lambda أو صنف فرعي أثناء المناقشة | `RUN_GUIDE_AR.md` §4 | مطابق | إضافة فئة كانت تتطلب تعديل `switch` | خريطة بُناة |

أوزان التقييم في الكراسة: 20% تصميم، 20% Generics/Collections، 20% Lambda، 15% استثناءات، 15% ملفات، 10% جودة ومناقشة. الدرجة النهائية تقدير الدكتور، و10% منها تعتمد على شرحك.
