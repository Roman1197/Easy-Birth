package com.birthease.app.i18n

import com.birthease.app.domain.contraction.LaborPatternRule
import com.birthease.app.domain.model.BirthGoal
import com.birthease.app.domain.model.ContractionIntensity
import com.birthease.app.domain.model.Equipment
import com.birthease.app.domain.model.ExerciseCategory
import com.birthease.app.domain.model.PregnancyStage
import com.birthease.app.domain.model.Trimester

/** Russian. Polite "вы" throughout; brand names stay in Latin script. */
object RuStrings : Strings {
    override val language = AppLanguage.RUSSIAN

    private fun days(n: Int): String = "$n ${ruPlural(n.toLong(), "день", "дня", "дней")}"
    private fun contractions(n: Int): String = "$n ${ruPlural(n.toLong(), "схватка", "схватки", "схваток")}"

    override val start = "Старт"
    override val stop = "Стоп"
    override val pause = "Пауза"
    override val continueLabel = "Продолжить"
    override val back = "Назад"
    override val done = "Готово"
    override val delete = "Удалить"
    override val keep = "Оставить"
    override val tryAgain = "Повторить"
    override val pleaseWait = "Подождите…"
    override val plusBadge = "Plus"
    override val plusName = "BirthEase Plus"
    override val seePlus = "Подробнее о BirthEase Plus"
    override val restorePurchases = "Восстановить покупки"
    override val termsShort = "Условия"
    override val privacyShort = "Конфиденциальность"
    override val termsOfService = "Условия использования"
    override val privacyPolicy = "Политика конфиденциальности"
    override val settings = "Настройки"
    override val favorite = "Избранное"
    override val languageTitle = "Язык"
    override val languageSystem = "Как в телефоне"

    override val tabToday = "Сегодня"
    override val tabLibrary = "Упражнения"
    override val tabBreathe = "Дыхание"
    override val tabContractions = "Схватки"

    override val welcome = "Добро пожаловать в BirthEase"
    override val warningSignsIntro = "Прекратите занятие и свяжитесь с врачом, если заметите:"
    override val weekQuestion = "Какой у вас срок?"
    override val weekExplain = "Так мы подберём упражнения для вашего триместра."
    override val weekNotSure = "Пока не знаю"
    override fun weekLabel(week: Int) = "$week-я неделя"
    override val weekPreferNot = "Не хочу указывать / не знаю"
    override val goalQuestion = "Какая у вас главная цель?"
    override val remindersTitle = "Мягкие напоминания"
    override val remindersBody = "Короткое ежедневное напоминание о 10-минутной программе. Это можно изменить в любой момент."
    override val dailyReminder = "Ежедневное напоминание"
    override val morning = "Утром"
    override val afternoon = "Днём"
    override val evening = "Вечером"
    override val startUsing = "Начать"

    override val todayTitle = "Сегодня"
    override fun weekAndTrimester(week: Int, trimester: Trimester) = "$week-я неделя · ${trimester(trimester)}"
    override val yourPregnancy = "Ваша беременность"
    override fun dueDateLine(daysUntilDue: Int) = when {
        daysUntilDue > 0 -> "До предполагаемой даты родов: ${days(daysUntilDue)}"
        daysUntilDue == 0 -> "Сегодня предполагаемая дата родов"
        else -> "${days(-daysUntilDue)} после предполагаемой даты родов"
    }
    override val todaysTip = "Совет дня"
    override fun routineTitle(minutes: Int) =
        "Ваша программа на $minutes ${ruPlural(minutes.toLong(), "минуту", "минуты", "минут")}"
    override val calmBreathingTitle = "Спокойное дыхание"
    override val calmBreathingBody = "Минута восходящего дыхания: вдох на 4, выдох на 6."
    override val unlockFullPrep = "Открыть полную подготовку"
    override val unlockFullPrepBody = "Упражнения на фитболе и с партнёром, все виды дыхания и голосовой тренер."
    override val laborButtonDescription = "У меня начались роды. Открыть режим схваток."
    override val laborButtonTitle = "У меня роды"
    override val laborButtonSubtitle = "Открыть режим схваток"

