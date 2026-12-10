<div dir="rtl" align="right">

# گزارش تمرین چهارم آزمون نرم‌افزار (CA4)
**موضوع:** پوشش آزمون، مدل‌سازی فضای ورودی و ماشین حالت، آزمون ساختاری و آزمون جهش (`Test Coverage + Mutation-Based Testing`)  
**پروژه:** سامانه مدیریت ثبت‌نام دوره‌های آموزشی (`CourseEnrollment`)

* **نام درس:** آزمون نرم‌افزار
* **استاد درس:** دکتر احسان خامس‌پناه
* **مخزن GitHub:** `https://github.com/karimi-alireza/Software-Testing/tree/main/CA4`


| نام و نام خانوادگی | شماره دانشجویی        |
|:-------------------|:----------------------|
| `810101532`        | `سید علیرضا میرشفیعی` |
| `810101492`      | `علیرضا کریمی`        |

---

## بخش صفر: ساخت خط پایه با هوش مصنوعی (`AI Baseline`)

### ۰-۱. مشخصات مدل، پرامپت و وضعیت اجرا
* **ابزار و مدل AI استفاده‌شده:** Antigravity (حالت Agent)
* **متن پرامپت ارسال‌شده (بدون اشاره به تله‌ها یا نکات خاص درس):**
  > «کدهای موجود در مسیر `src/main/java/edu/university/enrollment` (`Participant.java`, `ScholarshipParticipant.java`, `CourseEnrollment.java`) و `pom.xml` را بررسی کن و بر اساس منطق و نیازمندی‌های این پروژه سه خروجی زیر را تولید کن:
  > 1. یک مجموعه تست کامل با JUnit 5 در پکیج `src/test/java/edu/university/enrollment/baseline_ai` بنویس که تمام سناریوها و رفتارهای اصلی کلاس‌ها را تست کند.
  > 2. یک جدول اولیه Equivalence Partitioning (EP) و Boundary Value Analysis (BVA) برای رفتارهای ورودی‌محور اصلی سیستم طراحی کن.
  > 3. یک مدل اولیه ماشین حالت متناهی (FSM) شامل حالت‌ها (States)، رویدادها (Events) و گذارها (Transitions) برای چرخه وضعیت ثبت‌نام ارائه بده.»
* **خطاهای کامپایل یا شکست تست‌ها در خروجی اولیه:** مجموعه تست تولیدشده در پکیج `baseline_ai` شامل ۲ کلاس (`CourseEnrollmentTest` با ۱۵ متد و `ParticipantTest` با ۲ متد، مجموعاً ۱۷ تست) بدون هیچ خطای کامپایل اجرا شد و تمام ۱۷ مورد آزمون در همان اجرای نخست `Pass` شدند.

### ۰-۲. جدول آمار خط پایه (`Baseline Metrics`)

| سنجه اندازه‌گیری (`Metric`) | ابزار | مقدار در خط پایه (`baseline_ai`) | جزئیات دقیق گزارش |
| :--- | :---: | :---: | :--- |
| **تعداد کل تست‌ها (`Tests Run`)** | JUnit 5 | **17** | 15 تست در `CourseEnrollmentTest` + 2 تست در `ParticipantTest` |
| **پوشش دستورالعمل (`Instruction Coverage`)** | JaCoCo | **99.73%** | `741` از `743` دستورالعمل بایت‌کد (`2 Missed`) |
| **پوشش خط (`Line Coverage`)** | JaCoCo | **98.50%** | `131` از `133` خط کد منبع (`2 Missed`) |
| **پوشش شاخه (`Branch Coverage`)** | JaCoCo | **96.08%** | `98` از `102` شاخه تصمیم (`4 Missed`) |
| **امتیاز جهش (`Mutation Coverage`)** | PITest (`STRONGER`) | **96.51% (~97%)** | `166` از `172` موتانت کشته‌شده (`6 SURVIVED`) |
| **قدرت تست (`Test Strength`)** | PITest (`STRONGER`) | **96.51% (~97%)** | `166` از `172` (تعداد `NO_COVERAGE = 0`) |

### ۰-۳. برداشت اولیه از نتایج خط پایه
اعداد بسیار بالای پوشش خط (`98.5%`) و امتیاز جهش (`96.5%`) در نگاه اول این تصور را ایجاد می‌کنند که مجموعه تست هوش مصنوعی تقریباً بی‌نقص است و تمام سناریوهای سامانه را پوشش داده است. با این حال، زنده ماندن ۶ موتانت در پروفایل `STRONGER` (از جمله حذف فراخوانی متد ثبت لاگ خطای پرداخت در خط ۱۲۱ و حذف بررسی وضعیت `ENROLLED` در شمارش ظرفیت فعال در خط ۱۵۸) و عدم تفکیک مرزهای وابسته به زیرکلاس نشان می‌دهد که AI عمدتاً مسیرهای شاد (`Happy Paths`) و پوشش دستورات را هدف گرفته و در کنترل دقیق اثرهای جانبی (`Side Effects`) و حالات مرزی ترکیبی دارای نقاط کور است.

---

## بخش اول: تحلیل و آزمون مدل‌سازی جعبه سیاه (`EP / BVA` و `FSM`)

### ۱-۱. ممیزی خروجی مرحله صفر AI (نقد فنی `EP/BVA` و `FSM`)
بررسی و مقایسه دقیق جدول `EP/BVA` و مدل `FSM` تولیدشده توسط AI با منطق واقعی کلاس‌های سامانه، ۴ ایراد مفهومی و ساختاری مشخص را آشکار ساخت:

1. **مرزهای وابسته به زیرکلاس و ترکیب تخفیف‌ها (`Dependent Boundaries` در `EP/BVA`):**
   * **ایراد:** در متد `calculatePayableAmount`، شرط تخفیف وفاداری (`+10%`) شامل `(age <= 30 || participant instanceof ScholarshipParticipant)` است و متد `ScholarshipParticipant.getMaximumDiscountPercent()` مقدار `Math.max(super, scholarshipPercent)` را برمی‌گرداند. AI مرز سن `29, 30, 31` را ذکر کرده اما تفکیک نکرده که این مرز فقط برای `Participant` عادی فعال است و برای `ScholarshipParticipant` در سن `31` همچنان `+10%` وفاداری اعمال می‌شود. همچنین برای `ScholarshipParticipant` دارای سابقه (`15%` پایه + `10%` وفاداری)، آستانه تغییر تخفیف بر اساس درصد بورسیه روی نقاط مرزی **`14%, 15%, 16%`** قرار دارد و مرز سقف `100%` همراه با وفاداری روی **`89%, 90%, 91%`** رخ می‌دهد که AI هیچ تستی برای این نقاط مرزی ترکیبی ننوشته است.
