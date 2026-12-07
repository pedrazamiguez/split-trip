plugins {
    id("splittrip.android.feature")
}

android {
    namespace = "es.pedrazamiguez.splittrip.features.settings"
}

dependencies {
    implementation(libs.coil.compose)
    implementation(libs.androidx.appcompat)
}
