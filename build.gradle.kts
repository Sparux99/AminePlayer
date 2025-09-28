plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.amine.application"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.amine.application"
        minSdk = 26
        targetSdk = 36
        versionCode = 4
        versionName = "4.3"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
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
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        viewBinding = true
    }
}

dependencies {

// --- مكتبات أساسية وبنية التطبيق ---
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    implementation("androidx.core:core-splashscreen:1.0.1")

    implementation("androidx.transition:transition:1.5.0")

    implementation("androidx.preference:preference-ktx:1.2.1") // أو أحدث إصدار ثابت

    // Media3 ExoPlayer
    implementation("androidx.media3:media3-exoplayer:1.3.1")
// الإصدار الحالي المستقر (تحقق دائمًا من أحدث إصدار)
    implementation("androidx.media3:media3-ui:1.3.1")
// لواجهة مستخدم PlayerView وعناصر التحكم
    implementation("androidx.media3:media3-session:1.3.1")
// لإدارة جلسات الوسائط (مفيد للتشغيل في الخلفية والتحكم من الإشعارات) - اختياري إذا كنت لا تحتاج إليه الآن ولكن موصى به

    // --- مكتبات الـ Navigation Component (للتنقل بين الشاشات) ---
    implementation("androidx.navigation:navigation-fragment-ktx:2.7.7")
    implementation("androidx.navigation:navigation-ui-ktx:2.7.7")

    // --- مكتبات MVVM (ViewModel, LiveData, Fragment) ---
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.3")
    implementation("androidx.lifecycle:lifecycle-livedata-ktx:2.8.3")
    implementation("androidx.fragment:fragment-ktx:1.8.1")

    // --- مكتبة لعرض القوائم (RecyclerView) ---
    implementation("androidx.recyclerview:recyclerview:1.3.2")

    // --- مكتبة Glide لتحميل الصور المصغرة للفيديو ---
    implementation("com.github.bumptech.glide:glide:4.16.0")

    // --- مكتبات الاختبار (عادة تكون موجودة) ---
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
}