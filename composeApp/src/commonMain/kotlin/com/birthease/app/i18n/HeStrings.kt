package com.birthease.app.i18n

import com.birthease.app.domain.contraction.LaborPatternRule
import com.birthease.app.domain.model.BirthGoal
import com.birthease.app.domain.model.ContractionIntensity
import com.birthease.app.domain.model.Equipment
import com.birthease.app.domain.model.ExerciseCategory
import com.birthease.app.domain.model.PregnancyStage
import com.birthease.app.domain.model.Trimester

/**
 * Hebrew. The user is addressed in the feminine singular (pregnancy app convention);
 * the partner is "בן/בת הזוג". Brand names (BirthEase, BirthEase Plus) stay in Latin script.
 */
object HeStrings : Strings {
    override val language = AppLanguage.HEBREW

    private fun days(n: Int): String = when (n) {
        1 -> "יום אחד"
        2 -> "יומיים"
        else -> "$n ימים"
    }

    private fun contractions(n: Int): String = if (n == 1) "ציר אחד" else "$n צירים"

    override val start = "התחלה"
    override val stop = "עצירה"
    override val pause = "השהיה"
    override val continueLabel = "המשך"
    override val back = "חזרה"
    override val done = "סיום"
    override val delete = "מחיקה"
    override val keep = "השארה"
    override val tryAgain = "ניסיון חוזר"
    override val pleaseWait = "רק רגע…"
    override val plusBadge = "Plus"
    override val plusName = "BirthEase Plus"
    override val seePlus = "לפרטים על BirthEase Plus"
    override val restorePurchases = "שחזור רכישות"
    override val termsShort = "תנאים"
    override val privacyShort = "פרטיות"
    override val termsOfService = "תנאי שימוש"
    override val privacyPolicy = "מדיניות פרטיות"
    override val settings = "הגדרות"
    override val favorite = "מועדף"
    override val languageTitle = "שפה"
    override val languageSystem = "לפי שפת הטלפון"

    override val tabToday = "היום"
    override val tabLibrary = "תרגילים"
    override val tabBreathe = "נשימה"
    override val tabContractions = "צירים"

    override val welcome = "ברוכה הבאה ל-BirthEase"
    override val warningSignsIntro = "הפסיקי ופני לגורם המטפל אם את מבחינה באחד מאלה:"
    override val weekQuestion = "באיזה שבוע את?"
    override val weekExplain = "כך נוכל להתאים לך תרגילים לשליש ההריון."
    override val weekNotSure = "עדיין לא בטוחה"
    override fun weekLabel(week: Int) = "שבוע $week"
    override val weekPreferNot = "מעדיפה לא לציין / לא בטוחה"
    override val goalQuestion = "מה המטרה העיקרית שלך?"
    override val remindersTitle = "תזכורות עדינות"
    override val remindersBody = "תזכורת יומית קצרה לשגרת 10 הדקות שלך. אפשר לשנות בכל עת."
    override val dailyReminder = "תזכורת יומית לשגרה"
    override val morning = "בוקר"
    override val afternoon = "צהריים"
    override val evening = "ערב"
    override val startUsing = "בואי נתחיל"

    override val todayTitle = "היום"
    override fun weekAndTrimester(week: Int, trimester: Trimester) = "שבוע $week · ${trimester(trimester)}"
    override val yourPregnancy = "ההריון שלך"
    override fun dueDateLine(daysUntilDue: Int) = when {
        daysUntilDue > 0 -> "עוד ${days(daysUntilDue)} עד תאריך הלידה המשוער"
        daysUntilDue == 0 -> "היום הוא תאריך הלידה המשוער"
        else -> "${days(-daysUntilDue)} אחרי תאריך הלידה המשוער"
    }
    override val todaysTip = "הטיפ להיום"
    override fun routineTitle(minutes: Int) = if (minutes == 1) "השגרה שלך: דקה אחת" else "השגרה שלך: $minutes דקות"
    override val calmBreathingTitle = "נשימה מרגיעה"
    override val calmBreathingBody = "דקה של נשימה כלפי מעלה: שאיפה ל-4, נשיפה ל-6."
    override val unlockFullPrep = "לפתיחת ההכנה המלאה"
    override val unlockFullPrepBody = "תרגילי כדור לידה ותרגילים עם בן/בת הזוג, כל סוגי הנשימה ומאמנת קולית."
    override val laborButtonDescription = "אני בלידה. פתיחת מצב צירים."
    override val laborButtonTitle = "אני בלידה"
    override val laborButtonSubtitle = "פתיחת מצב צירים"

