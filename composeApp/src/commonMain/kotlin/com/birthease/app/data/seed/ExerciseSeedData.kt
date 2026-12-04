package com.birthease.app.data.seed

import com.birthease.app.domain.model.AccessTier.FREE
import com.birthease.app.domain.model.AccessTier.PREMIUM
import com.birthease.app.domain.model.Equipment
import com.birthease.app.domain.model.Exercise
import com.birthease.app.domain.model.ExerciseCategory
import com.birthease.app.domain.model.HapticCue
import com.birthease.app.domain.model.IntervalSegment
import com.birthease.app.domain.model.PregnancyStage
import com.birthease.app.domain.model.PregnancyStage.ACTIVE_LABOR
import com.birthease.app.domain.model.PregnancyStage.EARLY_LABOR
import com.birthease.app.domain.model.PregnancyStage.FIRST_TRIMESTER
import com.birthease.app.domain.model.PregnancyStage.PUSHING_STAGE
import com.birthease.app.domain.model.PregnancyStage.SECOND_TRIMESTER
import com.birthease.app.domain.model.PregnancyStage.THIRD_TRIMESTER

/**
 * Bundled exercise library so the app works fully offline on first launch.
 * Free/premium defaults can be overridden at runtime by the Remote Config key
 * `free_exercise_ids` (see [freeExerciseIds]).
 *
 * Content reflects widely used prenatal-movement guidance; it is educational, not medical advice,
 * and should be reviewed by a licensed clinician (OB-GYN, midwife or pelvic-floor physiotherapist)
 * before release.
 */
object ExerciseSeedData {

    private val TRIMESTERS = PregnancyStage.ALL_TRIMESTERS

    val catCow = Exercise(
        id = "cat-cow",
        title = "Cat-Cow",
        category = ExerciseCategory.PRENATAL_PREP,
        summary = "A slow, rhythmic spinal wave on hands and knees that eases back tension.",
        steps = listOf(
            "Come onto hands and knees with wrists under shoulders and knees under hips.",
            "Inhale: let your belly soften gently toward the floor and lift your gaze slightly (Cow). Keep the arch small.",
            "Exhale: press the floor away, round your back toward the ceiling and tuck your tailbone (Cat).",
            "Move with your breath, slowly, for each round.",
        ),
        whyItHelps = "Taking the weight of the baby off your spine relieves lower-back pressure, and the gentle pelvic rocking " +
            "is a position many people use between contractions in early labor.",
        precautions = listOf(
            "Keep the Cow arch gentle—avoid sagging deeply into the lower back, especially if you have abdominal separation.",
            "If your wrists ache (common with pregnancy-related carpal tunnel), make fists or come onto your forearms.",
            "Pad your knees with a folded blanket.",
        ),
        stages = TRIMESTERS + EARLY_LABOR,
        equipment = setOf(Equipment.YOGA_MAT),
        requiresPartner = false,
        intervals = listOf(
            IntervalSegment("Inhale – Cow", 4, "Breathe in, soften the belly, lift the gaze.", HapticCue.INHALE_RISE),
            IntervalSegment("Exhale – Cat", 5, "Breathe out, round the back, tuck the tailbone.", HapticCue.EXHALE_FALL),
        ),
        rounds = 8,
        defaultAccess = FREE,
        illustrationKey = "ill_cat_cow",
        voiceTrackKey = "vo_cat_cow",
    )

