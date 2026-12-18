plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.scsa.docent"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.scsa.docent"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        // 서버 없이 예시 데이터로 실행할지. 서버에 연결하려면 ~/.gradle/gradle.properties 에
        // remuse.fake=false 를 적는다 (사람마다 다르게 쓸 수 있도록 저장소에는 올리지 않는다)
        val fake = providers.gradleProperty("remuse.fake").getOrElse("true").toBoolean()
        buildConfigField("boolean", "USE_FAKE", fake.toString())

        // 서버 주소. 같은 파일에 remuse.server=http://localhost:8888 처럼 적어 바꾼다. 끝에 / 를 붙이지 않는다
        val server = providers.gradleProperty("remuse.server").getOrElse("http://10.10.0.162:8888")
        buildConfigField("String", "SERVER_URL", "\"$server\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    implementation(libs.fragment)
    implementation(libs.viewpager2)
    implementation(libs.recyclerview)
    implementation("androidx.swiperefreshlayout:swiperefreshlayout:1.1.0")

    // MVVM
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.lifecycle.livedata)

    // Navigation Component
    implementation(libs.navigation.fragment)
    implementation(libs.navigation.ui)

    // 서버 통신 (Spring 백엔드 remuse-backend)
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
    // https://github.com/square/okhttp
    implementation("com.squareup.okhttp3:okhttp:4.9.0")
    // https://github.com/square/okhttp/tree/master/okhttp-logging-interceptor
    implementation("com.squareup.okhttp3:logging-interceptor:4.9.0")

    // 사진 로딩 (서버 사진 API 에 로그인 토큰 헤더를 붙여서 받는다)
    implementation(libs.glide)

    // 추억 재생: 화면을 꺼도 이어 듣고 알림창·잠금 화면에서 조절한다
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.session)

    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}