    override val libraryTitle = "ספריית תרגילים"
    override val all = "הכול"
    override val favorites = "מועדפים"
    override val noFavorites = "עדיין אין מועדפים. הקישי על הלב בתרגיל כלשהו כדי לשמור אותו כאן."
    override val withPartner = "עם בן/בת הזוג"

    override val addFavorite = "הוספה למועדפים"
    override val removeFavorite = "הסרה מהמועדפים"
    override fun startWithDuration(duration: String) = "התחלה · $duration"
    override val unlockWithPlus = "לפתיחה עם BirthEase Plus"
    override val aBirthPartner = "בן/בת זוג ללידה"
    override fun youllNeed(items: List<String>) = "מה צריך: " + items.joinToString(" · ")
    override val howToDoIt = "איך עושים את זה"
    override val whyItHelpsTitle = "למה זה עוזר בלידה"
    override val safetyPrecautions = "אמצעי זהירות"
    override val stopIfUnwell = "הפסיקי אם את מרגישה כאב, סחרחורת או כל דבר חריג."
    override fun suitableFor(stages: List<String>) = "מתאים ל: " + stages.joinToString(", ")
    override val lockedExercise = "התרגיל הזה הוא חלק מ-BirthEase Plus."
    override val wellDone = "כל הכבוד"
    override fun roundOf(round: Int, total: Int) = "סבב $round מתוך $total"
    override val restAndNotice = "קחי רגע לנוח ולהרגיש איך את מרגישה."
    override val doItAgain = "שוב"
    override val restart = "מההתחלה"
    override val skip = "דילוג"
    override fun exerciseDuration(totalSeconds: Int): String {
        val m = totalSeconds / 60
        val s = totalSeconds % 60
        return when {
            m == 0 -> "$s שנ׳"
            s == 0 -> "$m דק׳"
            else -> "$m דק׳ $s שנ׳"
        }
    }

    override val breathingTitle = "נשימות ללידה"
    override fun lockedPatternChip(title: String) = "$title · Plus"
    override val tapStartWhenReady = "הקישי על התחלה כשאת מוכנה"
    override val unlockAllBreathing = "לפתיחת כל סוגי הנשימה"
    override val eyesClosedTitle = "מצב עיניים עצומות"
    override val eyesClosedBody = "מסך כהה. עקבי אחרי הרטט והצלילים."
    override val tapToStop = "הקישי לעצירה"
    override val startWave = "התחלת גל (ציר מתחיל)"

    override val waveTracker = "מעקב צירים"
    override val shareLog = "שיתוף יומן הצירים"
    override val startContraction = "התחלת ציר"
    override val stopContraction = "סיום ציר"
    override val contractionWord = "ציר"
    override val breatheSlowlyTapStop = "נשמי לאט. הקישי על עצירה כשהגל דועך."
    override fun lastStartedAgo(clock: String) = "הציר האחרון התחיל לפני $clock"
    override val tapStartWhenBegins = "הקישי על התחלה כשציר מתחיל."
    override val avgDuration = "משך ממוצע"
    override val avgFrequency = "תדירות ממוצעת"
    override val breatheWithMe = "נשמי איתי"
    override val fullHistory = "היסטוריה מלאה"
    override val columnStart = "התחלה"
    override val columnDuration = "משך"
    override val columnFrequency = "תדירות"
    override val deleteContraction = "מחיקת הציר הזה"
    override val deleteContractionTitle = "למחוק את הציר הזה?"
    override val deleteContractionBody = "השתמשי בזה אם הקשת בטעות."
    override fun patternMatched(rule: LaborPatternRule) =
        "הצירים שלך תואמים את דפוס ${rule.name}. כדאי להתקשר למיילדת או לבית החולים."
    override val patternMatchedFollowUp =
        "פעלי לפי הנחיות הצוות המטפל — ייתכן שירצו שתתקשרי מוקדם או מאוחר יותר. " +
            "התקשרי מיד אם ירדו לך מים, אם יש דימום או אם התינוק זז פחות."
    override val patternBuildingTitle = "הצירים קרובים וסדירים"
    override fun patternBuildingProgress(minutes: Long, required: Int) = "נמשך $minutes מתוך $required דקות."
    override val historyTitle = "היסטוריית צירים"
    override val exportAll = "ייצוא הכול"
    override val last24hTitle = "מוצגות 24 השעות האחרונות"
    override val last24hBody = "כל מה שתיעדת נשמר. ב-BirthEase Plus תוכלי לראות את כל ההיסטוריה ולייצא לרופא."
    override val noContractions = "עדיין לא תועדו צירים."
    override fun sessionSummary(count: Int, avgDuration: String, avgFrequency: String) =
        "${contractions(count)} · בממוצע $avgDuration כל $avgFrequency"
    override val shareSession = "שיתוף המעקב הזה"
    override fun sessionShareSubject(date: String) = "יומן צירים $date"
    override fun sessionHeader(date: String) = "מעקב שהתחיל ב-$date"
    override val historyShareSubject = "היסטוריית צירים מ-BirthEase"

