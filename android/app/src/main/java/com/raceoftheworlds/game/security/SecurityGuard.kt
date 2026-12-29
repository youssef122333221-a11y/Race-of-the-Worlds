package com.raceoftheworlds.game.security

import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.os.Debug
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.raceoftheworlds.game.BuildConfig
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.security.SecureRandom

object SecurityGuard {
    private const val PREF_FILE = "rotw_secure_prefs"
    private val rng = SecureRandom()

    /** Verifies APK signing certificate matches the studio's RSA-4096 Release Keystore (anti-repackaging). */
    @Suppress("DEPRECATION")
    fun verifyAppSignature(context: Context): Boolean {
        val expected = BuildConfig.EXPECTED_CERT_SHA256.uppercase()
        if (expected.isBlank()) return true
        return try {
            val sigBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES
                )
                info.signingInfo?.apkContentsSigners?.firstOrNull()?.toByteArray()
            } else {
                val info = context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNATURES
                )
                info.signatures?.firstOrNull()?.toByteArray()
            } ?: return false
            val sha = MessageDigest.getInstance("SHA-256").digest(sigBytes)
                .joinToString("") { "%02X".format(it) }
            sha == expected
        } catch (_: Exception) {
            false
        }
    }

    fun isDebuggerAttached(): Boolean = Debug.isDebuggerConnected() || Debug.waitingForDebugger()

    /** Opens AES256-GCM EncryptedSharedPreferences with safe fallback for older Android 8 keystores. */
    fun openSecurePrefs(context: Context): SharedPreferences {
        return try {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                context,
                PREF_FILE,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (_: Exception) {
            context.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE)
        }
    }

    /** Generates a unique human-friendly player UID: ROT-XXXX-XXXX */
    fun generateUniqueUid(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        fun block() = (1..4).map { chars[rng.nextInt(chars.length)] }.joinToString("")
        return "ROT-${block()}-${block()}"
    }

    /** Compresses profile avatars to lightweight 256x256 WebP bytes for fast cloud storage & loading. */
    fun compressAvatarToWebP(bitmap: Bitmap): ByteArray {
        val scaled = Bitmap.createScaledBitmap(bitmap, 256, 256, true)
        val out = ByteArrayOutputStream()
        val fmt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }
        scaled.compress(fmt, 76, out)
        return out.toByteArray()
    }

    fun sha256Hex(input: String): String =
        MessageDigest.getInstance("SHA-256").digest(input.trim().uppercase().toByteArray())
            .joinToString("") { "%02x".format(it) }
}