    val pelvicTilts = Exercise(
        id = "standing-pelvic-tilts",
        title = "Standing Pelvic Tilts",
        category = ExerciseCategory.PRENATAL_PREP,
        summary = "Small, controlled tilts of the pelvis against a wall to relieve back ache.",
        steps = listOf(
            "Stand with your back against a wall, feet hip-width apart and about a foot from the wall, knees soft.",
            "Exhale: gently flatten your lower back toward the wall by tilting your pelvis under.",
            "Hold the tilt while breathing normally.",
            "Inhale: release back to a neutral spine.",
        ),
        whyItHelps = "Strengthens the deep abdominal muscles that support your back and relieves the sway-back posture " +
            "that develops as your bump grows.",
        precautions = listOf(
            "This standing version replaces the lying-down version: after the first trimester, avoid lying flat on your back " +
                "for long periods, which can make you dizzy or lightheaded.",
            "Keep the movement small—it is a tilt, not a crunch.",
            "Stop if you feel pelvic or pubic bone pain.",
        ),
        stages = TRIMESTERS,
        equipment = setOf(Equipment.STURDY_SUPPORT),
        requiresPartner = false,
        intervals = listOf(
            IntervalSegment("Tilt and hold", 5, "Breathe out and tilt your pelvis, back toward the wall.", HapticCue.DOUBLE_PULSE),
            IntervalSegment("Release", 3, "Breathe in and return to neutral.", HapticCue.SOFT_TICK),
        ),
        rounds = 10,
        defaultAccess = FREE,
        illustrationKey = "ill_pelvic_tilts",
        voiceTrackKey = "vo_pelvic_tilts",
    )

    val deepSquat = Exercise(
        id = "supported-deep-squat",
        title = "Supported Deep Squat (Malasana)",
        category = ExerciseCategory.PRENATAL_PREP,
        summary = "A supported squat that opens the hips and lengthens the pelvic floor.",
        steps = listOf(
            "Stand with feet wider than hips, toes turned slightly out, holding a counter or chair for balance.",
            "Lower slowly toward a squat. Sit on a yoga block or firm cushion if your heels lift or your knees complain.",
            "Bring palms together at your chest and let your elbows rest gently inside your knees.",
            "Breathe slowly, letting your pelvic floor soften on each inhale. Use your support to rise slowly.",
        ),
        whyItHelps = "Squatting widens the pelvic outlet and teaches the pelvic floor to relax—useful practice for the pushing stage.",
        precautions = listOf(
            "Skip deep squats if you have pelvic girdle pain, a low-lying placenta, or have been told your baby is breech " +
                "after about 34 weeks—ask your provider first.",
            "Always use a support to lower and rise; your balance changes as your bump grows.",
            "Sit on a block rather than forcing depth.",
        ),
        stages = TRIMESTERS,
        equipment = setOf(Equipment.YOGA_BLOCK, Equipment.STURDY_SUPPORT),
        requiresPartner = false,
        intervals = listOf(
            IntervalSegment("Hold the squat", 30, "Sink gently and breathe into your pelvic floor.", HapticCue.TRANSITION),
            IntervalSegment("Rise and rest", 30, "Use your support to stand and rest.", HapticCue.SOFT_TICK),
        ),
        rounds = 3,
        defaultAccess = PREMIUM,
        illustrationKey = "ill_deep_squat",
        voiceTrackKey = "vo_deep_squat",
    )

    val butterfly = Exercise(
        id = "butterfly-stretch",
        title = "Butterfly Stretch",
        category = ExerciseCategory.PRENATAL_PREP,
        summary = "A seated stretch for the inner thighs and hips.",
        steps = listOf(
            "Sit on a cushion with your back against a wall for support.",
            "Bring the soles of your feet together and let your knees fall outward.",
            "Rest your hands on your ankles and sit tall.",
            "Breathe slowly and let gravity open the hips—do not press the knees down.",
        ),
        whyItHelps = "Gently lengthens the inner thigh muscles and improves hip opening, which helps you rest " +
            "comfortably in wide-knee positions during labor.",
        precautions = listOf(
            "Never push your knees toward the floor; pregnancy hormones make joints looser than usual.",
            "Place pillows under your knees if you have pubic bone pain, or skip this stretch.",
        ),
        stages = TRIMESTERS,
        equipment = setOf(Equipment.PILLOWS, Equipment.STURDY_SUPPORT),
        requiresPartner = false,
        intervals = listOf(
            IntervalSegment("Hold and breathe", 30, "Sit tall and let your hips soften.", HapticCue.TRANSITION),
            IntervalSegment("Rest", 15, "Bring your knees together and rest.", HapticCue.SOFT_TICK),
        ),
        rounds = 3,
        defaultAccess = PREMIUM,
        illustrationKey = "ill_butterfly",
        voiceTrackKey = "vo_butterfly",
    )

