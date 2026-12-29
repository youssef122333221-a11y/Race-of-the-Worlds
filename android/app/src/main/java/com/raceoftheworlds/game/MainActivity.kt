package com.raceoftheworlds.game

import android.opengl.GLSurfaceView
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.lifecycleScope
import com.raceoftheworlds.game.data.PlayerStore
import com.raceoftheworlds.game.net.MultiplayerClient
import com.raceoftheworlds.game.security.SecurityGuard
import com.raceoftheworlds.game.ui.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var store: PlayerStore
    private val mpClient = MultiplayerClient()
    private var glView: GLSurfaceView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        store = PlayerStore(this)
        val sigOk = SecurityGuard.verifyAppSignature(this)
        val gfxApi = GameNative.detectGraphicsApi(this)

        setContent {
            var profile by remember { mutableStateOf(store.load()) }
            var screen by remember { mutableStateOf("menu") } // menu, play, customize, settings, profile, multi, achievements, race
            var paused by remember { mutableStateOf(false) }
            var activeCity by remember { mutableIntStateOf(2) }
            var activeStage by remember { mutableIntStateOf(0) }
            var activeDiff by remember { mutableIntStateOf(1) }
            var activeCpus by remember { mutableIntStateOf(6) }
            var activeRoomCode by remember { mutableStateOf<String?>(null) }
            var telemetry by remember { mutableStateOf(FloatArray(12)) }
            var aiMini by remember { mutableStateOf(FloatArray(1)) }
            var raceFinishShown by remember { mutableStateOf(false) }

            // Auto Play Games Services v2 sign-in attempt on launch
            LaunchedEffect(Unit) {
                mpClient.tryPlayGamesSignIn(this@MainActivity) { ok, name ->
                    if (ok && name != null && !profile.signedIn) {
                        store.saveAuth(true, "PlayGames", name)
                        profile = store.load()
                    }
                }
            }

            // Poll live race telemetry at ~20Hz while racing
            LaunchedEffect(screen, paused) {
                while (screen == "race" && !paused) {
                    telemetry = GameNative.getTelemetry()
                    aiMini = GameNative.getMinimapPositions()
                    if (telemetry.getOrElse(7) { 0f } >= 1f && !raceFinishShown) {
                        raceFinishShown = true
                        profile = store.recordRaceResult(
                            activeCity, activeStage, activeDiff,
                            telemetry.getOrElse(3) { 1f }.toInt(),
                            telemetry.getOrElse(6) { 0f }.toInt()
                        )
                    }
                    delay(50)
                }
            }

            // Live Firestore multiplayer sync (~3 Hz) when inside an online room
            LaunchedEffect(screen, activeRoomCode, paused) {
                val room = activeRoomCode ?: return@LaunchedEffect
                while (screen == "race" && !paused && activeRoomCode == room) {
                    val t = GameNative.getTelemetry()
                    mpClient.pushPlayerState(
                        room, profile.customUid, profile.nickname,
                        t.getOrElse(9) { 0f }, t.getOrElse(1) { 45f }, t.getOrElse(10) { 0f },
                        t.getOrElse(11) { 0f }, profile.birdId
                    )
                    val remotes = mpClient.fetchRoomPlayers(room, profile.customUid)
                    val packed = FloatArray(remotes.size * 5)
                    remotes.forEachIndexed { i, rp ->
                        packed[i * 5 + 0] = rp.x
                        packed[i * 5 + 1] = rp.y
                        packed[i * 5 + 2] = rp.z
                        packed[i * 5 + 3] = rp.yaw
                        packed[i * 5 + 4] = rp.birdId.toFloat()
                    }
                    GameNative.setRemotePlayers(packed)
                    delay(350)
                }
            }

            val dir = if (profile.lang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
            CompositionLocalProvider(LocalLayoutDirection provides dir) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Persistent native OpenGL ES 3.x rendering surface
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            GLSurfaceView(ctx).apply {
                                setEGLContextClientVersion(3)
                                preserveEGLContextOnPause = true
                                setRenderer(NativeRenderer())
                                glView = this
                            }
                        },
                        update = {
                            GameNative.setLoadout(profile.birdId, profile.hatId, profile.scarfId, profile.glassesId)
                            GameNative.setQuality(profile.qualityTier)
                        }
                    )

                    when (screen) {
                        "menu" -> MainMenuOverlay(
                            profile = profile,
                            onPlay = { activeRoomCode = null; GameNative.setRemotePlayers(FloatArray(0)); screen = "play" },
                            onCustomize = {
                                activeRoomCode = null
                                GameNative.setRemotePlayers(FloatArray(0))
                                GameNative.setMode(1) // 360° turntable ONLY in Customization!
                                screen = "customize"
                            },
                            onMultiplayer = { screen = "multi" },
                            onProfile = { screen = "profile" },
                            onAchievements = { screen = "achievements" },
                            onSettings = { screen = "settings" },
                            onSignIn = {
                                mpClient.tryPlayGamesSignIn(this@MainActivity) { ok, name ->
                                    if (ok && name != null) {
                                        store.saveAuth(true, "PlayGames", name)
                                        profile = store.load()
                                    } else {
                                        Toast.makeText(this@MainActivity, "Play Games غير متاح — افتح الحساب لتعديل الاسم", Toast.LENGTH_SHORT).show()
                                        screen = "profile"
                                    }
                                }
                            }
                        )
                        "play" -> PlaySetupScreen(
                            profile = profile,
                            onBack = { GameNative.setMode(0); screen = "menu" },
                            onStartRace = { c, s, d, cpus ->
                                activeCity = c; activeStage = s; activeDiff = d; activeCpus = cpus
                                raceFinishShown = false; paused = false
                                GameNative.configureRace(c, s, d, cpus)
                                GameNative.setMode(2)
                                screen = "race"
                            }
                        )
                        "customize" -> CustomizationOverlay(
                            profile = profile,
                            onBack = { GameNative.setMode(0); screen = "menu" },
                            onSelectItem = { cat, id, price ->
                                val updated = store.buyOrEquipItem(cat, id, price)
                                if (updated != null) {
                                    profile = updated
                                    GameNative.setLoadout(updated.birdId, updated.hatId, updated.scarfId, updated.glassesId)
                                } else {
                                    Toast.makeText(this@MainActivity, "العملات غير كافية!", Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                        "settings" -> FullScreenSettings(
                            profile = profile,
                            gfxApiLabel = gfxApi,
                            signatureValid = sigOk,
                            onBack = { screen = "menu" },
                            onSave = { q, sh, re, bl, sc, jl, snd, lg ->
                                store.saveSettings(q, sh, re, bl, sc, jl, snd)
                                store.setLanguage(lg)
                                profile = store.load()
                            },
                            onRedeemPromo = { code ->
                                val res = store.redeemPromo(code)
                                profile = store.load()
                                res
                            }
                        )
                        "profile", "multi", "achievements" -> ProfileAndMultiplayerScreen(
                            profile = profile,
                            mode = screen,
                            onBack = { screen = "menu" },
                            onSaveProfile = { nick, bio, gender ->
                                store.saveProfileDetails(nick, bio, gender)
                                profile = store.load()
                                Toast.makeText(this@MainActivity, "تم الحفظ", Toast.LENGTH_SHORT).show()
                            },
                            onHostRoom = { code ->
                                lifecycleScope.launch {
                                    mpClient.createRoom(code, profile.customUid, activeCity, activeStage, 10)
                                        .onSuccess { rs ->
                                            activeRoomCode = rs.code
                                            activeCpus = 0
                                            raceFinishShown = false; paused = false
                                            GameNative.configureRace(rs.cityId, rs.stageId, activeDiff, 0)
                                            GameNative.setMode(2)
                                            screen = "race"
                                            Toast.makeText(this@MainActivity, "غرفة أونلاين جاهزة: ${rs.code}", Toast.LENGTH_SHORT).show()
                                        }
                                        .onFailure { Toast.makeText(this@MainActivity, it.message, Toast.LENGTH_LONG).show() }
                                }
                            },
                            onJoinRoom = { code ->
                                lifecycleScope.launch {
                                    mpClient.joinRoom(code, profile.customUid, profile.nickname)
                                        .onSuccess { rs ->
                                            activeRoomCode = rs.code
                                            activeCity = rs.cityId; activeStage = rs.stageId; activeCpus = 0
                                            raceFinishShown = false; paused = false
                                            GameNative.configureRace(rs.cityId, rs.stageId, activeDiff, 0)
                                            GameNative.setMode(2)
                                            screen = "race"
                                            Toast.makeText(this@MainActivity, "انضممت للغرفة: ${rs.code}", Toast.LENGTH_SHORT).show()
                                        }
                                        .onFailure { Toast.makeText(this@MainActivity, it.message, Toast.LENGTH_LONG).show() }
                                }
                            }
                        )
                        "race" -> {
                            var joyX by remember { mutableFloatStateOf(0f) }
                            var joyY by remember { mutableFloatStateOf(0f) }
                            var turboHeld by remember { mutableStateOf(false) }
                            var brakeHeld by remember { mutableStateOf(false) }
                            AdaptiveRaceHud(
                                profile = profile,
                                cpuCount = activeCpus,
                                telemetry = telemetry,
                                aiMinimap = aiMini,
                                onPause = { paused = true },
                                onTurbo = { turboHeld = it; GameNative.setInput(joyX, joyY, turboHeld, brakeHeld) },
                                onBrake = { brakeHeld = it; GameNative.setInput(joyX, joyY, turboHeld, brakeHeld) },
                                onRoll = { GameNative.triggerRoll() },
                                onJoy = { x, y -> joyX = x; joyY = y; GameNative.setInput(joyX, joyY, turboHeld, brakeHeld) }
                            )
                            if (paused) {
                                AlertDialog(
                                    onDismissRequest = { paused = false },
                                    title = { Text("إيقاف مؤقت") },
                                    confirmButton = { Button(onClick = { paused = false }) { Text("استكمال") } },
                                    dismissButton = { Button(onClick = { paused = false; activeRoomCode = null; GameNative.setRemotePlayers(FloatArray(0)); GameNative.setMode(0); screen = "menu" }) { Text("القائمة الرئيسية") } }
                                )
                            }
                            if (raceFinishShown) {
                                val r = telemetry.getOrElse(3) { 1f }.toInt()
                                AlertDialog(
                                    onDismissRequest = {},
                                    title = { Text(if (r == 1) "🏆 مبروك المركز الأول!" else "انتهى السباق (#$r)") },
                                    text = { Text("LvL: ${profile.lvl}/50 • العملات: ${profile.coins}") },
                                    confirmButton = {
                                        Button(onClick = {
                                            raceFinishShown = false
                                            GameNative.setMode(2)
                                        }) { Text("إعادة السباق") }
                                    },
                                    dismissButton = {
                                        Button(onClick = {
                                            raceFinishShown = false
                                            activeRoomCode = null
                                            GameNative.setRemotePlayers(FloatArray(0))
                                            GameNative.setMode(0)
                                            screen = "menu"
                                        }) { Text("القائمة الرئيسية") }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        glView?.onPause()
    }

    override fun onResume() {
        super.onResume()
        glView?.onResume()
    }
}