    override val logSubject = "יומן צירים"
    override val logTitle = "BirthEase — יומן צירים"
    override fun logCount(count: Int) = "מספר צירים: $count"
    override fun logAverageDuration(value: String) = "משך ממוצע: $value"
    override fun logAverageFrequency(value: String) = "תדירות ממוצעת: כל $value"
    override val logColumns = "התחלה | משך | תדירות | עוצמה"
    override val logEmpty = "לא תועדו צירים שהסתיימו."
    override fun duration(millis: Long): String {
        val total = (millis / 1000).coerceAtLeast(0)
        val m = total / 60
        val s = total % 60
        return if (m == 0L) "$s שנ׳" else "$m דק׳ ${twoDigits(s)} שנ׳"
    }

    override val defaultPaywallHeadline = "מוכנה לכל גל"
    override val alwaysFree = "מעקב הצירים, הנשימה כלפי מעלה ותרגילי הבסיס נשארים חינמיים, תמיד."
    override val plusFeatures = listOf(
        "כל תרגילי כדור הלידה, לחץ נגדי של בן/בת הזוג ותרגילים לכל שליש",
        "נשימת גל ונשימה כלפי מטה לכל שלב בלידה",
        "תרגול עם הדרכה קולית, בעיניים עצומות",
        "היסטוריית צירים ללא הגבלה וייצוא לרופא",
    )
    override val plansUnavailable = "המסלולים אינם זמינים כרגע. נסי שוב מאוחר יותר."
    override val storeUnreachable = "אין חיבור לחנות. בדקי את החיבור לאינטרנט ונסי שוב."
    override val purchasesUnavailable = "רכישות אינן זמינות בגרסה הזו."
    override val purchaseFailed = "הרכישה לא הושלמה ולא חויבת. נסי שוב."
    override val noPurchasesForAccount = "לא נמצאו רכישות קודמות בחשבון הזה."
    override val startTrial = "התחלת ניסיון חינם ל-7 ימים"
    override val buyOnce = "קנייה חד־פעמית, לתמיד"
    override val monthly = "חודשי"
    override val yearly = "שנתי"
    override val lifetime = "לכל החיים"
    override fun trialThenYearly(price: String) = "7 ימים חינם, ואז $price לשנה"
    override val oneTimePurchase = "רכישה חד־פעמית"
    override val renewsMonthly = "מתחדש מדי חודש עד לביטול. אפשר לבטל בכל עת בהגדרות החשבון בחנות."
    override val renewsYearlyAfterTrial =
        "חינם ל-7 ימים, ולאחר מכן חיוב שנתי עד לביטול. כדי לא להיות מחויבת, בטלי לפחות 24 שעות לפני סוף תקופת הניסיון."
    override val renewsYearly = "מתחדש מדי שנה עד לביטול. אפשר לבטל בכל עת בהגדרות החשבון בחנות."
    override val lifetimeNote = "תשלום אחד. ללא מנוי."

