package com.birthease.app.data.seed

/** Medical disclaimer and safety copy shown during onboarding and on every exercise screen. */
object SafetyContent {

    const val DISCLAIMER_TITLE: String = "Before you begin"

    const val DISCLAIMER_BODY: String =
        "BirthEase offers general education about movement, breathing and comfort during pregnancy and labor. " +
            "It is not medical advice and does not replace care from your OB-GYN, midwife or other healthcare provider.\n\n" +
            "Consult your OB-GYN or midwife before starting any prenatal exercise, especially if you have a high-risk " +
            "pregnancy, a placenta condition, high blood pressure, a history of preterm labor, or any other complication.\n\n" +
            "The contraction timer is a tracking aid. Always follow your care team's instructions about when to call or " +
            "go to the hospital."

    const val DISCLAIMER_ACCEPT: String = "I understand"

    const val EMERGENCY_NOTICE: String = "In an emergency, call your local emergency number right away."

    /** Stop exercising and contact your provider if any of these happen. */
    val warningSigns: List<String> = listOf(
        "Vaginal bleeding",
        "Fluid leaking or gushing from the vagina",
        "Regular, painful contractions before 37 weeks",
        "Dizziness or feeling faint",
        "Chest pain or shortness of breath before exercise",
        "Headache that will not go away",
        "Calf pain or swelling",
        "Your baby moving less than usual",
    )

    /** Daily tips for the Home dashboard, by gestational week range. */
    val dailyTips: List<Pair<IntRange, String>> = listOf(
        0..13 to "Fatigue is normal now. Gentle movement like Cat-Cow can ease stiffness—rest whenever you need to.",
        14..20 to "Start using standing or side-lying positions instead of lying flat on your back for long periods.",
        21..27 to "Practice Up-Breathing for a few minutes a day so it feels automatic when labor starts.",
        28..33 to "Try a birth ball as your chair—sitting with hips above knees can ease back pressure.",
        34..36 to "Pack your hospital bag and share the contraction timer with your birth partner.",
        37..45 to "Practice your favorite labor positions with your partner so you both know them by heart.",
    )

    fun tipForWeek(week: Int): String = dailyTips[tipIndexForWeek(week)].second

    /** Index into [dailyTips] (and the translated `Strings.dailyTips`) for a gestational week. */
    fun tipIndexForWeek(week: Int): Int = dailyTips.indexOfFirst { week in it.first }.takeIf { it >= 0 } ?: 0
}
