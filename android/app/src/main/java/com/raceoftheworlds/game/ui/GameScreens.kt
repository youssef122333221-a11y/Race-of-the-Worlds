package com.raceoftheworlds.game.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.raceoftheworlds.game.BuildConfig
import com.raceoftheworlds.game.GameNative
import com.raceoftheworlds.game.data.*
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

val GoldAccent = Color(0xFFF5B841)
val SlateGlass = Color(0xCC0D131F)
val SlateCard = Color(0xE6141C2B)
val CyanAccent = Color(0xFF38BDF8)

@Composable
fun MainMenuOverlay(
    profile: PlayerProfile,
    onPlay: () -> Unit,
    onCustomize: () -> Unit,
    onMultiplayer: () -> Unit,
    onProfile: () -> Unit,
    onAchievements: () -> Unit,
    onSettings: () -> Unit,
    onSignIn: () -> Unit
) {
    val l = profile.lang
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0x80070B12), Color(0x33070B12), Color(0xB8070B12))
                )
            )
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        // Top bar: Account Sign-in / Profile chip + Coins/Level
        Row(
            modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = SlateGlass,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .border(1.dp, GoldAccent.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                    .clickable { if (profile.signedIn) onProfile() else onSignIn() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        if (profile.signedIn) "👤 ${profile.nickname}" else GameCatalog.tr(l, "دخول / حساب", "Sign In", "Connexion", "Entrar"),
                        color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1
                    )
                    Text("Lv.${profile.lvl}", color = GoldAccent, fontWeight = FontWeight.Black, fontSize = 12.sp)
                }
            }

            Surface(
                color = SlateGlass,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(20.dp))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🪙 ${profile.coins}", color = GoldAccent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(BuildConfig.GAME_VERSION_TAG, color = Color(0xFF94A3B8), fontSize = 11.sp)
                }
            }
        }

        // Sleek minimal title + primary actions
        Column(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().widthIn(max = 460.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                GameCatalog.tr(l, "سباق العوالم", "RACE OF THE WORLDS", "COURSE DES MONDES", "CARRERA DE LOS MUNDOS"),
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                GameCatalog.tr(l, "10 مدن عالمية • 30 مرحلة • طيور حقيقية", "10 World Cities • 30 Stages • Real Birds", "10 Villes • 30 Étapes", "10 Ciudades • 30 Etapas"),
                color = Color(0xFFCBD5E1),
                fontSize = 12.sp
            )
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onPlay,
                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = Color(0xFF0F172A)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text(GameCatalog.tr(l, "🏁 العب الآن", "🏁 PLAY", "🏁 JOUER", "🏁 JUGAR"), fontWeight = FontWeight.Black, fontSize = 16.sp)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MenuTile(GameCatalog.tr(l, "🎨 التخصيص", "🎨 Customize", "🎨 Style", "🎨 Estilo"), Modifier.weight(1f), onCustomize)
                MenuTile(GameCatalog.tr(l, "🌐 أونلاين", "🌐 Multi", "🌐 Multi", "🌐 Multi"), Modifier.weight(1f), onMultiplayer)
                MenuTile(GameCatalog.tr(l, "🏆 الإنجازات", "🏆 Badges", "🏆 Badges", "🏆 Logros"), Modifier.weight(1f), onAchievements)
                MenuTile(GameCatalog.tr(l, "⚙️ الإعدادات", "⚙️ Settings", "⚙️ Options", "⚙️ Ajustes"), Modifier.weight(1f), onSettings)
            }
        }
    }
}

