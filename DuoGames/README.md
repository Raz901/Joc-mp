# DUO Games 1.0.10

Pachet Android (Kotlin 2.0.21 + Jetpack Compose 1.7.5 + Material3 1.3.1 + Activity Compose 1.9.3), pregătit pentru compilare locală în **Răzvan Builder Offline v0.3.0**.

- `applicationId` / pachet: `ro.stanescus.duogames` (literal în `app/build.gradle.kts`, la fel în `package`)
- SDK 35, minSdk 28 (Android 9), JVM 1.8, versionCode 1, versionName 1.0.10
- Fără dependențe suplimentare, fără permisiuni, fără resurse XML/assets, fără AAR/SO, un singur modul, doar Kotlin
- Pentru Android Studio manifestul este inclus; Răzvan Builder îl generează singur și îl poate ignora

## Structură (`app/src/main/kotlin/ro/stanescus/duogames/`)
- `MainActivity.kt`, `Theme.kt`, `Components.kt`, `Screens.kt`, `Models.kt`, `Storage.kt` (+ `App.kt`, `Sfx.kt`, `Session.kt`, `Registry.kt`)
- Motoare de joc: `Core.kt`, `Ai.kt`, `Game*.kt`, `Phys.kt`
- Vizualizări (desen în cod): `DrawScene.kt`, `UiCore.kt`, `Views*.kt`, `CardsUi.kt`, `DiceUi.kt`, `PhysUi.kt`, `ExtraUi.kt`, `RtUi.kt`

## Date salvate
SharedPreferences `duogames`: setări, favorite, recente, statistici, istoric, câte o salvare automată per joc (sămânță + lista mutărilor). Actualizările păstrează `applicationId` și formatul datelor.