    override val plusRestored = "BirthEase Plus שוחזר."
    override val noPurchasesFound = "לא נמצאו רכישות קודמות."
    override val display = "תצוגה"
    override val themeSystem = "לפי הגדרות הטלפון"
    override val themeLight = "בהיר"
    override val themeLowLight = "מצב תאורה עמומה ללידה"
    override val guidance = "הדרכה"
    override val vibrationCues = "רטט מנחה"
    override val softChimes = "צלילים רכים"
    override val voiceCoach = "מאמנת קולית"
    override val voiceCoachPlus = "מאמנת קולית · BirthEase Plus"
    override val subscription = "מנוי"
    override val plusActive = "BirthEase Plus פעיל."
    override val freePlan = "את במסלול החינמי."
    override val manageSubscription = "ניהול המנוי"
    override val backupSync = "גיבוי וסנכרון"
    override val syncIdle = "ממתין לסנכרון."
    override val syncing = "מסנכרן…"
    override fun backedUpAt(time: String) = "גובה בשעה $time."
    override val syncDeferred = "נשמר בטלפון. יגובה כשיהיה חיבור לאינטרנט."
    override val anonymousNote =
        "הנתונים שלך מגובים באופן פרטי להתקנה הזו. קשרי חשבון Google או Apple כדי להשתמש בהם בטלפון אחר."
    override val syncNow = "סנכרון עכשיו"
    override val safetyLegal = "בטיחות ומידע משפטי"

    override val reminderTitle = "הגיע הזמן לשגרה שלך"
    override val reminderBody = "כמה דקות רגועות של תנועה ונשימה. הגוף שלך יודה לך."
    override val reminderChannelName = "תזכורות לשגרה היומית"
    override val notificationsBlocked = "ההתראות של BirthEase כבויות. אפשר להפעיל אותן בהגדרות הטלפון."

    override val account = "חשבון"
    override val accountBenefit = "התחברי כדי לשמור את ההיסטוריה שלך גם אם תחליפי או תאפסי את הטלפון."
    override val continueWithGoogle = "המשך עם Google"
    override val continueWithApple = "המשך עם Apple"
    override fun signedInAs(emailOrName: String?) = if (emailOrName.isNullOrBlank()) "את מחוברת." else "מחוברת בתור $emailOrName"
    override val accountLinked = "החשבון שלך מחובר. ההיסטוריה שלך מגובה עכשיו."
    override val switchedAccount = "התחברת לחשבון הקיים שלך. הנתונים מהטלפון הזה נוספו אליו."
    override val signInFailed = "ההתחברות לא הצליחה. נסי שוב."
    override val signInUnavailable = "ההתחברות עדיין לא מוגדרת בגרסה הזו."
    override val signOut = "התנתקות"
    override val signOutNote = "הנתונים שלך נשארים בטלפון."

    override fun category(category: ExerciseCategory) = when (category) {
        ExerciseCategory.PRENATAL_PREP -> "הכנה ללידה"
        ExerciseCategory.BIRTH_BALL -> "כדור לידה"
        ExerciseCategory.LABOR_POSITIONS -> "תנוחות להקלה בלידה"
        ExerciseCategory.PELVIC_FLOOR_RELAXATION -> "הרפיית רצפת האגן"
    }

    override fun categoryDescription(category: ExerciseCategory) = when (category) {
        ExerciseCategory.PRENATAL_PREP -> "תנועה עדינה לאגן, לירכיים ולגב לאורך כל שלושת השלישים."
        ExerciseCategory.BIRTH_BALL -> "תנועות על כדור פיזיו ששומרות על אגן גמיש ומקלות על לחץ בגב."
        ExerciseCategory.LABOR_POSITIONS -> "תנוחות וטכניקות עם בן/בת הזוג להתמודדות עם צירים."
        ExerciseCategory.PELVIC_FLOOR_RELAXATION -> "הארכה ושחרור של רצפת האגן כהכנה ללידה."
    }

    override fun equipment(equipment: Equipment) = when (equipment) {
        Equipment.YOGA_MAT -> "מזרן או משטח רך"
        Equipment.BIRTH_BALL -> "כדור לידה"
        Equipment.PILLOWS -> "כריות"
        Equipment.YOGA_BLOCK -> "בלוק יוגה או כרית קשיחה"
        Equipment.REBOZO_SCARF -> "ריבוזו או צעיף ארוך"
        Equipment.STURDY_SUPPORT -> "קיר, משטח עבודה או כיסא יציב"
        Equipment.BED_OR_COUCH -> "מיטה או ספה"
    }

