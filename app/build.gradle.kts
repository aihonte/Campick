plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.example.campick"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.example.campick"
        minSdk = 24
        targetSdk = 36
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
    // ViewBinding 활성화 - XML 레이아웃을 타입 안전하게 참조
    buildFeatures {
        viewBinding = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.constraintlayout)
    // 리스트 화면 구성용 RecyclerView
    implementation(libs.androidx.recyclerview)
    // 스와이프 페이지 전환용 ViewPager2
    implementation(libs.androidx.viewpager2)
    // REST API 통신용 Retrofit2
    implementation(libs.retrofit)
    // JSON 응답 파싱용 Gson 컨버터
    implementation(libs.retrofit.gson)
    // 이미지 URL 로딩 및 캐싱용 Glide
    implementation(libs.glide)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}