    val hipCircles = Exercise(
        id = "standing-hip-circles",
        title = "Standing Hip Circles",
        category = ExerciseCategory.PRENATAL_PREP,
        summary = "Slow circles of the hips to keep the pelvis mobile.",
        steps = listOf(
            "Stand with feet wider than hips, knees soft, hands on hips or on a counter.",
            "Draw slow, wide circles with your hips in one direction.",
            "Keep your shoulders relaxed and your breath easy.",
            "Switch direction halfway through.",
        ),
        whyItHelps = "Mobilizes the joints of the pelvis and lower back, and the swaying motion is soothing in early labor.",
        precautions = listOf(
            "Hold onto something stable if you feel unsteady.",
            "Keep circles comfortable rather than large if you have pelvic girdle pain.",
        ),
        stages = TRIMESTERS + EARLY_LABOR,
        equipment = setOf(Equipment.STURDY_SUPPORT),
        requiresPartner = false,
        intervals = listOf(
            IntervalSegment("Circle clockwise", 30, "Slow, wide circles.", HapticCue.TRANSITION),
            IntervalSegment("Circle counter-clockwise", 30, "Change direction.", HapticCue.TRANSITION),
        ),
        rounds = 3,
        defaultAccess = PREMIUM,
        illustrationKey = "ill_hip_circles",
        voiceTrackKey = "vo_hip_circles",
    )

    val ballFigureEight = Exercise(
        id = "ball-figure-8-hip-rolls",
        title = "Figure-8 Hip Rolls",
        category = ExerciseCategory.BIRTH_BALL,
        summary = "Seated on a birth ball, trace a flowing figure-8 with your hips.",
        steps = listOf(
            "Sit on the ball with feet flat, wider than hips. Your hips should sit slightly higher than your knees.",
            "Trace a figure-8 with your hips: forward and right, back, forward and left, back.",
            "Keep the movement fluid and let your breath slow down.",
        ),
        whyItHelps = "Upright, rocking movement keeps the pelvis mobile, can encourage the baby to settle into a good position, " +
            "and gives you a rhythm to focus on during contractions.",
        precautions = listOf(
            "Choose a ball sized so your hips are slightly above your knees, inflated firmly, on a non-slip surface.",
            "Have a wall, bed or partner within reach for balance.",
        ),
        stages = TRIMESTERS + PregnancyStage.LABOR,
        equipment = setOf(Equipment.BIRTH_BALL),
        requiresPartner = false,
        intervals = listOf(
            IntervalSegment("Figure-8", 45, "Slow, flowing figure-8s.", HapticCue.TRANSITION),
            IntervalSegment("Rest", 15, "Sit still and breathe.", HapticCue.SOFT_TICK),
        ),
        rounds = 4,
        defaultAccess = PREMIUM,
        illustrationKey = "ill_ball_figure_8",
        voiceTrackKey = "vo_ball_figure_8",
    )

    val ballForwardLean = Exercise(
        id = "ball-supported-forward-lean",
        title = "Supported Forward Lean",
        category = ExerciseCategory.BIRTH_BALL,
        summary = "Kneel and drape your upper body over a birth ball to rest through contractions.",
        steps = listOf(
            "Place the ball on a bed, couch or the floor in front of you and kneel on a cushion.",
            "Lean forward and wrap your arms around the ball, resting your head on your arms.",
            "Let your belly hang freely and your back lengthen.",
            "Rock gently side to side between contractions.",
        ),
        whyItHelps = "Leaning forward takes the baby's weight off your back—especially helpful for back labor—and " +
            "leaves your lower back free for partner massage or counter-pressure.",
        precautions = listOf(
            "Wedge the ball against furniture so it cannot roll away.",
            "Change position every 20–30 minutes to keep circulation in your legs.",
        ),
        stages = setOf(THIRD_TRIMESTER) + PregnancyStage.LABOR,
        equipment = setOf(Equipment.BIRTH_BALL, Equipment.PILLOWS),
        requiresPartner = false,
        intervals = listOf(
            IntervalSegment("Rest in the lean", 60, "Let the ball hold you. Long, slow exhales.", HapticCue.EXHALE_FALL),
            IntervalSegment("Gentle sway", 30, "Rock side to side.", HapticCue.TRANSITION),
        ),
        rounds = 3,
        defaultAccess = PREMIUM,
        illustrationKey = "ill_ball_forward_lean",
        voiceTrackKey = "vo_ball_forward_lean",
    )