    override val libraryTitle = "Библиотека упражнений"
    override val all = "Все"
    override val favorites = "Избранное"
    override val noFavorites = "Пока пусто. Нажмите на сердечко у любого упражнения, чтобы сохранить его здесь."
    override val withPartner = "С партнёром"

    override val addFavorite = "Добавить в избранное"
    override val removeFavorite = "Убрать из избранного"
    override fun startWithDuration(duration: String) = "Начать · $duration"
    override val unlockWithPlus = "Открыть с BirthEase Plus"
    override val aBirthPartner = "Партнёр по родам"
    override fun youllNeed(items: List<String>) = "Понадобится: " + items.joinToString(" · ")
    override val howToDoIt = "Как выполнять"
    override val whyItHelpsTitle = "Чем это помогает в родах"
    override val safetyPrecautions = "Меры предосторожности"
    override val stopIfUnwell = "Остановитесь, если почувствуете боль, головокружение или что-то необычное."
    override fun suitableFor(stages: List<String>) = "Подходит: " + stages.joinToString(", ")
    override val lockedExercise = "Это упражнение входит в BirthEase Plus."
    override val wellDone = "Отлично"
    override fun roundOf(round: Int, total: Int) = "Подход $round из $total"
    override val restAndNotice = "Отдохните и прислушайтесь к своим ощущениям."
    override val doItAgain = "Ещё раз"
    override val restart = "Заново"
    override val skip = "Пропустить"
    override fun exerciseDuration(totalSeconds: Int): String {
        val m = totalSeconds / 60
        val s = totalSeconds % 60
        return when {
            m == 0 -> "$s с"
            s == 0 -> "$m мин"
            else -> "$m мин $s с"
        }
    }

    override val breathingTitle = "Дыхание в родах"
    override fun lockedPatternChip(title: String) = "$title · Plus"
    override val tapStartWhenReady = "Нажмите «Старт», когда будете готовы"
    override val unlockAllBreathing = "Открыть все виды дыхания"
    override val eyesClosedTitle = "Режим с закрытыми глазами"
    override val eyesClosedBody = "Тёмный экран. Следуйте вибрации и звукам."
    override val tapToStop = "Нажмите, чтобы остановить"
    override val startWave = "Начать волну (схватка началась)"

    override val waveTracker = "Счётчик схваток"
    override val shareLog = "Поделиться журналом схваток"
    override val startContraction = "Начало схватки"
    override val stopContraction = "Конец схватки"
    override val contractionWord = "схватка"
    override val breatheSlowlyTapStop = "Дышите медленно. Нажмите «Стоп», когда волна стихнет."
    override fun lastStartedAgo(clock: String) = "Последняя схватка началась $clock назад"
    override val tapStartWhenBegins = "Нажмите «Старт», когда начнётся схватка."
    override val avgDuration = "Средняя длительность"
    override val avgFrequency = "Средний интервал"
    override val breatheWithMe = "Дышать вместе"
    override val fullHistory = "Вся история"
    override val columnStart = "Начало"
    override val columnDuration = "Длительность"
    override val columnFrequency = "Интервал"
    override val deleteContraction = "Удалить эту схватку"
    override val deleteContractionTitle = "Удалить эту схватку?"
    override val deleteContractionBody = "Используйте, если нажали по ошибке."
    override fun patternMatched(rule: LaborPatternRule) =
        "Ваши схватки соответствуют правилу ${rule.name}. Возможно, пора позвонить акушерке или в роддом."
    override val patternMatchedFollowUp =
        "Следуйте указаниям вашего врача — вас могут попросить позвонить раньше или позже. " +
            "Звоните сразу, если отошли воды, началось кровотечение или ребёнок стал меньше шевелиться."
    override val patternBuildingTitle = "Схватки частые и регулярные"
    override fun patternBuildingProgress(minutes: Long, required: Int) =
        "Длится $minutes ${ruPlural(minutes, "минуту", "минуты", "минут")} из $required."
    override val historyTitle = "История схваток"
    override val exportAll = "Экспортировать всё"
    override val last24hTitle = "Показаны последние 24 часа"
    override val last24hBody = "Все записи сохраняются. В BirthEase Plus доступна полная история и экспорт для врача."
    override val noContractions = "Схватки пока не записаны."
    override fun sessionSummary(count: Int, avgDuration: String, avgFrequency: String) =
        "${contractions(count)} · в среднем $avgDuration каждые $avgFrequency"
    override val shareSession = "Поделиться этой записью"
    override fun sessionShareSubject(date: String) = "Журнал схваток $date"
    override fun sessionHeader(date: String) = "Запись от $date"
    override val historyShareSubject = "История схваток BirthEase"

