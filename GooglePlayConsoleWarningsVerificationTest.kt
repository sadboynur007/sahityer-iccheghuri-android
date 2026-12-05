package com.example

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class GooglePlayConsoleWarningsVerificationTest {

    private fun resolveProjectRoot(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        return if (File(cwd, "app/build.gradle.kts").exists()) cwd else cwd.parentFile ?: cwd
    }

    @Test
    fun verifyVersionCode26AndVersionName1_2_24() {
        assertEquals("com.sahityericcheghuri.app", BuildConfig.APPLICATION_ID)
        assertEquals(57, BuildConfig.VERSION_CODE)
        assertEquals("1.2.54", BuildConfig.VERSION_NAME)

        val root = resolveProjectRoot()
        val gradleSource = File(root, "app/build.gradle.kts").readText()
        assertTrue(
            "app/build.gradle.kts must declare versionCode = 57 and versionName = \"1.2.54\"",
            gradleSource.contains("versionCode = 57") && gradleSource.contains("versionName = \"1.2.54\"")
        )
    }

    @Test
    fun verifyOfficialAppLogoAndLauncherIconsConfigured() {
        val root = resolveProjectRoot()
        val exactSourcePng = File(root, "assets/images/sahityer_iccheghuri_icon_1024x1024_exact.png")
        val launcherFgXml = File(root, "app/src/main/res/drawable/ic_launcher_foreground.xml").readText()
        val launcherBgXml = File(root, "app/src/main/res/drawable/ic_launcher_background.xml").readText()

        assertTrue("1024x1024 source logo must exist", exactSourcePng.exists() && exactSourcePng.length() > 10000)
        assertTrue(launcherFgXml.contains("@drawable/ic_launcher_foreground_art"))
        assertTrue(launcherBgXml.contains("#FE7C02"))
        assertTrue(launcherBgXml.contains("#FA0806"))

        val densities = listOf("mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi")
        for (density in densities) {
            val dir = File(root, "app/src/main/res/mipmap-$density")
            val squarePng = File(dir, "ic_launcher.png")
            val roundPng = File(dir, "ic_launcher_round.png")
            val oldSquareWebp = File(dir, "ic_launcher.webp")
            val oldRoundWebp = File(dir, "ic_launcher_round.webp")

            assertTrue("Missing $density/ic_launcher.png", squarePng.exists() && squarePng.length() > 500)
            assertTrue("Missing $density/ic_launcher_round.png", roundPng.exists() && roundPng.length() > 500)
            assertFalse("Default template $density/ic_launcher.webp must be removed", oldSquareWebp.exists())
            assertFalse("Default template $density/ic_launcher_round.webp must be removed", oldRoundWebp.exists())
        }
    }

    @Test
    fun verifyFragmentSdkUpgradedFromOutdated1_1_0() {
        val root = resolveProjectRoot()
        val tomlSource = File(root, "gradle/libs.versions.toml").readText()
        val gradleSource = File(root, "app/build.gradle.kts").readText()

        assertTrue(
            "libs.versions.toml must declare fragmentKtx = \"1.8.6\"",
            tomlSource.contains("fragmentKtx = \"1.8.6\"")
        )
        assertTrue(
            "app/build.gradle.kts must include implementation(libs.androidx.fragment.ktx)",
            gradleSource.contains("implementation(libs.androidx.fragment.ktx)")
        )
    }

    @Test
    fun verifyNoDeprecatedEdgeToEdgeStatusBarApisInSource() {
        val root = resolveProjectRoot()
        val themeSource = File(root, "app/src/main/java/com/example/ui/theme/Theme.kt").readText()
        val mainActivitySource = File(root, "app/src/main/java/com/example/MainActivity.kt").readText()

        assertFalse(
            "Theme.kt must not call deprecated window.statusBarColor",
            themeSource.contains("statusBarColor")
        )
        assertFalse(
            "Theme.kt must not call deprecated window.navigationBarColor",
            themeSource.contains("navigationBarColor")
        )
        assertTrue(
            "MainActivity.kt must configure WindowCompat.setDecorFitsSystemWindows(window, false)",
            mainActivitySource.contains("WindowCompat.setDecorFitsSystemWindows(window, false)")
        )
        assertFalse(
            "MainActivity.kt must not trigger legacy layoutInDisplayCutoutMode via enableEdgeToEdge()",
            mainActivitySource.contains("layoutInDisplayCutoutMode")
        )
    }

    @Test
    fun verifyReleaseR8MinificationAndLargeScreenSupportConfigured() {
        val root = resolveProjectRoot()
        val gradleSource = File(root, "app/build.gradle.kts").readText()
        val manifestSource = File(root, "app/src/main/AndroidManifest.xml").readText()

        assertTrue(
            "app/build.gradle.kts must enable isMinifyEnabled = true",
            gradleSource.contains("isMinifyEnabled = true")
        )
        assertTrue(
            "app/build.gradle.kts must enable isShrinkResources = true",
            gradleSource.contains("isShrinkResources = true")
        )
        assertTrue(
            "app/build.gradle.kts must configure debugSymbolLevel = \"FULL\"",
            gradleSource.contains("debugSymbolLevel = \"FULL\"")
        )
        assertTrue(
            "AndroidManifest.xml must declare resizeableActivity=\"true\"",
            manifestSource.contains("android:resizeableActivity=\"true\"")
        )
        assertFalse(
            "AndroidManifest.xml must not lock screenOrientation",
            manifestSource.contains("android:screenOrientation")
        )
    }
}