    val ballBouncing = Exercise(
        id = "ball-gentle-bouncing",
        title = "Gentle Bouncing",
        category = ExerciseCategory.BIRTH_BALL,
        summary = "Small, soft bounces on the birth ball to relax the pelvis.",
        steps = listOf(
            "Sit tall on the ball with feet flat and wide.",
            "Make small, soft bounces—your feet stay on the floor the whole time.",
            "Keep your jaw and shoulders loose.",
        ),
        whyItHelps = "Gentle rhythmic movement relaxes the pelvic muscles and is a comfortable way to stay upright and active.",
        precautions = listOf(
            "Keep bounces small and controlled; feet never leave the floor.",
            "Stop if you feel dizzy, and keep a support within reach.",
        ),
        stages = setOf(SECOND_TRIMESTER, THIRD_TRIMESTER, EARLY_LABOR),
        equipment = setOf(Equipment.BIRTH_BALL),
        requiresPartner = false,
        intervals = listOf(
            IntervalSegment("Soft bounce", 45, "Small, easy bounces.", HapticCue.SOFT_TICK),
            IntervalSegment("Rest", 15, "Sit still and breathe.", HapticCue.SOFT_TICK),
        ),
        rounds = 4,
        defaultAccess = PREMIUM,
        illustrationKey = "ill_ball_bouncing",
        voiceTrackKey = "vo_ball_bouncing",
    )

    val handsAndKnees = Exercise(
        id = "hands-and-knees-open-knee-chest",
        title = "Hands & Knees / Open Knee-Chest",
        category = ExerciseCategory.LABOR_POSITIONS,
        summary = "Rest on hands and knees—or lower your chest for open knee-chest—to ease back pain in labor.",
        steps = listOf(
            "Come onto hands and knees on a padded surface, knees wide.",
            "During a contraction, rock gently or stay still and breathe out slowly.",
            "For open knee-chest: walk your knees back so your hips are higher than your chest, and rest your chest and arms on a pillow.",
            "Come up slowly between contractions.",
        ),
        whyItHelps = "Takes pressure off the back and can give the baby room to rotate—often used for back labor when " +
            "the baby is facing forward (posterior).",
        precautions = listOf(
            "Ask your provider before using open knee-chest during labor.",
            "Rise slowly—lightheadedness is possible when coming up.",
            "Pad knees well and switch positions if your wrists tire.",
        ),
        stages = setOf(THIRD_TRIMESTER) + PregnancyStage.LABOR,
        equipment = setOf(Equipment.YOGA_MAT, Equipment.PILLOWS),
        requiresPartner = false,
        intervals = listOf(
            IntervalSegment("Breathe through it", 60, "Stay low and breathe out long and slow.", HapticCue.EXHALE_FALL),
            IntervalSegment("Sway and recover", 30, "Rock gently and rest.", HapticCue.TRANSITION),
        ),
        rounds = 3,
        defaultAccess = FREE,
        illustrationKey = "ill_hands_knees",
        voiceTrackKey = "vo_hands_knees",
    )