2. **نقض `Completeness` و نقص نقاط مرزی `B-1, B, B+1` در `EP/BVA`:**
   * **ایراد:** AI برای شرط پیش‌نیاز دوره (`satisfiesCoursePrerequisite`) به جای افرازهای مجزا و کامل بر اساس `(Subclass, advancedCourse, placementTestPassed, prerequisiteWaiver)` به عبارت کلی `Combinations of...` بسنده کرده و حالت `ScholarshipParticipant` بدون معافیت (`waiver = false`) را در دوره پیشرفته تست نکرده است. همچنین در تست‌های AI نقاط مرزی داخلی `17` و `99` برای سن، نقطه `2` ($B+1$) برای `completedCourses` و نقطه `lockedUntil + 1` برای انقضای قفل غایب هستند.
3. **نادیده گرفتن متغیرهای حالت ضمنی (`Extended State Variables`) و گذار `PROMOTED` در `FSM`:**
   * **ایراد:** AI مدل `FSM` را صرفاً بر پایه مقادیر صریح `Status` تعریف کرده و چهار متغیر حالت ضمنی (`failedAttempts`، `lockedUntilEpochMinute`، `activeEnrollmentCount` و صف `waitlist`) را در شرایط نگهبان (`Guards`) لحاظ نکرده است. به همین دلیل در مدل AI، گذار ارتقا از `WAITLISTED` به `PENDING_PAYMENT` (`promoteNextWaitlisted`) به عنوان یک گذار مستقل مدل نشده و تفاوت رفتار `cancel` در حالت `ENROLLED` بین صف خالی (`waitlist.isEmpty()`) و غیرخالی (`!waitlist.isEmpty()`) تفکیک نشده است.
4. **ادغام حالت‌های پایانی و گذارهای غیرمجاز در `FSM`:**
   * **ایراد:** AI گذارهای غیرمجاز را در دو سطر کلی ادغام کرده و ماهیت حالت‌های جاذب (`Terminal States` یعنی `REJECTED` و `CANCELLED`) و همچنین دست‌نیافتنی بودن مقدار `Status.NEW` (که در `Enum` تعریف شده اما هرگز تخصیص نمی‌یابد) را به صورت دقیق در ساختار گذارها مشخص نکرده است.

### ۱-۲. جدول نهایی `EP` و `BVA` و نگاشت به تست‌های `blackbox`

| متغیر / رفتار ورودی | پارتیشن‌های معتبر و نامعتبر (`Complete & Disjoint`) | نقاط مرزی دقیق (`B-1, B, B+1`) | متد تست متناظر در `BlackBoxEpBvaTest` |
| :--- | :--- | :--- | :--- |
| **`capacity` (سازنده)** | • `Invalid`: `< 1` (`IllegalArgumentException`)<br>• `Valid`: `>= 1` | `0, 1, 2` (و `-5` نماینده منفی) | `constructorCapacityBoundaries` |
| **`basePrice` (سازنده)** | • `Invalid`: `< 0` (`IllegalArgumentException`)<br>• `Valid`: `>= 0` | `-1, 0, 1` (و `100` عادی) | `constructorBasePriceBoundaries` |
| **`participant.id`** | • `Invalid (Null)`: `null` (`NullPointerException`)<br>• `Invalid (Blank)`: `""`, `"   "`, `"\t\n"` $\rightarrow$ `REJECTED (EMPTY_ID)`<br>• `Valid (New)`: رشته غیرخالی جدید (با `trim`)<br>• `Invalid (Duplicate)`: شناسه تکراری $\rightarrow$ `ALREADY_PROCESSED` | طول `0` (خالی)، طول `1` (`"a"`)، فاصله‌دار (`"  a  "`) | `blankParticipantIdPartitions`<br>`participantIdNullTrimAndDuplicatePartitions` |
| **`participant.age`** | • `Invalid (Low)`: `< 16` $\rightarrow$ `REJECTED (AGE_OUT_OF_RANGE)`<br>• `Valid`: `[16..100]`<br>• `Invalid (High)`: `> 100` $\rightarrow$ `REJECTED (AGE_OUT_OF_RANGE)` | `15, 16, 17` و `99, 100, 101` | `ageValidationBoundaries` |
| **`participant.blacklisted`** | • `Invalid`: `true` $\rightarrow$ `REJECTED (BLACKLISTED)`<br>• `Valid`: `false` | مقدار بولی `false, true` | `blacklistPartitions` |
| **`completedCourses`** | • `Invalid`: `< 0` $\rightarrow$ `REJECTED (INVALID_HISTORY)`<br>• `Valid (Zero)`: `0` (تخفیف پایه `5%`)<br>• `Valid (Positive)`: `> 0` (تخفیف پایه `15%`) | `-1, 0, 1, 2` | `completedCoursesBoundaries` |
| **پیش‌نیاز دوره (`Prerequisite`)** | • `Valid 1`: `advanced = false` (همه)<br>• `Valid 2`: `advanced = true, passed = true` (عادی و بورسیه)<br>• `Valid 3`: `Scholarship` با `advanced = true, passed = false, waiver = true`<br>• `Invalid 1`: `Participant` با `advanced = true, passed = false` $\rightarrow$ `REJECTED`<br>• `Invalid 2`: `Scholarship` با `advanced = true, passed = false, waiver = false` $\rightarrow$ `REJECTED` | ترکیب‌های مجزا از `(Subclass, advanced, passed, waiver)` | `prerequisitePartitions` |
| **`scholarshipPercent`** | • `Invalid (Low)`: `< 0` $\rightarrow$ `REJECTED (INVALID_SCHOLARSHIP)`<br>• `Valid`: `[0..100]`<br>• `Invalid (High)`: `> 100` $\rightarrow$ `REJECTED (INVALID_SCHOLARSHIP)` | `-1, 0, 1` و `99, 100, 101` | `scholarshipPercentBoundaries` |
| **تخفیف وفاداری و سقف تخفیف (مرز وابسته)** | • `Valid 1 (Participant)`: `courses > 0 && passed && age <= 30` (`+10%`) در برابر `age > 30` (`+0%`)<br>• `Valid 2 (Scholarship Age)`: `ScholarshipParticipant` در `age = 31` همچنان `+10%` می‌گیرد<br>• `Valid 3 (Scholarship Threshold)`: آستانه عبور `scholarshipPercent` از تخفیف پایه `15%`<br>• `Valid 4 (100% Cap)`: جمع تخفیف وفاداری (`+10%`) با بورسیه بالا و سقف `100%` | • سن: `29, 30, 31`<br>• آستانه بورسیه: `14%, 15%, 16%`<br>• سقف `100%`: `89%, 90%, 91%` | `loyaltyAndCapDependentBoundaries` |
| **ظرفیت دوره (`Capacity`)** | • `Valid (Available)`: `activeCount < capacity` $\rightarrow$ `PAYMENT_REQUIRED`<br>• `Valid (Full)`: `activeCount >= capacity` $\rightarrow$ `WAITLISTED` | `capacity - 1`, `capacity`, `capacity + 1` | `capacityAllocationBoundaries` |
| **تلاش‌های ناموفق پرداخت** | • `Valid (Retryable)`: `1 <= attempts < 3` $\rightarrow$ `FAILED`<br>• `Valid (Lock Trigger)`: `attempts >= 3` $\rightarrow$ `LOCKED` (به مدت ۱۵ دقیقه) | `1, 2, 3, 4` تلاش ناموفق | `failedPaymentAttemptsBoundaries` |
| **زمان انقضای قفل (`lockedUntil`)** | • `Valid (Still Locked)`: `now < lockedUntil` $\rightarrow$ `LOCKED`<br>• `Valid (Unlocked)`: `now >= lockedUntil` $\rightarrow$ بازگشایی و پردازش پرداخت | `lockedUntil - 1`, `lockedUntil`, `lockedUntil + 1` | `lockExpiryBoundaries` |

