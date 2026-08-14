package com.mizwala.core.model

/** Whether a named period belongs to the daylight half or the night half of the cycle. */
enum class Half { DAY, NIGHT }

/**
 * How the boundary that *opens* a period is determined.
 *
 * The whole point of this app is that the twenty-four parts are not equal: each one is
 * pinned to where the Sun actually is. Periods marked [Anchor.SOLAR_EVENT] start at a real
 * astronomical instant, and the periods between two anchors share the interval evenly.
 */
enum class Anchor { SOLAR_EVENT, INTERPOLATED }

/**
 * The twenty-four named periods of the classical Arabic day, in order, starting at sunrise.
 *
 * [ruleAr] reproduces the governing rule for each name: where the Sun is, or what the
 * shadow does. [Anchor.SOLAR_EVENT] periods are the ones the calculator computes directly
 * from the Sun's position; the rest are spread evenly between their neighbouring anchors,
 * which is why their length still changes with the season.
 */
enum class SundialPeriod(
    val index: Int,
    val half: Half,
    val nameAr: String,
    val nameEn: String,
    val ruleAr: String,
    val anchor: Anchor,
) {
    // ---------------------------------------------------------------- daylight: sunrise -> sunset
    SHUROOQ(
        0, Half.DAY, "الشروق", "Sunrise",
        "ظهور أول جزء من قرص الشمس فوق الأفق الشرقي.",
        Anchor.SOLAR_EVENT,
    ),
    BUKOOR(
        1, Half.DAY, "البكور", "Early morning",
        "حين يكتمل خروج قرص الشمس وترتفع قدر «رمح» (نحو ربع ساعة بعد الشروق).",
        Anchor.SOLAR_EVENT,
    ),
    GHADWAH(
        2, Half.DAY, "الغدوة", "Forenoon",
        "عندما تبدأ الشمس بالارتفاع الواضح وتنتشر أشعتها في الأرض.",
        Anchor.INTERPOLATED,
    ),
    DUHA(
        3, Half.DAY, "الضحى", "Mid-morning",
        "عندما تعلو الشمس في السماء ويشتد ضوؤها، ويكون الظل قد بدأ يقصر.",
        Anchor.INTERPOLATED,
    ),
    HAJIRAH(
        4, Half.DAY, "الهاجرة", "Height of heat",
        "أشد أوقات النهار حرًّا، وهي قبيل الزوال.",
        Anchor.INTERPOLATED,
    ),
    DHAHEERAH(
        5, Half.DAY, "الظهيرة", "Solar noon",
        "القاعدة الذهبية: الشمس في كبد السماء، والظل في أقصر حالاته.",
        Anchor.SOLAR_EVENT,
    ),
    RAWAH(
        6, Half.DAY, "الرواح", "Early afternoon",
        "ميل الشمس عن وسط السماء نحو الغرب (بداية نزولها).",
        Anchor.INTERPOLATED,
    ),
    ASR(
        7, Half.DAY, "العصر", "Mid-afternoon",
        "عندما يصبح طول ظل كل شيء مثله (زيادة على ظل الزوال).",
        Anchor.SOLAR_EVENT,
    ),
    QASR(
        8, Half.DAY, "القصر", "Late afternoon",
        "استمرار نزول الشمس وميلانها نحو الاصفرار.",
        Anchor.INTERPOLATED,
    ),
    ASEEL(
        9, Half.DAY, "الأصيل", "Golden hour",
        "الوقت الذي تصفرّ فيه الشمس وتضعف حرارتها.",
        Anchor.INTERPOLATED,
    ),
    ISHIY(
        10, Half.DAY, "العشي", "Dusk approach",
        "ميل قرص الشمس نحو الاختفاء، وبدء تغيّر لون الأفق.",
        Anchor.INTERPOLATED,
    ),
    GHUROOB(
        11, Half.DAY, "الغروب", "Sunset",
        "اختفاء كامل قرص الشمس تحت الأفق الغربي.",
        Anchor.INTERPOLATED,
    ),

    // ------------------------------------------------------------ night: sunset -> next sunrise
    SHAFAQ(
        12, Half.NIGHT, "الشفق", "Red afterglow",
        "الحمرة التي تظهر في الأفق الغربي بعد غروب الشمس مباشرة.",
        Anchor.SOLAR_EVENT,
    ),
    GHASAQ(
        13, Half.NIGHT, "الغسق", "Deepening dusk",
        "غياب الشفق الأحمر وبدء تراكم الظلمة.",
        Anchor.SOLAR_EVENT,
    ),
    ATAMAH(
        14, Half.NIGHT, "العتمة", "Full darkness",
        "اشتداد الظلمة تمامًا وغياب أي أثر لضوء الشمس من جهة الغرب.",
        Anchor.SOLAR_EVENT,
    ),
    SUDFAH(
        15, Half.NIGHT, "السدفة", "Thick night",
        "اختلاط الضوء بالظلمة، أو بداية سواد الليل الكثيف.",
        Anchor.INTERPOLATED,
    ),
    FAHMAH(
        16, Half.NIGHT, "الفحمة", "Darkest hour",
        "أشد أوقات الليل سوادًا وظلمة (قبيل منتصف الليل).",
        Anchor.INTERPOLATED,
    ),
    ZILLAH(
        17, Half.NIGHT, "الزلة", "True midnight",
        "لحظة انتصاف الليل تمامًا، وتبدأ بعدها الأرض بالدوران نحو الفجر.",
        Anchor.SOLAR_EVENT,
    ),
    ZULFAH(
        18, Half.NIGHT, "الزلفة", "After midnight",
        "الساعات الأولى من النصف الثاني من الليل.",
        Anchor.INTERPOLATED,
    ),
    BUHRAH(
        19, Half.NIGHT, "البهرة", "Pre-dawn stillness",
        "الوقت الذي يبهره الفجر ببدء الاقتراب (هدوء ما قبل الفجر).",
        Anchor.INTERPOLATED,
    ),
    SAHAR(
        20, Half.NIGHT, "السحر", "Last third",
        "قُبيل الفجر، حيث يبرد الهواء ويخفّ سواد الليل قليلًا.",
        Anchor.INTERPOLATED,
    ),
    FAJR(
        21, Half.NIGHT, "الفجر", "True dawn",
        "الضابط: ظهور خيط أبيض مستعرض في جهة الشرق (الفجر الصادق).",
        Anchor.SOLAR_EVENT,
    ),
    SUBH(
        22, Half.NIGHT, "الصبح", "Dawn light",
        "انتشار ضوء الفجر في الطرقات والبيوت قبل ظهور الشمس.",
        Anchor.SOLAR_EVENT,
    ),
    SABAH(
        23, Half.NIGHT, "الصباح", "Full daylight",
        "وضوح الرؤية تمامًا والاستعداد للحظة الشروق.",
        Anchor.SOLAR_EVENT,
    ),
    ;

    /** 1-based position inside its own half, i.e. "the 3rd hour of the day". */
    val ordinalInHalf: Int get() = if (half == Half.DAY) index + 1 else index - 11

    val isDay: Boolean get() = half == Half.DAY

    companion object {
        val DAY_PERIODS: List<SundialPeriod> = entries.filter { it.half == Half.DAY }
        val NIGHT_PERIODS: List<SundialPeriod> = entries.filter { it.half == Half.NIGHT }

        fun ofIndex(index: Int): SundialPeriod = entries[index.mod(entries.size)]

        /** @param ordinal 1..12 */
        fun dayHour(ordinal: Int): SundialPeriod = DAY_PERIODS[(ordinal - 1).coerceIn(0, 11)]

        /** @param ordinal 1..12 */
        fun nightHour(ordinal: Int): SundialPeriod = NIGHT_PERIODS[(ordinal - 1).coerceIn(0, 11)]
    }
}