    override fun stage(stage: PregnancyStage) = when (stage) {
        PregnancyStage.FIRST_TRIMESTER -> "שליש ראשון"
        PregnancyStage.SECOND_TRIMESTER -> "שליש שני"
        PregnancyStage.THIRD_TRIMESTER -> "שליש שלישי"
        PregnancyStage.EARLY_LABOR -> "שלב לטנטי בלידה"
        PregnancyStage.ACTIVE_LABOR -> "לידה פעילה"
        PregnancyStage.PUSHING_STAGE -> "שלב הלחיצות"
    }

    override fun goal(goal: BirthGoal) = when (goal) {
        BirthGoal.PRENATAL_PELVIC_PREP -> "הכנת האגן ללידה"
        BirthGoal.LOWER_BACK_RELIEF -> "הקלה בכאבי גב תחתון"
        BirthGoal.ACTIVE_LABOR_BREATHING -> "נשימות ללידה פעילה"
    }

    override fun goalDescription(goal: BirthGoal) = when (goal) {
        BirthGoal.PRENATAL_PELVIC_PREP -> "לשמור על ירכיים ואגן גמישים ומוכנים ללידה."
        BirthGoal.LOWER_BACK_RELIEF -> "להקל על הלחץ בגב שגובר ככל שהתינוק גדל."
        BirthGoal.ACTIVE_LABOR_BREATHING -> "לתרגל נשימה רגועה ותנוחות לצירים."
    }

    override fun trimester(trimester: Trimester) = when (trimester) {
        Trimester.FIRST -> "שליש ראשון"
        Trimester.SECOND -> "שליש שני"
        Trimester.THIRD -> "שליש שלישי"
    }

    override fun intensity(intensity: ContractionIntensity) = when (intensity) {
        ContractionIntensity.MILD -> "קל"
        ContractionIntensity.MODERATE -> "בינוני"
        ContractionIntensity.STRONG -> "חזק"
    }

    override val disclaimerTitle = "לפני שמתחילים"
    override val disclaimerBody =
        "BirthEase מציעה מידע כללי על תנועה, נשימה ונוחות בהריון ובלידה. " +
            "זה אינו ייעוץ רפואי ואינו מחליף את הטיפול של רופא/ת הנשים, המיילדת או גורם מטפל אחר.\n\n" +
            "התייעצי עם רופא/ת הנשים או המיילדת לפני שאת מתחילה כל פעילות גופנית בהריון, במיוחד אם ההריון " +
            "שלך בסיכון, אם יש בעיה בשליה, לחץ דם גבוה, היסטוריה של לידה מוקדמת או כל סיבוך אחר.\n\n" +
            "מעקב הצירים הוא כלי עזר בלבד. פעלי תמיד לפי הנחיות הצוות המטפל לגבי מתי להתקשר או להגיע לבית החולים."
    override val disclaimerAccept = "הבנתי"
    override val emergencyNotice = "במקרה חירום, התקשרי מיד למוקד החירום המקומי (בישראל: מד״א 101)."
    override val warningSigns = listOf(
        "דימום מהנרתיק",
        "דליפה או ירידה של נוזלים מהנרתיק",
        "צירים סדירים וכואבים לפני שבוע 37",
        "סחרחורת או תחושת עילפון",
        "כאב בחזה או קוצר נשימה לפני פעילות",
        "כאב ראש שלא חולף",
        "כאב או נפיחות בשוק",
        "התינוק זז פחות מהרגיל",
    )
    override val dailyTips = listOf(
        "עייפות היא דבר רגיל עכשיו. תנועה עדינה כמו חתול-פרה מקלה על נוקשות — ונוחי כשצריך.",
        "התחילי להעדיף תנוחות בעמידה או בשכיבה על הצד במקום שכיבה ממושכת על הגב.",
        "תרגלי נשימה כלפי מעלה כמה דקות ביום, כדי שתהיה טבעית כשהלידה תתחיל.",
        "נסי לשבת על כדור לידה במקום כיסא — ישיבה כשהירכיים גבוהות מהברכיים מקלה על הגב.",
        "ארזי את התיק לבית החולים ושתפי את מעקב הצירים עם בן/בת הזוג ללידה.",
        "תרגלי עם בן/בת הזוג את תנוחות הלידה האהובות עלייך, כדי ששניכם תכירו אותן היטב.",
    )

    override val exercises: Map<String, ExerciseText> get() = HeContent.exercises
    override val breathing: Map<String, BreathingText> get() = HeContent.breathing
}
