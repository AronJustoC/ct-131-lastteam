plugins {
    id("com.android.library")
    id("com.google.devtools.ksp") version "2.3.12"
}

android {
    namespace = "dev.aron.tareo.data"
    compileSdk = 37
    defaultConfig { minSdk = 26 }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(project(":core-domain"))
    val room = "2.8.5"
    api("androidx.room:room-runtime:$room")
    api("androidx.room:room-ktx:$room")
    ksp("androidx.room:room-compiler:$room")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
}
