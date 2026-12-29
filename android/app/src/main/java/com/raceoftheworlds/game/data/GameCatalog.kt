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
    val tier: String, // Bronze / Silver / Gold / Legend
    val rewardCoins: Int
)

object GameCatalog {
    // 10 Iconic World Cities × 3 Real Landmarks = 30 Stages!
    val cities: List<CityDef> = listOf(
        CityDef(0, "Barcelona", "برشلونة", "EUR", "€", listOf(
            CityStage(0, "Sagrada Família", "ساغرادا فاميليا"),
            CityStage(1, "Park Güell", "حديقة غويل"),
            CityStage(2, "Camp Nou", "كامب نو")
        )),
        CityDef(1, "Madrid", "مدريد", "EUR", "€", listOf(
            CityStage(0, "Royal Palace", "القصر الملكي"),
            CityStage(1, "Plaza Mayor", "بلازا مايور"),
            CityStage(2, "Retiro Park", "حديقة الريتيرو")
        )),
        CityDef(2, "Giza", "الجيزة", "EGP", "ج.م", listOf(
            CityStage(0, "Great Pyramid", "الهرم الأكبر"),
            CityStage(1, "Great Sphinx", "أبو الهول"),
            CityStage(2, "Grand Egyptian Museum", "المتحف المصري الكبير")
        )),
        CityDef(3, "Cairo", "القاهرة", "EGP", "ج.م", listOf(
            CityStage(0, "Cairo Tower", "برج القاهرة"),
            CityStage(1, "Saladin Citadel", "قلعة صلاح الدين"),
            CityStage(2, "Tahrir Square", "ميدان التحرير")
        )),
        CityDef(4, "Alexandria", "الإسكندرية", "EGP", "ج.م", listOf(
            CityStage(0, "Citadel of Qaitbay", "قلعة قايتباي"),
            CityStage(1, "Bibliotheca Alexandrina", "مكتبة الإسكندرية"),
            CityStage(2, "Stanley Bridge", "كوبري ستانلي")
        )),
        CityDef(5, "Los Angeles", "لوس أنجلوس", "USD", "$", listOf(
            CityStage(0, "Hollywood Sign", "لافتة هوليوود"),
            CityStage(1, "Santa Monica Pier", "رصيف سانتا مونيكا"),
            CityStage(2, "Griffith Observatory", "مرصد غريفيث")
        )),
        CityDef(6, "Rome", "روما", "EUR", "€", listOf(
            CityStage(0, "Colosseum", "الكولوسيوم"),
            CityStage(1, "St. Peter's Basilica", "كاتدرائية القديس بطرس"),
            CityStage(2, "Pantheon", "البانثيون")
        )),
        CityDef(7, "Tokyo", "طوكيو", "JPY", "¥", listOf(
            CityStage(0, "Tokyo Tower", "برج طوكيو"),
            CityStage(1, "Shibuya Crossing", "تقاطع شيبويا"),
            CityStage(2, "Senso-ji Temple", "معبد سينسوجي")
        )),
        CityDef(8, "Seoul", "سيول", "KRW", "₩", listOf(
            CityStage(0, "N Seoul Tower", "برج إن سيول"),
            CityStage(1, "Gyeongbokgung Palace", "قصر غيونغبوكغونغ"),
            CityStage(2, "Lotte World Tower", "برج لوت وورلد")
        )),
        CityDef(9, "San Francisco", "سان فرانسيسكو", "USD", "$", listOf(
            CityStage(0, "Golden Gate Bridge", "جسر البوابة الذهبية"),
            CityStage(1, "Alcatraz Island", "جزيرة الكاتراز"),
            CityStage(2, "Transamerica Pyramid", "هرم ترانس أمريكا")
        ))
    )

    // 6 Real Bird Species (40–65 coins, also unlockable by beating specific stages!)
    val birds: List<BirdDef> = listOf(
        BirdDef(0, "Peregrine Falcon", "صقر شاهين", 0, 92, 88, "مفتوح افتراضياً", null, null, null),
        BirdDef(1, "Golden Eagle", "عقاب ذهبي", 50, 95, 76, "اهزم القاهرة م3 على الصعب", 3, 2, 2),
        BirdDef(2, "Eurasian Sparrowhawk", "باشق أوراسي", 40, 84, 96, "اهزم برشلونة م2 على المتوسط", 0, 1, 1),
        BirdDef(3, "Common Kestrel", "عوسق شائع", 42, 82, 92, "اهزم الجيزة م2 على السهل", 2, 1, 0),
        BirdDef(4, "Bald Eagle", "نسر أبيض الرأس", 60, 94, 80, "اهزم سان فرانسيسكو م3 على الصعب", 9, 2, 2),
        BirdDef(5, "Snowy Owl", "بومة بيضاء", 55, 86, 90, "اهزم طوكيو م3 على الأسطوري", 7, 2, 3)
    )

    // 10 Hats (varied prices 5–20 coins)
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

    // 5 Animated Wind-Physics Scarfs (varied prices 6–15 coins)
    val scarfs: List<CosmeticDef> = listOf(
        CosmeticDef(0, "None", "بدون", 0),
        CosmeticDef(1, "Crimson Wind", "وشاح قرمزي", 6),
        CosmeticDef(2, "Royal Gold", "وشاح ذهبي", 15),
        CosmeticDef(3, "Sky Blue", "وشاح سماوي", 8),
        CosmeticDef(4, "Emerald Trail", "وشاح زمردي", 10),
        CosmeticDef(5, "Midnight Silk", "وشاح ليل حريري", 12)
    )

    // 10 Glasses (varied prices 5–16 coins)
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
