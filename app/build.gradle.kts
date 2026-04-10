plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.google.gms.google.services)
}

android {
    namespace = "com.example.exploreworld"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.example.exploreworld"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        viewBinding = true
    }
}

dependencies {
    // ✅ Basic Libraries (libs.versions.toml मधून)
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    implementation(libs.firebase.database)
    implementation(libs.firebase.auth)

    // ✅ UI & Animation Libraries
    implementation("com.github.ismaeldivita:chip-navigation-bar:1.4.0")
    implementation("androidx.viewpager2:viewpager2:1.1.0")
    implementation("de.hdodenhof:circleimageview:3.1.0")
    implementation("com.google.code.gson:gson:2.10.1")
    implementation("com.facebook.shimmer:shimmer:0.5.0")

    // ✅ Lottie (फक्त एकच व्हर्जन ठेवा - यामुळे 'Missing Class' एरर सुटेल)
    implementation("com.airbnb.android:lottie:6.1.0")

    // ✅ Razorpay Payment Gateway
    implementation("com.razorpay:checkout:1.6.38")

    // ✅ Glide (Image Loading)
    implementation("com.github.bumptech.glide:glide:4.16.0")
    annotationProcessor("com.github.bumptech.glide:compiler:4.16.0")

    implementation(libs.firebase.messaging)

    // ✅ ARCore & Network
    implementation("com.gorisse.thomas.sceneform:sceneform:1.21.0")
    implementation("com.android.volley:volley:1.2.1")
// QR Code Generator
    implementation("com.google.zxing:core:3.5.1")
    implementation("com.google.android.gms:play-services-location:21.0.1")
    // ✅ Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)

}