### ۱-۳. استدلال فضای حالت و مدل دستی ماشین حالت (`EFSM`)
فضای حالت واقعی سامانه `CourseEnrollment` از ترکیب مقدار صریح `Status` (شامل حالت اولیه `No Record` و ۶ حالت عملیاتی `REJECTED`, `WAITLISTED`, `PENDING_PAYMENT`, `LOCKED`, `ENROLLED`, `CANCELLED`؛ شایان ذکر است مقدار `Status.NEW` در `Enum` تعریف شده اما در کد هیچ‌گاه تخصیص نمی‌یابد و دست‌نیافتنی است) با **۴ متغیر حالت ضمنی** تشکیل می‌شود:
1. `failedAttempts`: شمارنده خطاهای پرداخت که با باز شدن قفل (`UNLOCKED`) صفر نمی‌شود و تنها با پرداخت موفق (`PAID`) بازنشانی می‌گردد.
2. `lockedUntilEpochMinute`: زمان پایان دوره قفل ۱۵ دقیقه‌ای.
3. `activeEnrollmentCount()`: تعداد رکوردهای دارای وضعیت‌های فعال (`PENDING_PAYMENT`، `ENROLLED` یا `LOCKED`) برای تصمیم‌گیری ظرفیت.
4. `waitlist`: صف `FIFO` که تعیین می‌کند هنگام انصراف یک دانشجوی `ENROLLED`، رویداد داخلی `promoteNextWaitlisted()` رخ دهد یا خیر.

![نمودار دستی ماشین حالت سامانه CourseEnrollment](images/fsm_manual.jfif)

#### جدول جامع گذارهای ماشین حالت (`T1–T13` و گذارهای غیرمجاز `F1–F4`)

