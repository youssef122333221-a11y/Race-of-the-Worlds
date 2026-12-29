# Race of the Worlds (سباق العوالم)

3D bird racing game across **10 iconic world cities × 3 landmark stages = 30 stages**, featuring:
- **Android Native App (`android/`)**: Kotlin + Jetpack Compose + C++17 / OpenGL ES 3.0 NDK engine (Vulkan 1.1+ runtime detection, Android 8.0+), Google Play Games Services v2 auto sign-in fallback, adaptive Portrait/Landscape HUD, 4 languages (`AR/EN/FR/ES`).
- **Customization 360° Turntable**: 6 real bird species (distinct geometry & natural plumage, priced 40–60 coins + stage-based unlocks), 10 hats, 5 wind-animated scarfs, and 10 glasses equipped live in 3D.
- **Security**: RSA-4096 PKCS12 release keystore (never committed), R8/ProGuard obfuscation, `-fvisibility=hidden` stripped C++ symbols, runtime APK signature SHA-256 verification, AES256-GCM EncryptedSharedPreferences, SHA-256 promo hashing, and hardened `firebase/firestore.rules`.
- **Auto-Versioning**: Driven by `android/version.properties` (`v1` release, `v1.1` hotfix, `v1.1.2` beta).
- **Web Prototype (`web/`)**: Single-file Three.js WebGL version (`web/index.html`).

## Building Android Release APK
```bash
cd android
gradle assembleRelease -PbumpType=hotfix
```
(Requires `android/keystore.properties` and `android/keystore/race-of-the-worlds-release.jks`, which are gitignored.)