@Composable
private fun MenuTile(label: String, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        color = SlateGlass,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .height(44.dp)
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
            Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun PlaySetupScreen(
    profile: PlayerProfile,
    onBack: () -> Unit,
    onStartRace: (cityId: Int, stageId: Int, difficulty: Int, cpuCount: Int) -> Unit
) {
    var cityId by remember { mutableIntStateOf(2) }
    var stageId by remember { mutableIntStateOf(0) }
    var difficulty by remember { mutableIntStateOf(1) }
    var cpuCount by remember { mutableIntStateOf(6) }
    val city = GameCatalog.cities[cityId]
    val l = profile.lang

    Surface(color = Color(0xFF0A0F1A), modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack) { Text("← ${GameCatalog.tr(l, "رجوع", "Back", "Retour", "Atrás")}", color = GoldAccent) }
                Text(GameCatalog.tr(l, "اختر المدينة والمرحلة", "Select City & Stage", "Ville & Étape", "Ciudad y Etapa"), color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp)
                Text("${city.currencySymbol} ${city.currencyCode}", color = CyanAccent, fontWeight = FontWeight.Bold)
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(GameCatalog.cities) { c ->
                    val sel = c.id == cityId
                    Surface(
                        color = if (sel) GoldAccent else SlateCard,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.clickable { cityId = c.id; stageId = 0 }
                    ) {
                        Text(
                            "${if (l.isRtl) c.nameAr else c.nameEn} (${c.currencySymbol})",
                            color = if (sel) Color(0xFF0F172A) else Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                city.stages.forEach { st ->
                    val sel = st.stageId == stageId
                    Surface(
                        color = if (sel) Color(0xFF1E3A5F) else SlateCard,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                            .border(1.dp, if (sel) CyanAccent else Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                            .clickable { stageId = st.stageId }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("L${st.stageId + 1}", color = GoldAccent, fontWeight = FontWeight.Black, fontSize = 12.sp)
                            Text(if (l.isRtl) st.landmarkAr else st.landmarkEn, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val diffs = listOf(
                    GameCatalog.tr(l, "سهل", "Easy", "Facile", "Fácil"),
                    GameCatalog.tr(l, "متوسط", "Medium", "Moyen", "Medio"),
                    GameCatalog.tr(l, "صعب", "Hard", "Difficile", "Difícil"),
                    GameCatalog.tr(l, "أسطوري", "Legend", "Légende", "Leyenda")
                )
                diffs.forEachIndexed { i, label ->
                    val sel = i == difficulty
                    Surface(
                        color = if (sel) Color(0xFFEA580C) else SlateCard,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).clickable { difficulty = i }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                            Text(label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }

            Surface(color = SlateCard, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(GameCatalog.tr(l, "عدد المنافسين (CPU)", "AI Opponents (CPU)", "Adversaires IA", "Rivales CPU"), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("$cpuCount / 10", color = GoldAccent, fontWeight = FontWeight.Black)
                    }
                    Slider(
                        value = cpuCount.toFloat(),
                        onValueChange = { cpuCount = it.toInt().coerceIn(0, 10) },
                        valueRange = 0f..10f,
                        steps = 9
                    )
                }
            }

            Spacer(Modifier.weight(1f))
            Button(
                onClick = { onStartRace(cityId, stageId, difficulty, cpuCount) },
                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = Color(0xFF0F172A)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text(GameCatalog.tr(l, "انطلق للسباق!", "START RACE!", "PARTIR !", "¡COMENZAR!"), fontWeight = FontWeight.Black, fontSize = 16.sp)
            }
        }
    }
}

@Composable
fun CustomizationOverlay(
    profile: PlayerProfile,
    onBack: () -> Unit,
    onSelectItem: (category: String, id: Int, price: Int) -> Unit
) {
    var tab by remember { mutableIntStateOf(0) } // 0 birds, 1 hats, 2 scarfs, 3 glasses
    val l = profile.lang

    // Transparent upper area reveals the LIVE 360° rotating 3D bird platform!
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures { _, drag -> GameNative.spinShowcase(drag.x * 0.012f) }
            }
            .safeDrawingPadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp).align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(color = SlateGlass, shape = RoundedCornerShape(14.dp), modifier = Modifier.clickable(onClick = onBack)) {
                Text("← ${GameCatalog.tr(l, "رجوع", "Back", "Retour", "Atrás")}", color = GoldAccent, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
            }
            Surface(color = SlateGlass, shape = RoundedCornerShape(14.dp)) {
                Text("🪙 ${profile.coins}", color = GoldAccent, fontWeight = FontWeight.Black, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
            }
        }

        // Bottom sleek customization drawer leaving 3D rotating bird completely unobstructed
        Surface(
            color = Color(0xE00C121E),
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
            modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        GameCatalog.tr(l, "الطيور (6)", "Birds", "Oiseaux", "Aves"),
                        GameCatalog.tr(l, "القبعات (10)", "Hats", "Chapeaux", "Gorras"),
                        GameCatalog.tr(l, "الأوشحة (5)", "Scarfs", "Écharpes", "Bufandas"),
                        GameCatalog.tr(l, "النظارات (10)", "Glasses", "Lunettes", "Gafas")
                    ).forEachIndexed { idx, label ->
                        Surface(
                            color = if (tab == idx) GoldAccent else Color(0xFF1E293B),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).clickable { tab = idx }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                                Text(label, color = if (tab == idx) Color(0xFF0F172A) else Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
                            }
                        }
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    when (tab) {
                        0 -> items(GameCatalog.birds) { b ->
                            val owned = b.id in profile.unlockedBirds
                            val eq = profile.birdId == b.id
                            ItemChip(
                                title = if (l.isRtl) b.nameAr else b.nameEn,
                                sub = if (eq) "✓" else if (owned) GameCatalog.tr(l, "ارتداء", "Equip", "Mettre", "Usar") else "🪙 ${b.price}",
                                selected = eq,
                                hint = if (!owned) b.unlockHintAr else null,
                                onClick = { onSelectItem("bird", b.id, b.price) }
                            )
                        }
                        1 -> items(GameCatalog.hats) { h ->
                            val owned = h.id in profile.unlockedHats
                            val eq = profile.hatId == h.id
                            ItemChip(if (l.isRtl) h.nameAr else h.nameEn, if (eq) "✓" else if (owned) "✓✓" else "🪙 ${h.price}", eq, null) { onSelectItem("hat", h.id, h.price) }
                        }
                        2 -> items(GameCatalog.scarfs) { s ->
                            val owned = s.id in profile.unlockedScarfs
                            val eq = profile.scarfId == s.id
                            ItemChip(if (l.isRtl) s.nameAr else s.nameEn, if (eq) "✓" else if (owned) "✓✓" else "🪙 ${s.price}", eq, null) { onSelectItem("scarf", s.id, s.price) }
                        }
                        else -> items(GameCatalog.glasses) { gl ->
                            val owned = gl.id in profile.unlockedGlasses
                            val eq = profile.glassesId == gl.id
                            ItemChip(if (l.isRtl) gl.nameAr else gl.nameEn, if (eq) "✓" else if (owned) "✓✓" else "🪙 ${gl.price}", eq, null) { onSelectItem("glasses", gl.id, gl.price) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ItemChip(title: String, sub: String, selected: Boolean, hint: String?, onClick: () -> Unit) {
    Surface(
        color = if (selected) Color(0xFF1D4ED8) else SlateCard,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .width(132.dp)
            .border(1.dp, if (selected) GoldAccent else Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(sub, color = GoldAccent, fontWeight = FontWeight.Black, fontSize = 11.sp)
            if (hint != null) Text(hint, color = Color(0xFF94A3B8), fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun FullScreenSettings(
    profile: PlayerProfile,
    gfxApiLabel: String,
    signatureValid: Boolean,
    onBack: () -> Unit,
    onSave: (q: Int, shadows: Boolean, refl: Boolean, bloom: Boolean, scale: Float, joyLeft: Boolean, sound: Boolean, lang: AppLang) -> Unit,
    onRedeemPromo: (String) -> Pair<Boolean, String>
) {
    var tab by remember { mutableIntStateOf(0) }
    var quality by remember { mutableIntStateOf(profile.qualityTier) }
    var shadows by remember { mutableStateOf(profile.customShadows) }
    var refl by remember { mutableStateOf(profile.customReflections) }
    var bloom by remember { mutableStateOf(profile.customBloom) }
    var hudScale by remember { mutableFloatStateOf(profile.hudScale) }
    var joyLeft by remember { mutableStateOf(profile.joyLeft) }
    var sound by remember { mutableStateOf(profile.soundOn) }
    var lang by remember { mutableStateOf(profile.lang) }
    var promoInput by remember { mutableStateOf("") }
    var promoMsg by remember { mutableStateOf("") }

    Surface(color = Color(0xFF0A0F1A), modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = {
                    onSave(quality, shadows, refl, bloom, hudScale, joyLeft, sound, lang)
                    onBack()
                }) { Text("← ${GameCatalog.tr(lang, "حفظ ورجوع", "Save & Back", "Sauver", "Guardar")}", color = GoldAccent, fontWeight = FontWeight.Bold) }
                Text(GameCatalog.tr(lang, "الإعدادات", "SETTINGS", "PARAMÈTRES", "AJUSTES"), color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp)
                Spacer(Modifier.width(48.dp))
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    GameCatalog.tr(lang, "الجرافيك", "Graphics", "Graphismes", "Gráficos"),
                    GameCatalog.tr(lang, "التحكم/HUD", "HUD", "HUD", "HUD"),
                    GameCatalog.tr(lang, "اللغة", "Lang", "Langue", "Idioma"),
                    GameCatalog.tr(lang, "كود/أمان", "Promo/Sec", "Promo", "Promo")
                ).forEachIndexed { i, title ->
                    Surface(
                        color = if (tab == i) GoldAccent else SlateCard,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).clickable { tab = i }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 9.dp)) {
                            Text(title, color = if (tab == i) Color(0xFF0F172A) else Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }

            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (tab == 0) {
                    item {
                        Text(GameCatalog.tr(lang, "جودة الرسوميات", "Graphics Preset", "Préréglage", "Calidad"), color = GoldAccent, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Low", "Med", "High", "Ultra").forEachIndexed { i, n ->
                                Surface(
                                    color = if (quality == i) Color(0xFF0284C7) else SlateCard,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f).clickable { quality = i }
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                                        Text(n, color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                    item { SettingSwitch(GameCatalog.tr(lang, "الظلال", "Shadows", "Ombres", "Sombras"), shadows) { shadows = it } }
                    item { SettingSwitch(GameCatalog.tr(lang, "الانعكاسات", "Reflections", "Reflets", "Reflejos"), refl) { refl = it } }
                    item { SettingSwitch(GameCatalog.tr(lang, "الإضاءة المتوهجة", "Bloom Glow", "Bloom", "Brillo"), bloom) { bloom = it } }
                } else if (tab == 1) {
                    item {
                        Text("${GameCatalog.tr(lang, "حجم أزرار الـ HUD", "HUD Button Scale", "Taille HUD", "Tamaño HUD")}: ${(hudScale * 100).toInt()}%", color = Color.White, fontWeight = FontWeight.Bold)
                        Slider(value = hudScale, onValueChange = { hudScale = it }, valueRange = 0.75f..1.35f)
                    }
                    item { SettingSwitch(GameCatalog.tr(lang, "الجويستيك على الشمال", "Joystick on Left", "Joystick à gauche", "Joystick izquierda"), joyLeft) { joyLeft = it } }
                    item { SettingSwitch(GameCatalog.tr(lang, "تفعيل الصوت", "Audio Enabled", "Audio", "Sonido"), sound) { sound = it } }
                } else if (tab == 2) {
                    items(AppLang.entries) { al ->
                        Surface(
                            color = if (lang == al) Color(0xFF1E3A5F) else SlateCard,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().clickable { lang = al }
                        ) {
                            Text(al.label, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.padding(14.dp))
                        }
                    }
                } else {
                    item {
                        OutlinedTextField(
                            value = promoInput,
                            onValueChange = { promoInput = it },
                            label = { Text(GameCatalog.tr(lang, "أدخل كود الخصم", "Enter Promo Code", "Code Promo", "Código Promo")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                val (_, msg) = onRedeemPromo(promoInput)
                                promoMsg = msg
                                promoInput = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = Color(0xFF0F172A))
                        ) {
                            Text(GameCatalog.tr(lang, "تفعيل الكود", "Redeem", "Activer", "Canjear"), fontWeight = FontWeight.Black)
                        }
                        if (promoMsg.isNotBlank()) Text(promoMsg, color = CyanAccent, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
                    }
                    item {
                        Surface(color = SlateCard, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Graphics API: $gfxApiLabel", color = CyanAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text("Signature Integrity: ${if (signatureValid) "VERIFIED (RSA-4096) ✓" else "TAMPERED ⚠️"}", color = if (signatureValid) Color(0xFF4ADE80) else Color(0xFFF87171), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text("Version: ${BuildConfig.GAME_VERSION_TAG} (code ${BuildConfig.VERSION_CODE})", color = Color(0xFF94A3B8), fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Surface(color = SlateCard, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Switch(checked = checked, onCheckedChange = onChange)
        }
    }
}

@Composable
fun ProfileAndMultiplayerScreen(
    profile: PlayerProfile,
    mode: String, // "profile", "multi", "achievements"
    onBack: () -> Unit,
    onSaveProfile: (nick: String, bio: String, gender: String) -> Unit,
    onHostRoom: (code: String) -> Unit,
    onJoinRoom: (code: String) -> Unit
) {
    val ctx = LocalContext.current
    var nick by remember { mutableStateOf(profile.nickname) }
    var bio by remember { mutableStateOf(profile.bio) }
    var gender by remember { mutableStateOf(profile.gender) }
    var roomCode by remember { mutableStateOf("R16A") }

    Surface(color = Color(0xFF0A0F1A), modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack) { Text("← رجوع", color = GoldAccent, fontWeight = FontWeight.Bold) }
                Text(
                    when (mode) { "multi" -> "المالتي بلاير أونلاين"; "achievements" -> "الإنجازات"; else -> "الملف الشخصي" },
                    color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp
                )
                Spacer(Modifier.width(48.dp))
            }

            if (mode == "achievements") {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(GameCatalog.achievements) { a ->
                        val done = a.id in profile.unlockedAchievements
                        Surface(color = if (done) Color(0xFF1E3A5F) else SlateCard, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text("${a.titleAr} (${a.tier})", color = Color.White, fontWeight = FontWeight.Bold)
                                    Text(a.titleEn, color = Color(0xFF94A3B8), fontSize = 11.sp)
                                }
                                Text(if (done) "✓ مكتمل" else "🪙 +${a.rewardCoins}", color = GoldAccent, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }
            } else if (mode == "multi") {
                Surface(color = SlateCard, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = roomCode, onValueChange = { roomCode = it.uppercase().take(6) }, label = { Text("كود الغرفة (Host / Join)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = { onHostRoom(roomCode) }, colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = Color(0xFF0F172A)), modifier = Modifier.weight(1f)) {
                                Text("إنشاء غرفة (Host)", fontWeight = FontWeight.Black)
                            }
                            Button(onClick = { onJoinRoom(roomCode) }, modifier = Modifier.weight(1f)) {
                                Text("انضمام (Join)", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                Surface(color = SlateCard, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("UID: ${profile.customUid}", color = CyanAccent, fontWeight = FontWeight.Bold)
                            TextButton(onClick = {
                                val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("UID", profile.customUid))
                                Toast.makeText(ctx, "تم نسخ الـ UID", Toast.LENGTH_SHORT).show()
                            }) { Text("نسخ", color = GoldAccent) }
                        }
                        Text("Races: ${profile.races}  •  Wins: ${profile.wins}  •  Losses: ${profile.losses}  •  Coins: ${profile.coins}  •  LvL: ${profile.lvl}/50", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                OutlinedTextField(value = nick, onValueChange = { nick = it.take(20) }, label = { Text("Nickname") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = bio, onValueChange = { bio = it.take(120) }, label = { Text("Bio") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = gender, onValueChange = { gender = it.take(20) }, label = { Text("Gender") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Button(onClick = { onSaveProfile(nick, bio, gender) }, colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = Color(0xFF0F172A)), modifier = Modifier.fillMaxWidth()) {
                    Text("حفظ الملف الشخصي", fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

@Composable
fun AdaptiveRaceHud(
    profile: PlayerProfile,
    cpuCount: Int,
    telemetry: FloatArray,
    aiMinimap: FloatArray,
    onPause: () -> Unit,
    onTurbo: (Boolean) -> Unit,
    onBrake: (Boolean) -> Unit,
    onRoll: () -> Unit,
    onJoy: (Float, Float) -> Unit
) {
    val speed = telemetry.getOrElse(0) { 0f }.toInt()
    val alt = telemetry.getOrElse(1) { 0f }.toInt()
    val fuel = telemetry.getOrElse(2) { 100f }.toInt()
    val rank = telemetry.getOrElse(3) { 1f }.toInt()
    val gate = telemetry.getOrElse(4) { 1f }.toInt()
    val raceTime = telemetry.getOrElse(5) { 0f }
    val borderWarn = telemetry.getOrElse(8) { 0f }
    val px = telemetry.getOrElse(9) { 0f }
    val pz = telemetry.getOrElse(10) { 0f }
    val pyaw = telemetry.getOrElse(11) { 0f }

    val sc = profile.hudScale
    val mmSize = (96f * sc).dp
    val joySize = (108f * sc).dp

    Box(modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(10.dp)) {
        // Non-overlapping slim flex top bar
        Row(
            modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(color = SlateGlass, shape = RoundedCornerShape(12.dp), modifier = Modifier.clickable(onClick = onPause)) {
                Text("⏸", color = Color.White, fontSize = 15.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
            }
            Surface(color = SlateGlass, shape = RoundedCornerShape(16.dp)) {
                Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("$speed km/h", color = GoldAccent, fontWeight = FontWeight.Black, fontSize = 13.sp)
                    Text("${alt}m", color = CyanAccent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text("⚡$fuel%", color = Color(0xFFFB923C), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
            Surface(color = SlateGlass, shape = RoundedCornerShape(16.dp)) {
                Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("#$rank/${cpuCount + 1}", color = GoldAccent, fontWeight = FontWeight.Black, fontSize = 12.sp)
                    Text("$gate/18", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text("%.1fs".format(raceTime), color = Color(0xFFCBD5E1), fontSize = 11.sp)
                }
            }
        }

        if (borderWarn > 0.15f) {
            Text(
                GameCatalog.tr(profile.lang, "↩ عد إلى منطقة السباق", "↩ Return to Arena", "↩ Revenir", "↩ Vuelve"),
                color = Color(0xFFF87171),
                fontWeight = FontWeight.Black,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 46.dp)
            )
        }

        // Bottom controls adapting to Left/Right joystick preference
        val controlsRow: @Composable () -> Unit = {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Unique-color arrow Minimap
                Surface(color = SlateGlass, shape = RoundedCornerShape(14.dp), modifier = Modifier.size(mmSize).border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(14.dp))) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                        val cx = size.width * 0.5f; val cy = size.height * 0.5f
                        val scale = size.width / 820f
                        // Arena ring
                        drawCircle(Color.White.copy(alpha = 0.18f), radius = 380f * scale, center = Offset(cx, cy), style = androidx.compose.ui.graphics.drawscope.Stroke(2f))
                        // Distinct colors per AI arrow (none same as player Gold!)
                        val aiColors = listOf(Color(0xFFEF4444), Color(0xFF3B82F6), Color(0xFF10B981), Color(0xFFF97316), Color(0xFFA855F7), Color(0xFF06B6D4), Color(0xFFEC4899), Color(0xFF84CC16), Color(0xFF14B8A6), Color(0xFFF43F5E))
                        val count = aiMinimap.getOrElse(0) { 0f }.toInt()
                        for (i in 0 until count) {
                            val ax = cx + aiMinimap.getOrElse(1 + i * 3) { 0f } * scale
                            val az = cy + aiMinimap.getOrElse(2 + i * 3) { 0f } * scale
                            drawCircle(aiColors[i % aiColors.size], radius = 4.5f, center = Offset(ax, az))
                        }
                        // Player arrow (Gold, directional)
                        val ppx = cx + px * scale; val ppy = cy + pz * scale
                        val fx = sin(pyaw); val fz = cos(pyaw)
                        val arrow = Path().apply {
                            moveTo(ppx + fx * 8f, ppy + fz * 8f)
                            lineTo(ppx - fz * 5f - fx * 5f, ppy + fx * 5f - fz * 5f)
                            lineTo(ppx + fz * 5f - fx * 5f, ppy - fx * 5f - fz * 5f)
                            close()
                        }
                        drawPath(arrow, GoldAccent)
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ActionPill("⚡", Color(0xFFEA580C), Modifier.pointerInput(Unit) {
                        detectDragGestures(onDragStart = { onTurbo(true) }, onDragEnd = { onTurbo(false) }, onDragCancel = { onTurbo(false) }) { _, _ -> }
                    }.clickable { onTurbo(true) })
                    ActionPill("360°", GoldAccent, Modifier.clickable(onClick = onRoll))
                    ActionPill("▼", Color(0xFF334155), Modifier.clickable { onBrake(true) })
                }
            }
        }

        val joyWidget: @Composable () -> Unit = {
            var knob by remember { mutableStateOf(Offset.Zero) }
            Box(
                modifier = Modifier
                    .size(joySize)
                    .clip(CircleShape)
                    .background(Color(0x550F172A))
                    .border(2.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragEnd = { knob = Offset.Zero; onJoy(0f, 0f) },
                            onDragCancel = { knob = Offset.Zero; onJoy(0f, 0f) }
                        ) { change, drag ->
                            change.consume()
                            val maxR = size.width * 0.34f
                            val next = knob + drag
                            val d = hypot(next.x, next.y)
                            knob = if (d > maxR) Offset(next.x / d * maxR, next.y / d * maxR) else next
                            onJoy(knob.x / maxR, knob.y / maxR)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(modifier = Modifier.offset { androidx.compose.ui.unit.IntOffset(knob.x.toInt(), knob.y.toInt()) }.size(joySize * 0.42f).clip(CircleShape).background(Color(0xDDE2E8F0)))
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            if (profile.joyLeft) { joyWidget(); controlsRow() } else { controlsRow(); joyWidget() }
        }
    }
}

@Composable
private fun ActionPill(label: String, color: Color, modifier: Modifier) {
    Surface(color = color, shape = CircleShape, modifier = modifier.size(46.dp)) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, color = Color.White, fontWeight = FontWeight.Black, fontSize = 12.sp)
        }
    }
}