| شناسه | حالت فعلی (`Current State`) | رویداد (`Event`) و شرط نگهبان (`Guard`) | اقدامات (`Actions`) و خروجی (`Return`) | حالت بعدی (`Next State`) |
| :--- | :--- | :--- | :--- | :--- |
| **`T1`** | **`No Record`** | `register(p, now)` `[validateParticipant(p) != null]` | ذخیره رکورد با مبلغ `0`، ثبت `REJECTED:<id>:<reason>`، بازگشت `REJECTED` | **`REJECTED`** *(Terminal)* |
| **`T2`** | **`No Record`** | `register(p, now)` `[valid && activeCount >= capacity]` | افزودن به انتهای `waitlist`، ثبت `WAITLISTED:<id>`، بازگشت `WAITLISTED` | **`WAITLISTED`** |
| **`T3`** | **`No Record`** | `register(p, now)` `[valid && activeCount < capacity]` | محاسبه مبلغ، ثبت `PAYMENT_REQUIRED:<id>:<amt>:<now>`، بازگشت `PAYMENT_REQUIRED` | **`PENDING_PAYMENT`** |
| **`T4`** | **`WAITLISTED`** | `promoteNextWaitlisted()` `[لغو یک ENROLLED && !waitlist.isEmpty()]` | خروج از سر صف (`removeFirst`)، تغییر وضعیت به `PENDING_PAYMENT`، ثبت `PROMOTED:<id>` | **`PENDING_PAYMENT`** |
| **`T5`** | **`WAITLISTED`** | `cancel(id)` | حذف از `waitlist`، ثبت `CANCELLED:<id>`، بازگشت `CANCELLED` | **`CANCELLED`** *(Terminal)* |
| **`T6`** | **`PENDING_PAYMENT`** | `cancel(id)` | آزاد شدن صندلی (بدون ارتقای صف انتظار)، ثبت `CANCELLED:<id>`، بازگشت `CANCELLED` | **`CANCELLED`** *(Terminal)* |
| **`T7`** | **`PENDING_PAYMENT`** | `pay(id, true, now)` | `failedAttempts = 0`، ثبت `PAYMENT_ACCEPTED:<id>`، بازگشت `PAID` | **`ENROLLED`** |
| **`T8`** | **`PENDING_PAYMENT`** | `pay(id, false, now)` `[failedAttempts + 1 >= 3]` | `failedAttempts++`، `lockedUntil = now + 15`، ثبت `PAYMENT_FAILED` و `LOCKED`، بازگشت `LOCKED` | **`LOCKED`** |
| **`T9`** | **`LOCKED`** | `pay(id, true, now)` `[now >= lockedUntilEpochMinute]` | ثبت `UNLOCKED:<id>`، `failedAttempts = 0`، ثبت `PAYMENT_ACCEPTED`، بازگشت `PAID` | **`ENROLLED`** |
| **`T10`** | **`ENROLLED`** | `cancel(id)` | ثبت `REFUNDED:<id>`، در صورت غیرخالی بودن `waitlist` اجرای `T4` برای نفر اول، بازگشت `REFUNDED` | **`CANCELLED`** *(Terminal)* |
| **`T11`** | **`PENDING_PAYMENT`** | `pay(id, false, now)` `[failedAttempts + 1 < 3]` | `failedAttempts++`، ثبت `PAYMENT_FAILED:<id>:<count>`، بازگشت `FAILED` | **`PENDING_PAYMENT`** *(Self-Loop)* |
| **`T12`** | **`LOCKED`** | `pay(id, any, now)` `[now < lockedUntilEpochMinute]` | بدون تغییر وضعیت و بدون تغییر شمارنده، بازگشت `LOCKED` | **`LOCKED`** *(Self-Loop)* |
| **`T13`** | **`LOCKED`** | `pay(id, false, now)` `[now >= lockedUntilEpochMinute]` | ثبت `UNLOCKED:<id>`، `failedAttempts++`، تنظیم مجدد `lockedUntil = now + 15`، بازگشت `LOCKED` | **`LOCKED`** *(Self-Loop)* |
| **`F1`** | **`No Record`** *(غیرمجاز)* | `pay(...)` یا `cancel(...)` | بدون تغییر وضعیت؛ بازگشت `NOT_PAYABLE` یا `NOT_CANCELLABLE` | **`No Record`** *(Self-Loop)* |
| **`F2`** | **هر حالت موجود** *(غیرمجاز)* | `register(p, now)` `[records.containsKey(p.getId())]` | بدون تغییر وضعیت؛ بازگشت `ALREADY_PROCESSED` | **همان حالت فعلی** *(Self-Loop)* |
| **`F3`** | **`WAITLISTED` / `ENROLLED` / `CANCELLED` / `REJECTED`** *(غیرمجاز)* | `pay(...)` | بدون تغییر وضعیت؛ بازگشت `NOT_PAYABLE` | **همان حالت فعلی** *(Self-Loop)* |
| **`F4`** | **`LOCKED` / `CANCELLED` / `REJECTED`** *(غیرمجاز)* | `cancel(...)` | بدون تغییر وضعیت؛ بازگشت `NOT_CANCELLABLE` | **همان حالت فعلی** *(Self-Loop)* |

### ۱-۴. جفت گذارهای بحرانی (`Critical Transition Pairs`)

| شناسه | جفت گذار (`Transition Pair`) | توالی حالت‌ها (`State Sequence`) | نام متد تست در `BlackBoxFsmTest` | ریسک پوشش‌داده‌شده |
| :--- | :--- | :--- | :--- | :--- |
| **`TP1`** | **`T8` $\rightarrow$ `T13`** | `PENDING_PAYMENT` $\xrightarrow{T8}$ `LOCKED` $\xrightarrow{T13}$ `LOCKED` | `transitionPair_T8_to_T13_reLockImmediatelyOnFailAfterExpiry` | **ریسک باقی ماندن `failedAttempts` پس از انقضای قفل:** اطمینان از اینکه با گذشت ۱۵ دقیقه و بازگشایی قفل (`UNLOCKED`)، شمارنده خطاها صفر نمی‌شود و اولین پرداخت ناموفق مجدد بدون دادن ۳ فرصت جدید، حساب را بلافاصله قفل می‌کند. |
| **`TP2`** | **`T10` $\rightarrow$ `T4`** | `ENROLLED` $\xrightarrow{T10}$ `CANCELLED` (همزمان `WAITLISTED` $\xrightarrow{T4}$ `PENDING_PAYMENT`) | `transitionPair_T10_to_T4_refundPromotesHeadOfWaitlistFifo` | **ریسک ناهماهنگی ظرفیت و صف `FIFO`:** بررسی اینکه بازپرداخت یک دانشجوی قطعی (`T10`) بلافاصله نفر اول صف انتظار را به `PENDING_PAYMENT` ارتقا می‌دهد (`T4`) و ترتیب صف برای نفرات بعدی حفظ می‌شود. |
| **`TP3`** | **`T8` $\rightarrow$ `T9` $\rightarrow$ `T10`** | `PENDING_PAYMENT` $\xrightarrow{T8}$ `LOCKED` $\xrightarrow{T9}$ `ENROLLED` $\xrightarrow{T10}$ `CANCELLED` | `transitionPair_T8_to_T9_to_T10_recoverFromLockEnrollAndRefund` | **ریسک اثر جانبی قفل روی چرخه کامل ثبت‌نام:** اطمینان از اینکه حسابی که پس از قفل شدن (`T8`) با پرداخت معتبر پس از مهلت بازیابی و ثبت‌نام قطعی می‌شود (`T9`)، شمارنده خطاهایش صفر شده و حقوق کامل انصراف و بازپرداخت (`T10`) را دارد. |

---

## بخش دوم: تحلیل و آزمون معیارهای پوشش ساختاری (`CFG`، `Edge-Pair` و `CACC`)

### ۲-۱. گراف جریان کنترل (`CFG`) و پوشش `Edge-Pair` برای متد `validateParticipant`

#### نگاشت گره‌های `CFG` به شماره خطوط کد (`CourseEnrollment.java`، خطوط ۷۷ تا ۸۹)

