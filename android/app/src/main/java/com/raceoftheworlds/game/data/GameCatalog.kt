package com.raceoftheworlds.game.data

enum class AppLang(val code: String, val label: String, val isRtl: Boolean) {
    AR("ar", "العربية", true),
    EN("en", "English", false),
    FR("fr", "Français", false),
    ES("es", "Español", false)
}

data class CityStage(val stageId: Int, val landmarkEn: String, val landmarkAr: String)
data class CityDef(
    val id: Int,
    val countryEn: String,
    val countryAr: String,
    val countryFlag: String,
    val nameEn: String,
    val nameAr: String,
    val currencyCode: String,
    val currencySymbol: String,
    val stages: List<CityStage>
)

data class BirdDef(
    val id: Int,
    val nameEn: String,
    val nameAr: String,
    val price: Int,
    val speedStat: Int,
    val agilityStat: Int,
    val unlockHintAr: String,
    val unlockCityId: Int?,
    val unlockStageId: Int?,
    val unlockDifficulty: Int?
)

data class CosmeticDef(val id: Int, val nameEn: String, val nameAr: String, val price: Int)

data class AchievementDef(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val tier: String,
    val rewardCoins: Int
)

object GameCatalog {
    // Organized strictly by Country -> City -> Combined Real-Life Landmark Zones!
    val cities: List<CityDef> = listOf(
        // 🇪🇬 Egypt
        CityDef(2, "Egypt", "مصر", "🇪🇬", "Giza", "الجيزة", "EGP", "ج.م", listOf(
            CityStage(0, "Giza Plateau (Pyramids + Sphinx + GEM)", "هضبة الجيزة (الأهرامات + أبو الهول + المتحف المصري الكبير)")
        )),
        CityDef(3, "Egypt", "مصر", "🇪🇬", "Cairo", "القاهرة", "EGP", "ج.م", listOf(
            CityStage(0, "Downtown (Cairo Tower + Tahrir)", "وسط البلد (برج القاهرة + التحرير)"),
            CityStage(1, "Saladin Citadel", "قلعة صلاح الدين")
        )),
        CityDef(4, "Egypt", "مصر", "🇪🇬", "Alexandria", "الإسكندرية", "EGP", "ج.م", listOf(
            CityStage(0, "Corniche (Qaitbay + Bibliotheca)", "الكورنيش (قلعة قايتباي + المكتبة)"),
            CityStage(1, "Stanley Bridge", "كوبري ستانلي")
        )),
        // 🇫🇷 France
        CityDef(10, "France", "فرنسا", "🇫🇷", "Paris", "باريس", "EUR", "€", listOf(
            CityStage(0, "Eiffel Tower & Champ de Mars", "برج إيفل")
        )),
        // 🇪🇸 Spain
        CityDef(0, "Spain", "إسبانيا", "🇪🇸", "Barcelona", "برشلونة", "EUR", "€", listOf(
            CityStage(0, "Sagrada Família", "ساغرادا فاميليا"),
            CityStage(1, "Park Güell", "حديقة غويل")
        )),
        CityDef(1, "Spain", "إسبانيا", "🇪🇸", "Madrid", "مدريد", "EUR", "€", listOf(
            CityStage(0, "Royal Palace & Plaza Mayor", "القصر الملكي وبلازا مايور"),
            CityStage(1, "Retiro Park", "حديقة الريتيرو")
        )),
        // 🇮🇹 Italy
        CityDef(6, "Italy", "إيطاليا", "🇮🇹", "Rome", "روما", "EUR", "€", listOf(
            CityStage(0, "Colosseum & Roman Forum", "الكولوسيوم والمنتدى الروماني"),
            CityStage(1, "Vatican & Pantheon", "الفاتيكان والبانثيون")
        )),
        // 🇺🇸 United States
        CityDef(5, "USA", "أمريكا", "🇺🇸", "Los Angeles", "لوس أنجلوس", "USD", "$", listOf(
            CityStage(0, "Hollywood & Griffith Observatory", "هوليوود ومرصد غريفيث"),
            CityStage(1, "Santa Monica Pier", "رصيف سانتا مونيكا")
        )),
        CityDef(9, "USA", "أمريكا", "🇺🇸", "San Francisco", "سان فرانسيسكو", "USD", "$", listOf(
            CityStage(0, "Golden Gate Bridge", "جسر البوابة الذهبية"),
            CityStage(1, "Alcatraz & Waterfront", "جزيرة الكاتراز")
        )),
        // 🇯🇵 Japan
        CityDef(7, "Japan", "اليابان", "🇯🇵", "Tokyo", "طوكيو", "JPY", "¥", listOf(
            CityStage(0, "Tokyo Tower & Shibuya", "برج طوكيو وشيبويا"),
            CityStage(1, "Senso-ji Temple", "معبد سينسوجي")
        )),
        // 🇰🇷 South Korea
        CityDef(8, "South Korea", "كوريا الجنوبية", "🇰🇷", "Seoul", "سيول", "KRW", "₩", listOf(
            CityStage(0, "N Seoul Tower & Palace", "برج إن سيول وقصر غيونغبوكغونغ"),
            CityStage(1, "Lotte World Tower", "برج لوت وورلد")
        ))
    )

