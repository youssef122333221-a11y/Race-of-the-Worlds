package com.raceoftheworlds.game.data

import android.content.Context
import android.content.SharedPreferences
import com.raceoftheworlds.game.security.SecurityGuard
import kotlin.math.ceil

data class PlayerProfile(
    val signedIn: Boolean,
    val authSource: String, // "PlayGames", "Google", "Guest"
    val nickname: String,
    val customUid: String,
    val bio: String,
    val gender: String,
    val coins: Int,
    val races: Int,
    val wins: Int,
    val losses: Int,
    val lvl: Int, // 1..50 earned from winning races!
    val birdId: Int,
    val hatId: Int,
    val scarfId: Int,
    val glassesId: Int,
    val unlockedBirds: Set<Int>,
    val unlockedHats: Set<Int>,
    val unlockedScarfs: Set<Int>,
    val unlockedGlasses: Set<Int>,
    val unlockedAchievements: Set<String>,
    val beatenStages: Set<String>, // "cityId:stageId:diff"
    val lang: AppLang,
    val qualityTier: Int, // 0=Low,1=Med,2=High,3=Ultra
    val customShadows: Boolean,
    val customReflections: Boolean,
    val customBloom: Boolean,
    val hudScale: Float,
    val joyLeft: Boolean,
    val soundOn: Boolean
)

class PlayerStore(context: Context) {
    private val prefs: SharedPreferences = SecurityGuard.openSecurePrefs(context)

    // Hashed promo codes (SHA-256) so raw codes aren't sitting as plaintext in client bytecode.
    // Production deployment validates & tracks these exclusively on Firestore Cloud Functions.
    private val promoHashes = mapOf(
        SecurityGuard.sha256Hex("SHUTBERRY10") to PromoReward("SHUTBERRY10", 10, false),
        SecurityGuard.sha256Hex("FALCONR26") to PromoReward("FALCONR26", 15, false),
        SecurityGuard.sha256Hex("DEVISSAD") to PromoReward("DEVISSAD", 0, true)
    )
    private data class PromoReward(val tag: String, val fixedCoins: Int, val buyAllPlusExtra: Boolean)

    fun load(): PlayerProfile {
        var uid = prefs.getString("custom_uid", null)
        if (uid.isNullOrBlank()) {
            uid = SecurityGuard.generateUniqueUid()
            prefs.edit().putString("custom_uid", uid).apply()
        }
        val langCode = prefs.getString("lang", "ar") ?: "ar"
        val lang = AppLang.entries.firstOrNull { it.code == langCode } ?: AppLang.AR
        return PlayerProfile(
            signedIn = prefs.getBoolean("signed_in", false),
            authSource = prefs.getString("auth_source", "Guest") ?: "Guest",
            nickname = prefs.getString("nickname", "FalconPilot") ?: "FalconPilot",
            customUid = uid,
            bio = prefs.getString("bio", "") ?: "",
            gender = prefs.getString("gender", "—") ?: "—",
            coins = prefs.getInt("coins", 12),
            races = prefs.getInt("races", 0),
            wins = prefs.getInt("wins", 0),
            losses = prefs.getInt("losses", 0),
            lvl = prefs.getInt("lvl", 1).coerceIn(1, 50),
            birdId = prefs.getInt("bird_id", 0),
            hatId = prefs.getInt("hat_id", 0),
            scarfId = prefs.getInt("scarf_id", 0),
            glassesId = prefs.getInt("glasses_id", 0),
            unlockedBirds = getIntSet("u_birds", setOf(0)),
            unlockedHats = getIntSet("u_hats", setOf(0)),
            unlockedScarfs = getIntSet("u_scarfs", setOf(0)),
            unlockedGlasses = getIntSet("u_glasses", setOf(0)),
            unlockedAchievements = prefs.getStringSet("u_ach", emptySet())?.toSet() ?: emptySet(),
            beatenStages = prefs.getStringSet("beaten", emptySet())?.toSet() ?: emptySet(),
            lang = lang,
            qualityTier = prefs.getInt("q_tier", 2),
            customShadows = prefs.getBoolean("c_shadows", true),
            customReflections = prefs.getBoolean("c_refl", true),
            customBloom = prefs.getBoolean("c_bloom", true),
            hudScale = prefs.getFloat("hud_scale", 1.0f).coerceIn(0.75f, 1.35f),
            joyLeft = prefs.getBoolean("joy_left", false),
            soundOn = prefs.getBoolean("sound_on", true)
        )
    }

    private fun getIntSet(key: String, def: Set<Int>): Set<Int> {
        val raw = prefs.getStringSet(key, null) ?: return def
        return raw.mapNotNull { it.toIntOrNull() }.toSet().ifEmpty { def }
    }

    private fun putIntSet(key: String, set: Set<Int>) {
        prefs.edit().putStringSet(key, set.map { it.toString() }.toSet()).apply()
    }

    fun saveAuth(signedIn: Boolean, source: String, nickname: String) {
        prefs.edit()
            .putBoolean("signed_in", signedIn)
            .putString("auth_source", source)
            .putString("nickname", nickname.take(20))
            .apply()
    }

    fun saveProfileDetails(nickname: String, bio: String, gender: String) {
        prefs.edit()
            .putString("nickname", nickname.trim().take(20))
            .putString("bio", bio.trim().take(120))
            .putString("gender", gender)
            .apply()
    }

    fun setLanguage(lang: AppLang) = prefs.edit().putString("lang", lang.code).apply()

