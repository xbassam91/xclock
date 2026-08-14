plugins {
    alias(libs.plugins.kotlin.jvm)
}

// Deliberately Android-free: the whole seasonal-hour model lives here so it can be reasoned
// about and tested on a plain JVM. `java.time` is available on Android from API 26 up, which
// is this app's minimum.
kotlin {
    jvmToolchain(17)
}

dependencies {
    testImplementation(libs.kotlin.test)
    testImplementation(libs.kotlin.test.junit)
    testImplementation(libs.junit)
}

tasks.test {
    useJUnit()
    testLogging {
        events("passed", "failed", "skipped")
    }
}