| شماره گره (`Node`) | نوع گره | شماره خط کد | دستور متناظر در کد منبع |
| :---: | :--- | :---: | :--- |
| **`N1`** *(ورودی)* | گره تصمیم (`Decision`) | خط `79` | `if (p.getId().isBlank())` |
| **`N2`** *(پایانی)* | گره بازگشت (`Return`) | خط `79` | `return "EMPTY_ID";` |
| **`N3`** | گره تصمیم (`Decision`) | خط `80` | `if (p.getAge() < 16 \|\| p.getAge() > 100)` |
| **`N4`** *(پایانی)* | گره بازگشت (`Return`) | خط `80` | `return "AGE_OUT_OF_RANGE";` |
| **`N5`** | گره تصمیم (`Decision`) | خط `81` | `if (p.isBlacklisted())` |
| **`N6`** *(پایانی)* | گره بازگشت (`Return`) | خط `81` | `return "BLACKLISTED";` |
| **`N7`** | گره تصمیم (`Decision`) | خط `82` | `if (p.getCompletedCourses() < 0)` |
| **`N8`** *(پایانی)* | گره بازگشت (`Return`) | خط `82` | `return "INVALID_HISTORY";` |
| **`N9`** | گره تصمیم (`Decision`) | خط `83` | `if (!p.satisfiesCoursePrerequisite(advancedCourse))` |
| **`N10`** *(پایانی)* | گره بازگشت (`Return`) | خط `83` | `return "PREREQUISITE";` |
| **`N11`** | گره تصمیم (`Decision`) | خط `84` | `if (p instanceof ScholarshipParticipant scholarship)` |
| **`N12`** | گره تصمیم (`Decision`) | خط `85` | `if (scholarship.getScholarshipPercent() < 0 \|\| ... > 100)` |
| **`N13`** *(پایانی)* | گره بازگشت (`Return`) | خط `86` | `return "INVALID_SCHOLARSHIP";` |
| **`N14`** *(پایانی)* | گره بازگشت (`Return`) | خط `88` | `return null;` |

![نمودار دستی CFG متد validateParticipant](images/cfg_manual.jfif)

#### فهرست نیازمندی‌های پوشش `Edge-Pair` (مسیرهای به طول ۲) و وضعیت امکان‌پذیری

| شناسه TR | مسیر جفت‌یال (`[Ni, Nj, Nk]`) | توصیف منطقی مسیر | وضعیت (`Feasible / Infeasible`) |
| :---: | :--- | :--- | :---: |
| **`EP1`** | `[N1, N3, N4]` | شناسه غیرخالی $\rightarrow$ سن خارج از بازه `[16..100]` | `Feasible` |
| **`EP2`** | `[N1, N3, N5]` | شناسه غیرخالی $\rightarrow$ سن معتبر | `Feasible` |
| **`EP3`** | `[N3, N5, N6]` | سن معتبر $\rightarrow$ حضور در لیست سیاه | `Feasible` |
| **`EP4`** | `[N3, N5, N7]` | سن معتبر $\rightarrow$ عدم حضور در لیست سیاه | `Feasible` |
| **`EP5`** | `[N5, N7, N8]` | خارج از لیست سیاه $\rightarrow$ سابقه دوره منفی (`< 0`) | `Feasible` |
| **`EP6`** | `[N5, N7, N9]` | خارج از لیست سیاه $\rightarrow$ سابقه دوره معتبر (`>= 0`) | `Feasible` |
| **`EP7`** | `[N7, N9, N10]` | سابقه معتبر $\rightarrow$ عدم احراز پیش‌نیاز دوره | `Feasible` |
| **`EP8`** | `[N7, N9, N11]` | سابقه معتبر $\rightarrow$ احراز پیش‌نیاز دوره | `Feasible` |
| **`EP9`** | `[N9, N11, N12]` | احراز پیش‌نیاز $\rightarrow$ زیرکلاس `ScholarshipParticipant` | `Feasible` |
| **`EP10`** | `[N9, N11, N14]` | احراز پیش‌نیاز $\rightarrow$ کلاس پایه `Participant` | `Feasible` |
| **`EP11`** | `[N11, N12, N13]` | دانشجوی بورسیه $\rightarrow$ درصد بورسیه خارج از `[0..100]` | `Feasible` |
| **`EP12`** | `[N11, N12, N14]` | دانشجوی بورسیه $\rightarrow$ درصد بورسیه معتبر در `[0..100]` | `Feasible` |

* **برهان عدم وجود مسیر ناممکن (`Infeasible TRs = 0`):** گراف جریان کنترل این متد یک درخت تصمیم بدون حلقه است که در آن هر گره تصمیم (`N1, N3, N5, N7, N9, N11, N12`) یک ویژگی کاملاً مستقل و مجزا از شیء `Participant` (به ترتیب: شناسه، سن، لیست سیاه، تعداد دوره‌های قبلی، شرط پیش‌نیاز، نوع زیرکلاس و درصد بورسیه) را بررسی می‌کند. از آنجا که هیچ وابستگی داده‌ای یا تناقض منطقی میان شرط `False` یک گره و شرط گره بعدی وجود ندارد، برای هر ۱۲ جفت‌یال ورودی مستقلی وجود دارد که آن را اجرا می‌کند.
* **کمترین تعداد مسیر آزمون (`Minimal Test Paths`) و شکاف `baseline_ai`:** برای پوشش کامل تمام یال‌ها (شامل یال آغازین `[N1, N2]`) و تمام ۱۲ جفت‌یال، دقیقاً به **۸ مسیر آزمون (`P1` تا `P8`)** نیاز است که در کلاس `WhiteBoxCfgEdgePairTest` پیاده‌سازی شده‌اند:
  * `P1: [N1, N2]` (`cfgPath_P1_emptyId`)
  * `P2: [N1, N3, N4]` (`cfgPath_P2_ageOutOfRange_EP1`)
  * `P3: [N1, N3, N5, N6]` (`cfgPath_P3_blacklisted_EP2_EP3`)
  * `P4: [N1, N3, N5, N7, N8]` (`cfgPath_P4_invalidHistory_EP4_EP5`)
  * `P5: [N1, N3, N5, N7, N9, N10]` (`cfgPath_P5_prerequisiteFailed_EP6_EP7`)
  * `P6: [N1, N3, N5, N7, N9, N11, N14]` (`cfgPath_P6_validRegularParticipant_EP8_EP10`)
  * `P7: [N1, N3, N5, N7, N9, N11, N12, N13]` (`cfgPath_P7_invalidScholarshipPercent_EP9_EP11`)
  * `P8: [N1, N3, N5, N7, N9, N11, N12, N14]` (`cfgPath_P8_validScholarshipParticipant_EP9_EP12`)
  * **شکاف `baseline_ai`:** اگرچه تست‌های `baseline_ai` هر ۸ مسیر گره را پیموده بودند، اما زیرشاخه‌های شرط مرکب (`||`) در خطوط ۸۰ و ۸۵ را به صورت تفکیک‌شده در کنار سایر شروط پوشش نداده و مسیر `P5` را برای زیرکلاس `ScholarshipParticipant` (بدون معافیت) هرگز آزمایش نکرده بودند.