    override val logSubject = "Журнал схваток"
    override val logTitle = "BirthEase — журнал схваток"
    override fun logCount(count: Int) = "Схваток: $count"
    override fun logAverageDuration(value: String) = "Средняя длительность: $value"
    override fun logAverageFrequency(value: String) = "Средний интервал: каждые $value"
    override val logColumns = "Начало | Длительность | Интервал | Сила"
    override val logEmpty = "Нет завершённых схваток."
    override fun duration(millis: Long): String {
        val total = (millis / 1000).coerceAtLeast(0)
        val m = total / 60
        val s = total % 60
        return if (m == 0L) "$s с" else "$m мин ${twoDigits(s)} с"
    }

    override val defaultPaywallHeadline = "Будьте готовы к каждой волне"
    override val alwaysFree = "Счётчик схваток, восходящее дыхание и базовые упражнения всегда бесплатны."
    override val plusFeatures = listOf(
        "Все упражнения на фитболе, встречное давление партнёра и программы по триместрам",
        "Волновое и нисходящее дыхание для каждого этапа родов",
        "Занятия с голосовым сопровождением и закрытыми глазами",
        "Неограниченная история схваток и экспорт для врача",
    )
    override val plansUnavailable = "Тарифы сейчас недоступны. Попробуйте позже."
    override val storeUnreachable = "Не удалось подключиться к магазину. Проверьте интернет и попробуйте снова."
    override val purchasesUnavailable = "Покупки недоступны в этой сборке."
    override val purchaseFailed = "Покупка не прошла, деньги не списаны. Попробуйте ещё раз."
    override val noPurchasesForAccount = "Покупки для этого аккаунта не найдены."
    override val startTrial = "Начать 7 дней бесплатно"
    override val buyOnce = "Купить навсегда"
    override val monthly = "Ежемесячно"
    override val yearly = "Ежегодно"
    override val lifetime = "Навсегда"
    override fun trialThenYearly(price: String) = "7 дней бесплатно, затем $price в год"
    override val oneTimePurchase = "Разовая покупка"
    override val renewsMonthly = "Продлевается ежемесячно до отмены. Отменить можно в любой момент в настройках аккаунта магазина."
    override val renewsYearlyAfterTrial =
        "7 дней бесплатно, затем ежегодная оплата до отмены. Чтобы не было списания, отмените подписку минимум за 24 часа до конца пробного периода."
    override val renewsYearly = "Продлевается ежегодно до отмены. Отменить можно в любой момент в настройках аккаунта магазина."
    override val lifetimeNote = "Один платёж. Без подписки."