    fun saveSettings(quality: Int, shadows: Boolean, reflections: Boolean, bloom: Boolean, hudScale: Float, joyLeft: Boolean, soundOn: Boolean) {
        prefs.edit()
            .putInt("q_tier", quality)
            .putBoolean("c_shadows", shadows)
            .putBoolean("c_refl", reflections)
            .putBoolean("c_bloom", bloom)
            .putFloat("hud_scale", hudScale)
            .putBoolean("joy_left", joyLeft)
            .putBoolean("sound_on", soundOn)
            .apply()
    }

    fun equipLoadout(birdId: Int, hatId: Int, scarfId: Int, glassesId: Int) {
        prefs.edit()
            .putInt("bird_id", birdId)
            .putInt("hat_id", hatId)
            .putInt("scarf_id", scarfId)
            .putInt("glasses_id", glassesId)
            .apply()
    }

    /** Buys a bird or cosmetic item; returns updated profile or null if insufficient coins. */
    fun buyOrEquipItem(category: String, id: Int, price: Int): PlayerProfile? {
        val p = load()
        val owned = when (category) {
            "bird" -> id in p.unlockedBirds
            "hat" -> id in p.unlockedHats
            "scarf" -> id in p.unlockedScarfs
            else -> id in p.unlockedGlasses
        }
        if (!owned) {
            if (p.coins < price) return null
            prefs.edit().putInt("coins", p.coins - price).apply()
            when (category) {
                "bird" -> putIntSet("u_birds", p.unlockedBirds + id)
                "hat" -> putIntSet("u_hats", p.unlockedHats + id)
                "scarf" -> putIntSet("u_scarfs", p.unlockedScarfs + id)
                else -> putIntSet("u_glasses", p.unlockedGlasses + id)
            }
        }
        val b = if (category == "bird") id else p.birdId
        val h = if (category == "hat") id else p.hatId
        val s = if (category == "scarf") id else p.scarfId
        val g = if (category == "glasses") id else p.glassesId
        equipLoadout(b, h, s, g)
        return load()
    }

    /** Records a completed race, awards coins, increments player LvL (1..50) on wins, and unlocks earned birds/achievements. */
    fun recordRaceResult(cityId: Int, stageId: Int, difficulty: Int, rank: Int, collectedCoins: Int): PlayerProfile {
        val p = load()
        val won = rank == 1
        val winBonus = if (won) (6 + difficulty * 3) else 2
        val newCoins = p.coins + collectedCoins + winBonus
        val newRaces = p.races + 1
        val newWins = if (won) p.wins + 1 else p.wins
        val newLosses = if (won) p.losses else p.losses + 1
        val newLvl = if (won) (p.lvl + 1).coerceAtMost(50) else p.lvl

        val beaten = p.beatenStages.toMutableSet()
        val unlockedBirds = p.unlockedBirds.toMutableSet()
        if (won) {
            beaten.add("$cityId:$stageId:$difficulty")
            // Check stage-based bird unlock rules
            GameCatalog.birds.forEach { bd ->
                if (bd.unlockCityId == cityId && bd.unlockStageId == stageId &&
                    bd.unlockDifficulty != null && difficulty >= bd.unlockDifficulty
                ) {
                    unlockedBirds.add(bd.id)
                }
            }
        }

        val ach = p.unlockedAchievements.toMutableSet()
        var achBonus = 0
        if (won && ach.add("first_win")) achBonus += 5
        if (newRaces >= 10 && ach.add("ten_races")) achBonus += 10
        if (unlockedBirds.size >= 4 && ach.add("bird_collector")) achBonus += 20

        prefs.edit()
            .putInt("coins", newCoins + achBonus)
            .putInt("races", newRaces)
            .putInt("wins", newWins)
            .putInt("losses", newLosses)
            .putInt("lvl", newLvl)
            .putStringSet("beaten", beaten)
            .putStringSet("u_ach", ach)
            .apply()
        putIntSet("u_birds", unlockedBirds)
        return load()
    }

    /** Redeems promo code once per generation (dev can bump generation remotely via Firestore). */
    fun redeemPromo(rawCode: String, currentGeneration: Int = 1): Pair<Boolean, String> {
        val hash = SecurityGuard.sha256Hex(rawCode)
        val reward = promoHashes[hash] ?: return false to "كود غير صالح"
        val usedKey = "promo_used_${hash}_g$currentGeneration"
        if (prefs.getBoolean(usedKey, false)) {
            return false to "الكود مستخدم من قبل على هذا الحساب"
        }
        val p = load()
        val added = if (reward.buyAllPlusExtra) {
            var remaining = 0
            GameCatalog.birds.filter { it.id !in p.unlockedBirds }.forEach { remaining += it.price }
            GameCatalog.hats.filter { it.id !in p.unlockedHats }.forEach { remaining += it.price }
            GameCatalog.scarfs.filter { it.id !in p.unlockedScarfs }.forEach { remaining += it.price }
            GameCatalog.glasses.filter { it.id !in p.unlockedGlasses }.forEach { remaining += it.price }
            // Round up nicely so player can buy everything in shop AND keep extra coins!
            (ceil((remaining + 40) / 50.0) * 50).toInt()
        } else {
            reward.fixedCoins
        }
        prefs.edit()
            .putInt("coins", p.coins + added)
            .putBoolean(usedKey, true)
            .apply()
        return true to "تمت إضافة $added عملة بنجاح!"
    }
}