    val sideLyingRelease = Exercise(
        id = "side-lying-release",
        title = "Side-Lying Release",
        category = ExerciseCategory.LABOR_POSITIONS,
        summary = "A supported side-lying position that lets the pelvic muscles lengthen and release.",
        steps = listOf(
            "Lie on your side at the very edge of a firm bed, hips and shoulders stacked, a pillow under your head.",
            "Your partner stands in front of you and steadies your hip with one hand.",
            "Slowly let your top leg drop forward and down off the edge of the bed until it hangs freely.",
            "Stay and breathe, then return slowly and repeat on the other side.",
        ),
        whyItHelps = "Releases tension in the pelvic floor and the muscles around the pelvis, which can help a labor " +
            "that feels stalled and gives you a restful position between contractions.",
        precautions = listOf(
            "Have a partner support your hip the whole time so you do not roll off the bed.",
            "Ask your provider first if you have any pregnancy complication.",
            "Stop if you feel pain in your hip or pubic bone.",
        ),
        stages = setOf(THIRD_TRIMESTER) + PregnancyStage.LABOR,
        equipment = setOf(Equipment.BED_OR_COUCH, Equipment.PILLOWS),
        requiresPartner = true,
        intervals = listOf(
            IntervalSegment("Release – first side", 120, "Let your top leg hang. Breathe and soften.", HapticCue.EXHALE_FALL),
            IntervalSegment("Slowly roll over", 30, "Come back to center and turn to the other side.", HapticCue.TRANSITION),
            IntervalSegment("Release – second side", 120, "Let your top leg hang. Breathe and soften.", HapticCue.EXHALE_FALL),
        ),
        rounds = 1,
        defaultAccess = PREMIUM,
        illustrationKey = "ill_side_lying_release",
        voiceTrackKey = "vo_side_lying_release",
    )

    val counterPressure = Exercise(
        id = "partner-counter-pressure-rebozo",
        title = "Partner Counter-Pressure & Rebozo",
        category = ExerciseCategory.LABOR_POSITIONS,
        summary = "Your partner applies firm, steady pressure to your sacrum or uses a rebozo scarf to lift and soothe.",
        steps = listOf(
            "Lean forward on a counter, bed or ball.",
            "Counter-pressure: your partner places the heel of one hand on your sacrum (the flat bone above the tailbone) and presses firmly and steadily through each contraction.",
            "Double hip squeeze (alternative): your partner places hands on the fleshy part of each buttock and presses inward and up.",
            "Rebozo lift: between contractions, your partner wraps a long scarf under your belly and gently lifts to take the weight.",
        ),
        whyItHelps = "Firm counter-pressure offsets the deep, aching pressure of back labor, and the rebozo lift relieves " +
            "the weight of the bump on your back and ligaments.",
        precautions = listOf(
            "You guide the pressure—tell your partner \"harder,\" \"softer\" or \"stop.\"",
            "Pressure goes on the sacrum, never directly on the spine or over the kidneys.",
            "Rebozo techniques are best learned from a doula or midwife; skip them with bleeding or placental concerns.",
        ),
        stages = setOf(THIRD_TRIMESTER) + PregnancyStage.LABOR,
        equipment = setOf(Equipment.REBOZO_SCARF, Equipment.STURDY_SUPPORT),
        requiresPartner = true,
        intervals = listOf(
            IntervalSegment("Press through the wave", 60, "Partner: steady, firm pressure until the contraction fades.", HapticCue.DOUBLE_PULSE),
            IntervalSegment("Release and rest", 60, "Partner: ease off. Rest together.", HapticCue.SOFT_TICK),
        ),
        rounds = 3,
        defaultAccess = PREMIUM,
        illustrationKey = "ill_counter_pressure",
        voiceTrackKey = "vo_counter_pressure",
    )