    override val plusRestored = "BirthEase Plus восстановлен."
    override val noPurchasesFound = "Предыдущие покупки не найдены."
    override val display = "Оформление"
    override val themeSystem = "Как в телефоне"
    override val themeLight = "Светлая тема"
    override val themeLowLight = "Приглушённый режим для родов"
    override val guidance = "Подсказки"
    override val vibrationCues = "Вибрация"
    override val softChimes = "Мягкие звуки"
    override val voiceCoach = "Голосовой тренер"
    override val voiceCoachPlus = "Голосовой тренер · BirthEase Plus"
    override val subscription = "Подписка"
    override val plusActive = "BirthEase Plus активен."
    override val freePlan = "У вас бесплатный тариф."
    override val manageSubscription = "Управление подпиской"
    override val backupSync = "Резервная копия и синхронизация"
    override val syncIdle = "Ожидает синхронизации."
    override val syncing = "Синхронизация…"
    override fun backedUpAt(time: String) = "Сохранено в облаке в $time."
    override val syncDeferred = "Сохранено на телефоне. Копия будет создана, когда появится интернет."
    override val anonymousNote =
        "Ваши данные сохраняются конфиденциально для этой установки. Привяжите аккаунт Google или Apple, чтобы пользоваться ими на другом телефоне."
    override val syncNow = "Синхронизировать"
    override val safetyLegal = "Безопасность и правовая информация"

    override val reminderTitle = "Время для вашей программы"
    override val reminderBody = "Несколько спокойных минут движения и дыхания. Ваше тело скажет спасибо."
    override val reminderChannelName = "Напоминания о ежедневной программе"
    override val notificationsBlocked = "Уведомления BirthEase отключены. Их можно включить в настройках телефона."

    override val account = "Аккаунт"
    override val accountBenefit = "Войдите, чтобы сохранить историю при смене или сбросе телефона."
    override val continueWithGoogle = "Продолжить с Google"
    override val continueWithApple = "Продолжить с Apple"
    override fun signedInAs(emailOrName: String?) = if (emailOrName.isNullOrBlank()) "Вы вошли в аккаунт." else "Вы вошли как $emailOrName"
    override val accountLinked = "Аккаунт подключён. Теперь ваша история сохраняется в облаке."
    override val switchedAccount = "Вы вошли в существующий аккаунт. Данные с этого телефона добавлены в него."
    override val signInFailed = "Не удалось войти. Попробуйте ещё раз."
    override val signInUnavailable = "Вход пока не настроен в этой сборке."
    override val signOut = "Выйти"
    override val signOutNote = "Ваши данные останутся на этом телефоне."

    override fun category(category: ExerciseCategory) = when (category) {
        ExerciseCategory.PRENATAL_PREP -> "Подготовка к родам"
        ExerciseCategory.BIRTH_BALL -> "Упражнения на фитболе"
        ExerciseCategory.LABOR_POSITIONS -> "Позы для облегчения боли в родах"
        ExerciseCategory.PELVIC_FLOOR_RELAXATION -> "Расслабление тазового дна"
    }

    override fun categoryDescription(category: ExerciseCategory) = when (category) {
        ExerciseCategory.PRENATAL_PREP -> "Мягкие движения для таза, бёдер и спины во всех трёх триместрах."
        ExerciseCategory.BIRTH_BALL -> "Движения на фитболе сохраняют подвижность таза и снимают нагрузку со спины."
        ExerciseCategory.LABOR_POSITIONS -> "Позы и техники с партнёром, которые помогают справляться со схватками."
        ExerciseCategory.PELVIC_FLOOR_RELAXATION -> "Растяжение и расслабление тазового дна при подготовке к родам."
    }

    override fun equipment(equipment: Equipment) = when (equipment) {
        Equipment.YOGA_MAT -> "Коврик или мягкая поверхность"
        Equipment.BIRTH_BALL -> "Фитбол"
        Equipment.PILLOWS -> "Подушки"
        Equipment.YOGA_BLOCK -> "Блок для йоги или плотная подушка"
        Equipment.REBOZO_SCARF -> "Ребозо или длинный платок"
        Equipment.STURDY_SUPPORT -> "Стена, столешница или устойчивый стул"
        Equipment.BED_OR_COUCH -> "Кровать или диван"
    }

