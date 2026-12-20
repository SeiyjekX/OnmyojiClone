plugins {
    id("com.android.application") version "8.7.3" apply false
    id("com.android.library") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" apply false
}

// Read by the Bcore module (Groovy build script) through rootProject.ext
extra["compileSdkVersion"] = 35
extra["minSdk"] = 26
extra["targetSdkVersion"] = 28
extra["hiddenApiBypass"] = "4.3"
