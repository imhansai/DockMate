plugins {
    alias(libs.plugins.android.application)
}

android {
    // 代码 / R 类仍用自有命名空间；仅安装包标识改为 com.maxinf.car，以通过车机桌面白名单
    namespace = "biz.sixone.dockmate"
    compileSdk {
        version = release(37) {
            // 与同机其他项目保持一致，使用当前稳定平台 37.2。
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "com.maxinf.car"
        minSdk = 30
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.recyclerview)
    implementation(libs.androidx.viewpager2)
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
}