    override fun stage(stage: PregnancyStage) = when (stage) {
        PregnancyStage.FIRST_TRIMESTER -> "1-й триместр"
        PregnancyStage.SECOND_TRIMESTER -> "2-й триместр"
        PregnancyStage.THIRD_TRIMESTER -> "3-й триместр"
        PregnancyStage.EARLY_LABOR -> "Латентная фаза родов"
        PregnancyStage.ACTIVE_LABOR -> "Активная фаза родов"
        PregnancyStage.PUSHING_STAGE -> "Потуги"
    }

    override fun goal(goal: BirthGoal) = when (goal) {
        BirthGoal.PRENATAL_PELVIC_PREP -> "Подготовка таза к родам"
        BirthGoal.LOWER_BACK_RELIEF -> "Облегчение боли в пояснице"
        BirthGoal.ACTIVE_LABOR_BREATHING -> "Дыхание в активных родах"
    }

    override fun goalDescription(goal: BirthGoal) = when (goal) {
        BirthGoal.PRENATAL_PELVIC_PREP -> "Сохранить подвижность бёдер и таза и подготовить их к родам."
        BirthGoal.LOWER_BACK_RELIEF -> "Снять нагрузку со спины, которая растёт вместе с малышом."
        BirthGoal.ACTIVE_LABOR_BREATHING -> "Отработать спокойное дыхание и позы для схваток."
    }

    override fun trimester(trimester: Trimester) = when (trimester) {
        Trimester.FIRST -> "1-й триместр"
        Trimester.SECOND -> "2-й триместр"
        Trimester.THIRD -> "3-й триместр"
    }

    override fun intensity(intensity: ContractionIntensity) = when (intensity) {
        ContractionIntensity.MILD -> "Слабая"
        ContractionIntensity.MODERATE -> "Средняя"
        ContractionIntensity.STRONG -> "Сильная"
    }

    override val disclaimerTitle = "Прежде чем начать"
    override val disclaimerBody =
        "BirthEase предлагает общую информацию о движении, дыхании и комфорте во время беременности и родов. " +
            "Это не медицинская консультация, и она не заменяет наблюдение у акушера-гинеколога, акушерки или другого специалиста.\n\n" +
            "Посоветуйтесь с акушером-гинекологом или акушеркой, прежде чем начинать любые упражнения во время беременности, " +
            "особенно если у вас беременность высокого риска, проблемы с плацентой, повышенное давление, преждевременные роды " +
            "в анамнезе или другие осложнения.\n\n" +
            "Счётчик схваток — лишь вспомогательный инструмент. Всегда следуйте указаниям ваших врачей о том, когда звонить " +
            "или ехать в роддом."
    override val disclaimerAccept = "Понятно"
    override val emergencyNotice =
        "В экстренной ситуации сразу звоните в местную службу скорой помощи (в Израиле — 101, в России — 103 или 112)."
    override val warningSigns = listOf(
        "Кровянистые выделения из влагалища",
        "Подтекание или излитие жидкости из влагалища",
        "Регулярные болезненные схватки до 37 недель",
        "Головокружение или предобморочное состояние",
        "Боль в груди или одышка до начала упражнений",
        "Головная боль, которая не проходит",
        "Боль или отёк в икре",
        "Ребёнок шевелится меньше обычного",
    )
    override val dailyTips = listOf(
        "Усталость сейчас — это нормально. Мягкие движения, например «Кошка-корова», снимают скованность. Отдыхайте, когда нужно.",
        "Старайтесь выбирать позы стоя или лёжа на боку вместо долгого лежания на спине.",
        "Практикуйте восходящее дыхание несколько минут в день, чтобы в родах оно получалось само собой.",
        "Попробуйте сидеть на фитболе вместо стула: когда бёдра выше коленей, спине легче.",
        "Соберите сумку в роддом и покажите счётчик схваток партнёру по родам.",
        "Отработайте с партнёром любимые позы для родов, чтобы вы оба знали их наизусть.",
    )

    override val exercises: Map<String, ExerciseText> get() = RuContent.exercises
    override val breathing: Map<String, BreathingText> get() = RuContent.breathing
}
