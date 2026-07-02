plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.serialization)
    alias(libs.plugins.compose)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kover)
}

kover {
    currentProject {
        createVariant("custom") {
            add("jvm")
        }
    }
}

kotlin {
    android {
        namespace = "com.moly3.cedarjam.core.graphengine"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
    }
    jvm()
    listOf(iosArm64(), iosSimulatorArm64())
    sourceSets {
        val commonMain by getting {
            dependencies {
                // IGraphEngine + GraphNode / GraphViewSettings / GroupIndex / DragNodeData
                api(libs.compose.data.viz.core)
                // androidx.compose.ui.geometry.Offset + @Stable runtime
                implementation(libs.compose.foundation)
                implementation(libs.coroutines)
                implementation(libs.serialization)
            }
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.coroutines.test)
        }
    }
}