### ۲-۲. تحلیل `CACC` و رابطه `Subsumption` با `Branch Coverage`

در متد `calculatePayableAmount`، شرط مرکب تخفیف وفاداری به صورت $P = c_1 \land c_2 \land (c_3 \lor c_4)$ تعریف شده است:
* **$c_1$:** `participant.getCompletedCourses() > 0`
* **$c_2$:** `participant.hasPassedPlacementTest()`
* **$c_3$:** `participant.getAge() <= 30`
* **$c_4$:** `participant instanceof ScholarshipParticipant`

#### جدول طراحی جفت‌های `CACC` (`WhiteBoxCaccTest`)

| Major Clause | شرط تعیین‌کنندگی (`Determination`) | تست | $c_1$ | $c_2$ | $c_3$ | $c_4$ | خروجی شرط ($P$) | خروجی متد (`basePrice=100`) | نام متد تست در `whitebox` |
| :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :--- |
| **$c_1$** (`courses > 0`) | $c_2 = T \land (c_3 \lor c_4) = T$ | $T_{1a}$<br>$T_{1b}$ | **T** (`1`)<br>**F** (`0`) | T<br>T | T (`25`)<br>T (`25`) | F<br>F | **T**<br>**F** | `75` (`25%` تخفیف)<br>`95` (`5%` تخفیف) | `cacc_clause1_completedCourses` |
| **$c_2$** (`passed`) | $c_1 = T \land (c_3 \lor c_4) = T$ | $T_{2a}$<br>$T_{2b}$ | T (`1`)<br>T (`1`) | **T**<br>**F** | T (`25`)<br>T (`25`) | F<br>F | **T**<br>**F** | `75` (`25%` تخفیف)<br>`85` (`15%` تخفیف) | `cacc_clause2_placementTestPassed` |
| **$c_3$** (`age <= 30`) | $c_1 = T \land c_2 = T \land c_4 = F$ | $T_{3a}$<br>$T_{3b}$ | T (`1`)<br>T (`1`) | T<br>T | **T** (`30`)<br>**F** (`31`) | F<br>F | **T**<br>**F** | `75` (`25%` تخفیف)<br>`85` (`15%` تخفیف) | `cacc_clause3_ageAtMost30` |
| **$c_4$** (`Scholarship`) | $c_1 = T \land c_2 = T \land c_3 = F$ | $T_{4a}$<br>$T_{4b}$ | T (`1`)<br>T (`1`) | T<br>T | F (`31`)<br>F (`31`) | **T** (`sch=10%`)<br>**F** (عادی) | **T**<br>**F** | `75` (`25%` تخفیف)<br>`85` (`15%` تخفیف) | `cacc_clause4_scholarshipInstance` |

#### تحلیل کوتاه `Subsumption` (رابطه پوشش شاخه با `Edge-Pair` و `CACC`)
از نظر تئوری آزمون نرم‌افزار، معیارهای **`Edge-Pair`** و **`CACC`** هر دو معیار **`Branch Coverage`** را در بر می‌گیرند (**Subsume** می‌کنند)؛ به این معنا که هر مجموعه تستی که به پوشش ۱۰۰٪ `Edge-Pair` یا `CACC` دست یابد، به طور خودکار پوشش ۱۰۰٪ شاخه را در آن بخش تضمین می‌کند. با این حال، در همین پروژه دیدیم که **عکس این رابطه برقرار نیست**:
1. تست‌های `baseline_ai` در گزارش JaCoCo به پوشش ۱۰۰٪ شاخه در متد `calculatePayableAmount` رسیده بودند، اما برای تست بند $c_4$ (`instanceof ScholarshipParticipant`) از `scholarshipPercent = 40` استفاده کرده بودند که اثر `eligibleForLoyaltyDiscount` (`25%`) را در دستور `Math.max(discount, 40)` پنهان (`Mask`) می‌کرد؛ در حالی که `CACC` با الزام به تغییر خروجی قابل مشاهده (`scholarshipPercent = 10`) این نقص را برطرف کرد.
2. از سوی دیگر، پوشش کامل `Edge-Pair` و `CACC` در دو متد هدف (`validateParticipant` و `calculatePayableAmount`) نتوانست پوشش ۱۰۰٪ شاخه کل پروژه را در JaCoCo تضمین کند، زیرا شاخه‌هایی خارج از این دو متد (مانند شاخه `False` حلقه `while (!waitlist.isEmpty())` در خط ۱۴۴ متد `promoteNextWaitlisted` و شاخه `next == null` در خط ۱۴۷) خارج از حوزه این دو متد قرار داشتند.

---

## بخش سوم: تحلیل آزمون جهش، مدل `RIPR` و چالش‌های مفهومی

### ۳-۱. مقایسه آمار قبل و بعد (`Baseline` در برابر `Final`)

| سنجه اندازه‌گیری | خط پایه (`baseline_ai`) | پس از `blackbox` + `whitebox` | نسخه نهایی (`+ mutation`) | میزان تغییر کل |
| :--- | :---: | :---: | :---: | :---: |
| **تعداد کل کلاس‌ها / متدهای تست** | 2 کلاس / 17 تست | 6 کلاس / 52 تست | **7 کلاس / 55 تست** | `+38` تست هدفمند |
| **پوشش خط (`Line Coverage` - JaCoCo)** | `98.50%` (`131/133`) | `99.25%` (`132/133`) | **`99.25%` (`132/133`)** | `+0.75%` (پوشش خط 144) |
| **پوشش شاخه (`Branch Coverage` - JaCoCo)** | `96.08%` (`98/102`) | `97.06%` (`99/102`) | **`97.06%` (`99/102`)** | `+0.98%` |
| **موتانت‌های کشته‌شده (`Killed / Total`)** | `166 / 172` | `167 / 172` | **`169 / 172`** | `+3` موتانت غیرمعادل کشته‌شده |
| **امتیاز جهش (`Mutation Coverage`)** | `96.51% (~97%)` | `97.09% (~97%)` | **`98.26% (~98%)`** | `+1.75%` |
| **قدرت تست (`Test Strength`)** | `96.51% (~97%)` | `97.09% (~97%)` | **`98.26% (~98%)`** | `+1.75%` |