    val birds: List<BirdDef> = listOf(
        BirdDef(0, "Peregrine Falcon", "صقر شاهين", 0, 92, 88, "مفتوح افتراضياً", null, null, null),
        BirdDef(1, "Golden Eagle", "عقاب ذهبي", 50, 95, 76, "اهزم القاهرة (القلعة) على الصعب", 3, 1, 2),
        BirdDef(2, "Eurasian Sparrowhawk", "باشق أوراسي", 40, 84, 96, "اهزم برشلونة على المتوسط", 0, 0, 1),
        BirdDef(3, "Common Kestrel", "عوسق شائع", 42, 82, 92, "اهزم هضبة الجيزة على السهل", 2, 0, 0),
        BirdDef(4, "Bald Eagle", "نسر أبيض الرأس", 60, 94, 80, "اهزم سان فرانسيسكو على الصعب", 9, 0, 2),
        BirdDef(5, "Snowy Owl", "بومة بيضاء", 55, 86, 90, "اهزم طوكيو على الأسطوري", 7, 0, 3)
    )

    val hats: List<CosmeticDef> = listOf(
        CosmeticDef(0, "None", "بدون", 0),
        CosmeticDef(1, "Pilot Cap", "كاب الطيار", 6),
        CosmeticDef(2, "Desert Keffiyeh", "غترة الصحراء", 8),
        CosmeticDef(3, "Top Hat", "قبعة كلاسيكية", 12),
        CosmeticDef(4, "Racing Cap", "كاب السباق", 5),
        CosmeticDef(5, "Royal Crown", "التاج الملكي", 20),
        CosmeticDef(6, "Cowboy Hat", "قبعة كاوبوي", 10),
        CosmeticDef(7, "Emerald Beanie", "قبعة صوف", 7),
        CosmeticDef(8, "Viking Helm", "خوذة الفايكنج", 18),
        CosmeticDef(9, "Straw Sun Hat", "قبعة شمس", 5),
        CosmeticDef(10, "Aviator Helm", "خوذة ملاحة", 14)
    )

    val scarfs: List<CosmeticDef> = listOf(
        CosmeticDef(0, "None", "بدون", 0),
        CosmeticDef(1, "Crimson Wind", "وشاح قرمزي", 6),
        CosmeticDef(2, "Royal Gold", "وشاح ذهبي", 15),
        CosmeticDef(3, "Sky Blue", "وشاح سماوي", 8),
        CosmeticDef(4, "Emerald Trail", "وشاح زمردي", 10),
        CosmeticDef(5, "Midnight Silk", "وشاح ليل حريري", 12)
    )

    val glasses: List<CosmeticDef> = listOf(
        CosmeticDef(0, "None", "بدون", 0),
        CosmeticDef(1, "Aviator Black", "نظارة طيار", 6),
        CosmeticDef(2, "Cyber Visor", "قناع سايبر", 16),
        CosmeticDef(3, "Round Gold", "نظارة دائرية ذهبية", 12),
        CosmeticDef(4, "Sport Wrap", "نظارة رياضية", 8),
        CosmeticDef(5, "Racing Goggles", "نظارات سباق", 10),
        CosmeticDef(6, "Retro Square", "نظارة ريترو", 7),
        CosmeticDef(7, "Neon Rim", "إطار نيون", 14),
        CosmeticDef(8, "Polarized Slate", "نظارة مستقطبة", 9),
        CosmeticDef(9, "Desert Dust", "نظارة صحراء", 5),
        CosmeticDef(10, "Starlight Tint", "عدسات النجوم", 15)
    )

    val achievements: List<AchievementDef> = listOf(
        AchievementDef("first_win", "أول انتصار", "First Victory", "Bronze", 5),
        AchievementDef("speed_demon", "أسرع من الريح", "Faster Than Wind", "Silver", 8),
        AchievementDef("ten_races", "طيار متمرس", "Veteran Flyer", "Silver", 10),
        AchievementDef("world_traveler", "مسافر حول العالم", "World Traveler", "Gold", 15),
        AchievementDef("bird_collector", "جامع الطيور", "Bird Collector", "Legend", 20),
        AchievementDef("fashion_icon", "أيقونة الأناقة", "Style Icon", "Gold", 12)
    )

    fun tr(lang: AppLang, ar: String, en: String, fr: String, es: String): String = when (lang) {
        AppLang.AR -> ar
        AppLang.EN -> en
        AppLang.FR -> fr
        AppLang.ES -> es
    }
}