    val standingSway = Exercise(
        id = "standing-sway",
        title = "Standing Sway (Slow Dance)",
        category = ExerciseCategory.LABOR_POSITIONS,
        summary = "Lean on your partner or a counter and sway slowly through contractions.",
        steps = listOf(
            "Stand facing your partner and rest your arms on their shoulders—or lean on a counter.",
            "Let your knees soften and your head rest.",
            "Sway slowly side to side, as if slow dancing.",
            "Your partner can massage your lower back while you sway.",
        ),
        whyItHelps = "Staying upright lets gravity help the baby descend, and rhythmic swaying is calming and easy " +
            "to keep up for long stretches of labor.",
        precautions = listOf(
            "Rest whenever you feel tired—alternate with sitting or side-lying.",
            "Wear non-slip socks or shoes on hospital floors.",
        ),
        stages = setOf(THIRD_TRIMESTER) + PregnancyStage.LABOR,
        equipment = setOf(Equipment.STURDY_SUPPORT),
        requiresPartner = false,
        intervals = listOf(
            IntervalSegment("Sway", 60, "Slow sway, soft knees, long breath out.", HapticCue.TRANSITION),
            IntervalSegment("Rest", 30, "Be still and rest.", HapticCue.SOFT_TICK),
        ),
        rounds = 3,
        defaultAccess = PREMIUM,
        illustrationKey = "ill_standing_sway",
        voiceTrackKey = "vo_standing_sway",
    )

    val reverseKegels = Exercise(
        id = "reverse-kegels-down-training",
        title = "Reverse Kegels & Down-Training",
        category = ExerciseCategory.PELVIC_FLOOR_RELAXATION,
        summary = "Learn to relax and lengthen the pelvic floor—the opposite of a Kegel.",
        steps = listOf(
            "Sit on a ball or cushion, or lie on your side with pillows.",
            "Inhale slowly into your belly and feel your pelvic floor gently drop and widen, like a flower opening.",
            "Exhale softly and let it stay relaxed—do not squeeze.",
            "Keep your jaw loose; a relaxed jaw helps a relaxed pelvic floor.",
        ),
        whyItHelps = "During birth the pelvic floor needs to lengthen, not tighten. Practicing the release ahead of time " +
            "can help you work with your body during the pushing stage.",
        precautions = listOf(
            "Do not strain or bear down forcefully—this is a gentle release.",
            "If you have pelvic pain, leaking or a feeling of heaviness, see a pelvic-floor physiotherapist.",
        ),
        stages = TRIMESTERS + PUSHING_STAGE,
        equipment = setOf(Equipment.BIRTH_BALL, Equipment.PILLOWS),
        requiresPartner = false,
        intervals = listOf(
            IntervalSegment("Inhale – release", 5, "Breathe in and let the pelvic floor drop and widen.", HapticCue.INHALE_RISE),
            IntervalSegment("Exhale – stay soft", 5, "Breathe out and keep everything relaxed.", HapticCue.EXHALE_FALL),
        ),
        rounds = 10,
        defaultAccess = PREMIUM,
        illustrationKey = "ill_reverse_kegels",
        voiceTrackKey = "vo_reverse_kegels",
    )

    val all: List<Exercise> = listOf(
        catCow, pelvicTilts, deepSquat, butterfly, hipCircles,
        ballFigureEight, ballForwardLean, ballBouncing,
        handsAndKnees, sideLyingRelease, counterPressure, standingSway,
        reverseKegels,
    )

    /** Default free set; Remote Config `free_exercise_ids` replaces it when fetched. */
    val freeExerciseIds: Set<String> = all.filter { it.defaultAccess == FREE }.mapTo(linkedSetOf()) { it.id }

    /** The 10-minute "Today" routine card on the Home dashboard, chosen by trimester. */
    fun dailyRoutineFor(stage: PregnancyStage): List<Exercise> = when (stage) {
        FIRST_TRIMESTER -> listOf(catCow, pelvicTilts, hipCircles, butterfly)
        SECOND_TRIMESTER -> listOf(catCow, pelvicTilts, ballFigureEight, reverseKegels)
        THIRD_TRIMESTER -> listOf(catCow, ballFigureEight, deepSquat, reverseKegels)
        EARLY_LABOR, ACTIVE_LABOR -> listOf(standingSway, ballForwardLean, handsAndKnees)
        PUSHING_STAGE -> listOf(reverseKegels)
    }

    fun byId(id: String): Exercise? = all.firstOrNull { it.id == id }

    fun byCategory(category: ExerciseCategory): List<Exercise> = all.filter { it.category == category }
}