![اسکرین‌شات خلاصه گزارش نهایی PITest](images/pitest_final.png)

### ۳-۲. تحلیل زنجیره `RIPR` برای ۴ موتانت منتخب از گزارش خط پایه

| شماره خط | متد و شرح جهش (`Mutator`) | دسته‌بندی | مرحله شکست در `baseline_ai` | تحلیل `RIPR` و نام تست کشنده در مجموعه نهایی |
| :---: | :--- | :--- | :---: | :--- |
| **خط `121`** | متد `pay`<br>`VoidMethodCallMutator`: حذف فراخوانی `audit("PAYMENT_FAILED:...")` | **شکست در `Revealability`** | **`Revealability` (✗)**<br>(`R:✓, I:✓, P:✓, Rev:✗`) | تست `baseline_ai` خطای پرداخت را اجرا کرده و لیست `auditLog` آلوده شده بود، اما در `assert` خود فقط وجود `"LOCKED"` و `"UNLOCKED"` را چک کرده و هرگز لاگ `"PAYMENT_FAILED"` را بررسی نکرده بود. **تست کشنده:** `MutationKillTest#killLine121_paymentFailedAuditLogMustBeRecorded` |
| **خط `99`** | متد `calculatePayableAmount`<br>`RemoveConditionalMutator_EQUAL_ELSE`: جایگزینی شرط `instanceof ScholarshipParticipant` با `false` | **مرتبط با ارث‌بری و زیرکلاس** | **`Propagation` (✗)**<br>(موتانت معادل ساختاری) | متد بازنویسی‌شده `ScholarshipParticipant#getMaximumDiscountPercent()` از قبل مقدار `Math.max(super, scholarshipPercent)` را در خط ۹۲ وارد `discount` کرده و خط ۹۷ فقط آن را افزایش می‌دهد. بنابراین شرط خط ۹۹ همواره `discount` را بدون تغییر باقی می‌گذارد و به هیچ خروجی متفاوتی منتشر (`Propagate`) نمی‌شود. |
| **خط `158`** | متد `activeEnrollmentCount`<br>`RemoveConditionalMutator_EQUAL_IF`: تغییر شرط `record.status == Status.ENROLLED` به `false` | **اثر جانبی وضعیت قطعی بر ظرفیت** | **`Infection` / `Propagation` (✗)** | در تست‌های `baseline_ai` پس از تغییر وضعیت یک رکورد به `ENROLLED` (پرداخت موفق)، هیچ ثبت‌نام جدیدی در مرز ظرفیت انجام نشده بود تا شمارش نشدن دانشجوی قطعی به عنوان صندلی اشغال‌شده آشکار شود. **تست کشنده:** `MutationKillTest#killLine158_enrolledParticipantConsumesActiveCapacity` |
| **خط `144`** | متد `promoteNextWaitlisted`<br>`RemoveConditionalMutator_EQUAL_IF`: تغییر شرط `while (!waitlist.isEmpty())` به `true` | **حالت مرزی صف انتظار خالی** | **`Infection` (✗)** | در تست خط پایه، هنگام بازپرداخت (`REFUNDED`) همیشه حداقل یک نفر در صف انتظار حضور داشت (`!waitlist.isEmpty() == true`). با اجرای لغو روی دانشجوی `ENROLLED` در حالت صف خالی، موتانت وارد حلقه بی‌نهایت شده و استثنا پرتاب می‌کند. **تست کشنده:** `BlackBoxFsmTest#transitions_T3_T7_T10_emptyWaitlist_and_ForbiddenLoops` |

### ۳-۳. شناسایی و اثبات ۲ موتانت معادل (`Equivalent Mutants`)

1. **موتانت معادل اول — خط ۱۴۷ (`CourseEnrollment#promoteNextWaitlisted`) — عملگر `RemoveConditionalMutator_EQUAL_IF` (`next != null` و `next.status == Status.WAITLISTED` $\rightarrow$ `true`):**
   * **برهان هم‌ارزی:** در کل کلاس `CourseEnrollment`، تنها نقطه درج شناسه در صف `waitlist` خط ۵۷ متد `register` است که بلافاصله پیش از آن رکورد متناظر با وضعیت `Status.WAITLISTED` در نقشه `records` قرار داده شده است. همچنین تنها نقاط خروج یا تغییر وضعیت یک رکورد `WAITLISTED` عبارت‌اند از: متد `cancel` (خط ۱۳۶) که صریحاً دستور `waitlist.remove(participantId)` را اجرا می‌کند، و خود متد `promoteNextWaitlisted` که با `waitlist.removeFirst()` عنصر را برمی‌دارد. بنابراین طبق نامتغیر ساختاری کلاس (`Class Invariant`)، هر شناسه‌ای که در `waitlist` وجود دارد همواره در `records` دارای رکورد غیرتهی (`next != null`) و وضعیت قطعی `Status.WAITLISTED` است؛ در نتیجه جایگزین کردن هر یک از این دو شرط با `true` با هیچ ورودی معتبری رفتار قابل مشاهده برنامه را تغییر نمی‌دهد.

2. **موتانت معادل دوم — خط ۹۹ (`CourseEnrollment#calculatePayableAmount`) — عملگر `RemoveConditionalMutator_EQUAL_ELSE` (`if (participant instanceof ScholarshipParticipant scholarship)` $\rightarrow$ `false`):**
   * **برهان هم‌ارزی:** در خط ۹۲ متد `calculatePayableAmount`، مقدار اولیه تخفیف به صورت `discount = Math.min(participant.getMaximumDiscountPercent(), 100)` محاسبه می‌شود. از آنجا که در کلاس `ScholarshipParticipant` (که به صورت `final` تعریف شده) متد `getMaximumDiscountPercent()` بازنویسی شده و مقدار `Math.max(super.getMaximumDiscountPercent(), scholarshipPercent)` را برمی‌گرداند، در پایان خط ۹۲ همواره نامساوی $\text{discount} \ge \min(100, \text{scholarshipPercent})$ برقرار است. در ادامه (خط ۹۷)، مقدار `discount` فقط می‌تواند ثابت بماند یا افزایش یابد (`Math.min(100, discount + 10)`) و هرگز کاهش نمی‌یابد. بنابراین هنگام رسیدن به خط ۹۹، مقدار `discount` از پیش بزرگ‌تر یا مساوی مقدار اعمال‌شده در خط ۹۹ است و حذف کامل این بلوک شرطی برای تمام ورودی‌های ممکن خروجی یکسانی تولید می‌کند.

### ۳-۴. پاسخ دو چالش مفهومی کوتاه

1. **جهش ضعیف بدون جهش قوی (`Weak vs. Strong Mutation`):**
   * **موتانت و ورودی دقیق:** در متد `calculatePayableAmount`، فرض کنید در خط ۹۷ عبارت `discount = Math.min(100, discount + 10)` به `discount = discount + 10` جهش یابد (حذف سقف `100` در مرحله تخفیف وفاداری)، و ورودی تست یک `ScholarshipParticipant` با `completedCourses = 1`، `placementTestPassed = true`، `age = 25` و `scholarshipPercent = 95` باشد.
   * **تحلیل `Weak` در برابر `Strong`:** در پایان اجرای خط ۹۷، مقدار متغیر داخلی `discount` در کد اصلی برابر `100` و در نسخه جهش‌یافته برابر `105` است؛ بنابراین وضعیت داخلی آلوده شده (`Infection` رخ داده) و موتانت به صورت **ضعیف (`Weak`) کشته می‌شود**. اما بلافاصله در خط ۹۹ دستور `discount = Math.min(100, Math.max(discount, scholarship.getScholarshipPercent()))` اجرا می‌شود که مقدار `105` را دوباره به `100` برش می‌دهد (`Masking`)؛ در نتیجه خروجی نهایی متد (`payableAmount = 0`) تغییری نمی‌کند و موتانت به صورت **قوی (`Strong`) زنده می‌ماند**.

2. **چالش پیش‌فرض بنیادین آزمون جهش (`Competent Programmer Hypothesis`):**
   * **خطای فرضی عبورکننده از مجموعه تست نهایی:** فرض کنید در کلاس `CourseEnrollment`، هنگام محاسبه قیمت نهایی در خط ۱۰۱ به جای فرمول صحیح `basePrice - (basePrice * discount / 100)`، توسعه‌دهنده به اشتباه از تقسیم ممیز شناور با گرد کردن رو به بالا (`Math.ceil`) استفاده کند یا در متد `register` شرط بررسی تکراری بودن شناسه (`if (records.containsKey(...))`) را تنها برای رکوردهای غیر از `REJECTED` اعمال کند (یعنی اجازه دهد فردی که قبلاً `REJECTED` شده، در صورت اصلاح اطلاعات دوباره با همان شناسه ثبت‌نام کند).
   * **علت مفهومی عدم کشف:** آزمون جهش بر پایه فرضیه برنامه‌نویس کارآمد (`Competent Programmer Hypothesis`) تنها تغییرات نحوی کوچک و محلی (مانند تغییر یک عملگر مقایسه‌ای یا حذف یک خط) را شبیه‌سازی می‌کند و قادر به تولید تغییرات ساختاری یا بازطراحی قوانین کسب‌وکار نیست. از آنجا که تمام تست‌های ما نیز بر اساس رفتار فعلی کد برای شناسه‌های تکراری (`ALREADY_PROCESSED`) نوشته شده‌اند، چنین تغییر منطقی چندخطی بدون بازبینی نیازمندی‌های کسب‌وکار از تمام تست‌ها عبور می‌کند.

### ۳-۵. جمع‌بندی تحلیلی و قاعده توقف (`Stopping Criterion`)

مقایسه نتایج خط پایه (`baseline_ai`) با مجموعه تست نهایی نشان می‌دهد که ابزارهای پوشش ساختاری مانند `JaCoCo` به تنهایی می‌توانند بسیار گمراه‌کننده باشند؛ زیرا هوش مصنوعی در مرحله صفر با تنها ۱۷ تست به پوشش خط `98.5%` و پوشش شاخه `96.1%` دست یافت، اما این پوشش بالا ناشی از اجرای کد بدون اوراکل‌های دقیق (`Assert` روی لاگ‌های خطا و آثار جانبی) و وجود اثرهای پوشاننده (`Masking`) در محاسبات تخفیف بود. نقاط کور سیستماتیک AI در این پروژه شامل سه محور بود: (۱) بی‌توجهی به مرزهای وابسته به زیرکلاس و ترکیب تخفیف‌ها، (۲) مدل‌سازی ناقص متغیرهای حالت ضمنی در ماشین حالت (مانند عدم بازنشانی `failedAttempts` پس از انقضای قفل و تفاوت رفتار صف انتظار هنگام لغو)، و (۳) اوراکل‌های ناقص در بررسی `auditLog` و شمارش ظرفیت فعال.

از سوی دیگر، تجربه این پروژه نشان می‌دهد که تلاش برای رسیدن به عدد مطلق `100%` در پوشش ساختاری یا امتیاز جهش نه همیشه ممکن است و نه از نظر اقتصادی منطقی. وجود شاخه‌های دفاعی و نامتغیرهای ساختاری در کد (مانند شرط بررسی وضعیت `WAITLISTED` در متد `promoteNextWaitlisted` در خط ۱۴۷ و شرط تکراری تخفیف در خط ۹۹) باعث ایجاد **موتانت‌های معادل (`Equivalent Mutants`)** و شاخه‌های دست‌نیافتنی می‌شود که هیچ ورودی معتبری نمی‌تواند آن‌ها را از کد اصلی متمایز کند. بنابراین، **قاعده توقف منطقی (`Stopping Criterion`)** در آزمون نرم‌افزار رسیدن به پوشش کامل نیازمندی‌های رفتاری (`EP/BVA`, `EFSM`)، پوشش کامل شروط منطقی مستقل (`CACC`)، و کشتن ۱۰۰٪ موتانت‌های غیرمعادل است؛ به طوری که هر شاخه یا موتانت باقیمانده با برهان دقیق هم‌ارزی یا دست‌نیافتنی بودن توجیه شود.